package com.knowgauge.infra.mail.springmail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.net.ConnectException;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import com.knowgauge.core.exception.NotificationDeliveryException;
import com.knowgauge.core.port.notification.AttemptResultNotification;
import com.knowgauge.core.port.notification.Notification;

/** Handing an email to the mail server (KG-93). */
class SpringMailNotificationSenderTest {

	private static final Notification NOTIFICATION = new Notification("bob@example.com",
			new AttemptResultNotification("Bob", "Safety", 8, 10, 80, "http://link"));

	private final JavaMailSender mailSender = mock(JavaMailSender.class);
	private final SpringMailNotificationSender sender = new SpringMailNotificationSender(mailSender, new EmailTemplateRenderer(),
			"kg@example.com");

	@Test
	void sendsTheRenderedTemplate() {
		sender.send(NOTIFICATION);

		ArgumentCaptor<SimpleMailMessage[]> messages = ArgumentCaptor.forClass(SimpleMailMessage[].class);
		verify(mailSender).send(messages.capture());
		assertThat(messages.getValue()).singleElement().satisfies(message -> {
			assertThat(message.getFrom()).isEqualTo("kg@example.com");
			assertThat(message.getTo()).containsExactly("bob@example.com");
			assertThat(message.getSubject()).isEqualTo("Your result: 80% in \"Safety\"");
			assertThat(message.getText()).startsWith("Hello Bob,");
		});
	}

	@Test
	void aFailureNamesTheRecipientAndTheReason() {
		SimpleMailMessage failed = new SimpleMailMessage();
		failed.setTo("bob@example.com");
		doThrow(new MailSendException(
				Map.of(failed, new IllegalStateException("not sent", new ConnectException("Connection refused")))))
				.when(mailSender).send(any(SimpleMailMessage[].class));

		assertThatThrownBy(() -> sender.send(NOTIFICATION)).isInstanceOf(NotificationDeliveryException.class)
				.hasMessage("Could not send the email to bob@example.com: Connection refused");
	}

	@Test
	void aRefusedSignInToTheMailServerIsADeliveryFailureToo() {
		doThrow(new MailAuthenticationException("wrong password")).when(mailSender).send(any(SimpleMailMessage[].class));

		assertThatThrownBy(() -> sender.send(NOTIFICATION)).isInstanceOf(NotificationDeliveryException.class)
				.hasMessage("Could not send the email to bob@example.com: wrong password");
	}
}
