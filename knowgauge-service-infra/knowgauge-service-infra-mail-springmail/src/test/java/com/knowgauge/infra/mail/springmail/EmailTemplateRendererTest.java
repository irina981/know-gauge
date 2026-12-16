package com.knowgauge.infra.mail.springmail;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.notification.AccessChangeNotification;
import com.knowgauge.core.port.notification.AttemptResultNotification;
import com.knowgauge.core.port.notification.NotificationContent;
import com.knowgauge.core.port.notification.TenantInvitationNotification;
import com.knowgauge.core.port.notification.TestInvitationNotification;
import com.knowgauge.infra.mail.springmail.EmailTemplateRenderer.Rendered;

/** The texts of the emails and their templates (KG-93). */
class EmailTemplateRendererTest {

	private final EmailTemplateRenderer renderer = new EmailTemplateRenderer();

	/** Every email with all its values, and with only the required ones. */
	static Stream<NotificationContent> everyEmail() {
		Stream<NotificationContent> accessChanges = Arrays.stream(AccessChange.values())
				.flatMap(change -> Stream.of(inAcme(change, false), inAcme(change, true), byKnowGauge(change)));
		return Stream.concat(accessChanges,
				Stream.of(new TestInvitationNotification("Safety", "About safety", 5, "http://link", "Good luck!"),
						new TestInvitationNotification("Safety", null, 1, "http://link", null),
						new TenantInvitationNotification("ana@example.com", "Acme", TenantType.ORGANIZATION, "http://link",
								"Welcome!"),
						new TenantInvitationNotification("ana@example.com", "Ana", TenantType.PERSONAL, "http://link", null),
						new AttemptResultNotification("Ana", "Safety", 8, 10, 80, "http://link"),
						new AttemptResultNotification(null, "Safety", 0, 10, 0, "http://link")));
	}

	private static AccessChangeNotification inAcme(AccessChange change, boolean ownChange) {
		return new AccessChangeNotification(change, "Bob", "Acme", TenantType.ORGANIZATION, Role.TENANT_VIEWER, "Ana",
				ownChange, "ana@example.com");
	}

	private static AccessChangeNotification byKnowGauge(AccessChange change) {
		return new AccessChangeNotification(change, null, "Bob's", TenantType.PERSONAL, Role.TENANT_ADMIN, null, false,
				"support@example.com");
	}

	@ParameterizedTest
	@MethodSource("everyEmail")
	void everyEmailRenders(NotificationContent content) {
		Rendered email = renderer.render(content);

		assertThat(email.subject()).isNotBlank().doesNotContain("null", "{{", "\n");
		assertThat(email.body()).startsWith("Hello").endsWith(".\n").doesNotContain("null", "{{", "\n\n\n");
	}

	/** A new kind of email belongs into {@link #everyEmail()}. */
	@Test
	void everyKindOfEmailIsTested() {
		List<Class<?>> tested = everyEmail().<Class<?>>map(Object::getClass).distinct().toList();

		assertThat(tested).containsExactlyInAnyOrder(NotificationContent.class.getPermittedSubclasses());
	}

	@Test
	void aChangedRoleNamesTheRoleTheAdminAndWhereToAsk() {
		Rendered email = renderer.render(inAcme(AccessChange.ROLE_CHANGED, false));

		assertThat(email.subject()).isEqualTo("Your role in \"Acme\" on KnowGauge has changed");
		assertThat(email.body()).isEqualTo("""
				Hello Bob,

				Ana, an admin of your organization, changed your role in the organization "Acme" to Viewer.
				This applies from now on.

				Questions? Write to ana@example.com.
				""");
	}

	@Test
	void anAdminOfKnowGaugeIsNotNamedAndYourOwnDeletionIsConfirmed() {
		assertThat(renderer.render(byKnowGauge(AccessChange.TENANT_DELETED)).body())
				.startsWith("Hello,\n\nA KnowGauge administrator deleted your workspace \"Bob's\"");
		assertThat(renderer.render(inAcme(AccessChange.TENANT_DELETED, true)).body())
				.contains("You deleted the organization \"Acme\"");
	}

	@Test
	void aTestInvitationShowsItsOptionalParts() {
		assertThat(renderer.render(new TestInvitationNotification("Safety", "About safety", 5, "http://link", "Good luck!")).body())
				.isEqualTo("""
						Hello,

						you are invited to take the test "Safety" (5 questions).

						About safety

						Good luck!

						Start the test here:
						http://link

						This link is personal and can be used for one attempt. Please do not forward it.
						""");
		assertThat(renderer.render(new TestInvitationNotification("Safety", " ", 1, "http://link", null)).body())
				.contains("(1 question).\n\nStart the test here:");
	}

	@Test
	void aResultShowsTheScoreRounded() {
		Rendered email = renderer.render(new AttemptResultNotification("Ana", "Safety", 1, 3, 33.333, "http://link"));

		assertThat(email.subject()).isEqualTo("Your result: 33.3% in \"Safety\"");
		assertThat(email.body()).contains("Your score: 33.3% (1 of 3 questions correct).");
	}

	/** What users typed is text: neither escaped as HTML nor read as a template, and it cannot break the subject. */
	@Test
	void valuesAreTakenAsTheyAre() {
		Rendered email = renderer
				.render(new TestInvitationNotification("R&D <1>\nBcc: x@example.com", null, 2, "http://link", "{{link}} & more"));

		assertThat(email.subject()).isEqualTo("You are invited to take the test \"R&D <1> Bcc: x@example.com\"");
		assertThat(email.body()).contains("{{link}} & more");
	}
}
