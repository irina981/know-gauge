package com.knowgauge.infra.mail.springmail;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import com.knowgauge.core.exception.NotificationDeliveryException;
import com.knowgauge.core.port.notification.Notification;
import com.knowgauge.core.port.notification.NotificationSender;
import com.knowgauge.infra.mail.springmail.EmailTemplateRenderer.Rendered;

/**
 * Delivers notifications as plain-text emails, through the SMTP server configured under {@code spring.mail.*} (Mailpit
 * locally).
 */
@Component
public class SpringMailNotificationSender implements NotificationSender {

	private final JavaMailSender mailSender;
	private final EmailTemplateRenderer renderer;
	private final String from;

	public SpringMailNotificationSender(JavaMailSender mailSender, EmailTemplateRenderer renderer,
			@Value("${kg.mail.from}") String from) {
		this.mailSender = mailSender;
		this.renderer = renderer;
		this.from = from;
	}

	@Override
	public void sendAll(List<Notification> notifications) {
		try {
			mailSender.send(notifications.stream().map(this::message).toArray(SimpleMailMessage[]::new));
		} catch (MailException e) {
			throw new NotificationDeliveryException("Could not send the email to " + failures(e, notifications), e);
		}
	}

	private SimpleMailMessage message(Notification notification) {
		Rendered rendered = renderer.render(notification.content());
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(from);
		message.setTo(notification.recipient());
		message.setSubject(rendered.subject());
		message.setText(rendered.body());
		return message;
	}

	/** Who got nothing, and why. Only the failed messages are in the exception; the others went out. */
	private static String failures(MailException e, List<Notification> notifications) {
		if (e instanceof MailSendException sendException && !sendException.getFailedMessages().isEmpty()) {
			return sendException.getFailedMessages().entrySet().stream()
					.map(failed -> recipient(failed.getKey()) + ": " + reason(failed.getValue()))
					.collect(Collectors.joining("; "));
		}
		return notifications.stream().map(Notification::recipient).collect(Collectors.joining(", ")) + ": " + reason(e);
	}

	private static String recipient(Object message) {
		return message instanceof SimpleMailMessage simple && simple.getTo() != null ? String.join(", ", simple.getTo())
				: "a recipient";
	}

	private static String reason(Exception e) {
		return NestedExceptionUtils.getMostSpecificCause(e).getMessage();
	}
}
