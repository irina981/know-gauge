package com.knowgauge.infra.identity.keycloak;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

/** How the app calls Keycloak's admin API (ADR018). */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "kg.identity.keycloak")
public class KeycloakProperties {

	/** Keycloak's address as the app reaches it, e.g. {@code http://keycloak:8080}. */
	private String url = "http://localhost:8180";

	private String realm = "knowgauge";

	/** The confidential client whose service account may manage the realm's users. */
	private String clientId = "knowgauge-service";

	/** Empty: no users can be created. */
	private String clientSecret = "";

	/** The UI's client, which the emailed link returns to. */
	private String uiClientId = "knowgauge-ui";

	/** How long the emailed link works. */
	private int linkHours = 24;
}
