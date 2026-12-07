package com.knowgauge.infra.identity.keycloak;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowgauge.core.exception.IdentityProviderException;
import com.knowgauge.core.port.identity.IdentityProvider;

/**
 * Creates users through Keycloak's admin REST API with the service account of client {@code knowgauge-service}
 * (ADR018). Keycloak sends the email and shows the page where the user chooses the password.
 */
@Component
public class KeycloakIdentityProvider implements IdentityProvider {

	private static final List<String> SETUP_ACTIONS = List.of("VERIFY_EMAIL", "UPDATE_PASSWORD");

	private final KeycloakProperties properties;
	private final ObjectMapper json = new ObjectMapper();
	private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
			.connectTimeout(Duration.ofSeconds(5)).build();

	public KeycloakIdentityProvider(KeycloakProperties properties) {
		this.properties = properties;
	}

	@Override
	public boolean isEnabled() {
		return properties.getClientSecret() != null && !properties.getClientSecret().isBlank();
	}

	@Override
	public Outcome createAndInvite(String email, String firstName, String lastName, String returnUrl) {
		String token = accessToken();
		JsonNode user = findUser(token, email);
		boolean created = false;
		if (user == null) {
			created = createUser(token, email, firstName, lastName);
			// Not created: another request did it first.
			user = findUser(token, email);
			if (user == null) {
				throw new IdentityProviderException("Keycloak did not return the created user.");
			}
		}
		if (user.path("emailVerified").asBoolean() || !user.path("enabled").asBoolean()) {
			return Outcome.UNCHANGED;
		}
		// Also for a user who existed unconfirmed: whoever proves the address chooses the password.
		sendSetupEmail(token, user.path("id").asText(), returnUrl);
		return created ? Outcome.CREATED : Outcome.SENT_AGAIN;
	}

	/** Needs the service account's {@code manage-users} role (setup-realms.sh), which also covers creating users. */
	@Override
	public void deleteUser(String externalId) {
		send(admin(accessToken(), "/users/" + encode(externalId)).DELETE().build(), "delete a user", 204, 404);
	}

	/** A partial user update keeps everything but {@code enabled}; also covered by {@code manage-users}. */
	@Override
	public void setEnabled(String externalId, boolean enabled) {
		String token = accessToken();
		String path = "/users/" + encode(externalId);
		HttpResponse<String> response = send(
				admin(token, path).PUT(HttpRequest.BodyPublishers.ofString(write(Map.of("enabled", enabled)))).build(),
				enabled ? "enable a user" : "disable a user", 204, 404);
		if (!enabled && response.statusCode() == 204) {
			send(admin(token, path + "/logout").POST(HttpRequest.BodyPublishers.noBody()).build(),
					"end a user's sessions", 204, 404);
		}
	}

	private String accessToken() {
		String form = "grant_type=client_credentials&client_id=" + encode(properties.getClientId()) + "&client_secret="
				+ encode(properties.getClientSecret());
		HttpRequest request = HttpRequest
				.newBuilder(URI.create(base() + "/realms/" + properties.getRealm() + "/protocol/openid-connect/token"))
				.timeout(Duration.ofSeconds(10)).header("Content-Type", "application/x-www-form-urlencoded")
				.POST(HttpRequest.BodyPublishers.ofString(form)).build();
		return read(send(request, "sign in the app", 200)).path("access_token").asText();
	}

	private JsonNode findUser(String token, String email) {
		JsonNode users = read(
				send(admin(token, "/users?exact=true&email=" + encode(email)).GET().build(), "find a user", 200));
		return users.isEmpty() ? null : users.get(0);
	}

	private boolean createUser(String token, String email, String firstName, String lastName) {
		Map<String, Object> user = Map.of("username", email, "email", email, "firstName", firstName, "lastName", lastName,
				"enabled", true, "emailVerified", false, "requiredActions", SETUP_ACTIONS);
		HttpResponse<String> response = send(
				admin(token, "/users").POST(HttpRequest.BodyPublishers.ofString(write(user))).build(), "create a user", 201,
				409);
		return response.statusCode() == 201;
	}

	private void sendSetupEmail(String token, String userId, String returnUrl) {
		String path = "/users/" + encode(userId) + "/execute-actions-email?client_id=" + encode(properties.getUiClientId())
				+ "&redirect_uri=" + encode(returnUrl) + "&lifespan=" + properties.getLinkHours() * 3600;
		send(admin(token, path).PUT(HttpRequest.BodyPublishers.ofString(write(SETUP_ACTIONS))).build(),
				"send the sign-up email", 200, 204);
	}

	private HttpRequest.Builder admin(String token, String path) {
		return HttpRequest.newBuilder(URI.create(base() + "/admin/realms/" + properties.getRealm() + path))
				// Sending the email waits for the SMTP server.
				.timeout(Duration.ofSeconds(30)).header("Authorization", "Bearer " + token)
				.header("Content-Type", "application/json");
	}

	private HttpResponse<String> send(HttpRequest request, String what, int... expected) {
		try {
			HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
			for (int status : expected) {
				if (response.statusCode() == status) {
					return response;
				}
			}
			throw new IdentityProviderException(
					"Keycloak could not " + what + ": HTTP " + response.statusCode() + " " + shortened(response.body()));
		} catch (IOException e) {
			throw new IdentityProviderException("Keycloak could not be reached to " + what + ": " + e, e);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IdentityProviderException("Interrupted while calling Keycloak to " + what, e);
		}
	}

	private static String shortened(String body) {
		return body.length() <= 300 ? body : body.substring(0, 300);
	}

	private JsonNode read(HttpResponse<String> response) {
		try {
			return json.readTree(response.body());
		} catch (JsonProcessingException e) {
			throw new IdentityProviderException("Keycloak's answer could not be read", e);
		}
	}

	private String write(Object value) {
		try {
			return json.writeValueAsString(value);
		} catch (JsonProcessingException e) {
			throw new IllegalStateException(e);
		}
	}

	private String base() {
		return properties.getUrl().replaceAll("/+$", "");
	}

	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}
}
