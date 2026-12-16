package com.knowgauge.infra.mail.springmail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import com.knowgauge.core.exception.MailDeliveryException;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.notification.AccessChangeMailer.AccessChangeMail;

/** The wording of the emails about a changed access (KG-79). */
class SpringMailAccessChangeMailerTest {

	private static AccessChangeMail inAcme(AccessChange change, boolean ownChange) {
		return new AccessChangeMail("bob@example.com", "Bob", change, "Acme", TenantType.ORGANIZATION,
				change == AccessChange.ROLE_CHANGED ? Role.TENANT_VIEWER : null, "Ana", ownChange, "ana@example.com");
	}

	private static AccessChangeMail byKnowGauge(AccessChange change, String tenantName, TenantType type) {
		return new AccessChangeMail("bob@example.com", null, change, tenantName, type, null, null, false,
				"support@example.com");
	}

	@Test
	void aRoleChangeNamesTheRoleTheAdminAndWhereToAsk() {
		AccessChangeMail mail = inAcme(AccessChange.ROLE_CHANGED, false);

		assertThat(SpringMailAccessChangeMailer.subject(mail)).isEqualTo("Your role in \"Acme\" on KnowGauge has changed");
		assertThat(SpringMailAccessChangeMailer.body(mail)).isEqualTo("""
				Hello Bob,

				Ana, an admin of your organization, changed your role in the organization "Acme" to Viewer.
				This applies from now on.

				Questions? Write to ana@example.com.
				""");
	}

	@Test
	void anAdminOfKnowGaugeIsNotNamed() {
		assertThat(SpringMailAccessChangeMailer.body(byKnowGauge(AccessChange.TENANT_DELETED, "Bob's", TenantType.PERSONAL)))
				.startsWith("Hello,\n\nA KnowGauge administrator deleted your workspace \"Bob's\"")
				.endsWith("Questions? Write to support@example.com.\n");
		assertThat(SpringMailAccessChangeMailer.body(byKnowGauge(AccessChange.ADMIN_GRANTED, null, null)))
				.contains("A KnowGauge administrator made you an application admin");
	}

	@Test
	void whoeverDeletesTheirWorkspaceGetsAConfirmation() {
		assertThat(SpringMailAccessChangeMailer.body(inAcme(AccessChange.TENANT_DELETED, true)))
				.contains("You deleted the organization \"Acme\"");
	}

	@ParameterizedTest
	@EnumSource(AccessChange.class)
	void everyChangeHasItsWording(AccessChange change) {
		assertThat(SpringMailAccessChangeMailer.subject(inAcme(change, false))).isNotBlank().doesNotContain("null");
		assertThat(SpringMailAccessChangeMailer.body(inAcme(change, false))).contains("Ana", "ana@example.com")
				.doesNotContain("null");
	}

	@Test
	void aFailedSendNamesTheRecipientsWhoGotNothing() {
		JavaMailSender sender = mock(JavaMailSender.class);
		SimpleMailMessage failed = new SimpleMailMessage();
		failed.setTo("bob@example.com");
		doThrow(new MailSendException(Map.of(failed, new IllegalStateException("mailbox unknown")))).when(sender)
				.send(any(SimpleMailMessage[].class));

		assertThatThrownBy(() -> new SpringMailAccessChangeMailer(sender, "kg@example.com")
				.send(List.of(inAcme(AccessChange.REMOVED, false)))).isInstanceOf(MailDeliveryException.class)
				.hasMessageContaining("bob@example.com").hasMessageContaining("mailbox unknown");
	}
}
