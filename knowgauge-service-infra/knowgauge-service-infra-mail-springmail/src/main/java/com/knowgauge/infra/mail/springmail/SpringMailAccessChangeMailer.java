package com.knowgauge.infra.mail.springmail;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import com.knowgauge.core.exception.MailDeliveryException;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.notification.AccessChangeMailer;

/**
 * Tells users that their access changed (KG-79), as plain-text mail through the SMTP server configured under
 * {@code spring.mail.*} (Mailpit locally).
 */
@Component
public class SpringMailAccessChangeMailer implements AccessChangeMailer {

	private final JavaMailSender mailSender;
	private final String from;

	public SpringMailAccessChangeMailer(JavaMailSender mailSender, @Value("${kg.mail.from}") String from) {
		this.mailSender = mailSender;
		this.from = from;
	}

	@Override
	public void send(List<AccessChangeMail> mails) {
		try {
			mailSender.send(mails.stream().map(this::message).toArray(SimpleMailMessage[]::new));
		} catch (MailSendException e) {
			// Carries only the messages that failed; the others went out.
			String failed = e.getFailedMessages().entrySet().stream()
					.map(entry -> recipients(entry.getKey()) + " (" + entry.getValue().getMessage() + ")")
					.collect(Collectors.joining(", "));
			throw new MailDeliveryException("Could not send the access change to "
					+ (failed.isEmpty() ? "anyone: " + e.getMostSpecificCause().getMessage() : failed), e);
		} catch (MailException e) {
			throw new MailDeliveryException(
					"Could not send the access change: " + e.getMostSpecificCause().getMessage(), e);
		}
	}

	private SimpleMailMessage message(AccessChangeMail mail) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(from);
		message.setTo(mail.to());
		message.setSubject(subject(mail));
		message.setText(body(mail));
		return message;
	}

	private static String recipients(Object message) {
		return message instanceof SimpleMailMessage simple ? Arrays.toString(simple.getTo()) : "a recipient";
	}

	static String subject(AccessChangeMail mail) {
		return switch (mail.change()) {
		case ROLE_CHANGED -> "Your role in \"" + mail.tenantName() + "\" on KnowGauge has changed";
		case DEACTIVATED -> "Your KnowGauge account has been deactivated";
		case REACTIVATED -> "Your KnowGauge account is active again";
		case REMOVED -> "You have been removed from \"" + mail.tenantName() + "\" on KnowGauge";
		case ADMIN_GRANTED -> "You are now an application admin of KnowGauge";
		case ADMIN_REVOKED -> "You are no longer an application admin of KnowGauge";
		case TENANT_DELETED -> (organization(mail) ? "The organization \"" : "Your workspace \"") + mail.tenantName()
				+ "\" on KnowGauge has been deleted";
		};
	}

	static String body(AccessChangeMail mail) {
		String greeting = mail.recipientName() == null || mail.recipientName().isBlank() ? "Hello"
				: "Hello " + mail.recipientName().trim();
		return greeting + ",\n\n" + what(mail) + "\n\nQuestions? Write to " + mail.contactAddress() + ".\n";
	}

	private static String what(AccessChangeMail mail) {
		String by = by(mail);
		return switch (mail.change()) {
		case ROLE_CHANGED -> by + " changed your role in the organization \"" + mail.tenantName() + "\" to "
				+ role(mail.role()) + ".\nThis applies from now on.";
		case DEACTIVATED -> by + " deactivated your KnowGauge account" + inTheOrganization(mail)
				+ ".\nYou cannot sign in until it is reactivated. Nothing you created has been deleted.";
		case REACTIVATED -> by + " reactivated your KnowGauge account" + inTheOrganization(mail)
				+ ".\nYou can sign in again as before.";
		case REMOVED -> by + " removed you from the organization \"" + mail.tenantName()
				+ "\".\nYour KnowGauge account has been deleted, so you can no longer sign in. What you created stays in "
				+ "the organization.";
		case ADMIN_GRANTED -> by + " made you an application admin of KnowGauge.\nYou can now create workspaces, change the "
				+ "shared library and the system settings, and view every workspace. You keep your own workspace.";
		case ADMIN_REVOKED -> by + " took back your application admin role on KnowGauge.\nYou keep your workspace and "
				+ "everything in it.";
		case TENANT_DELETED -> deleted(mail, by);
		};
	}

	private static String deleted(AccessChangeMail mail, String by) {
		return by + " deleted " + (organization(mail) ? "the organization \"" : "your workspace \"") + mail.tenantName()
				+ "\", with everything in it.\nYour KnowGauge account has been deleted too, so you can no longer sign in. "
				+ "This cannot be undone.";
	}

	/** Starts the sentence: who made the change. */
	private static String by(AccessChangeMail mail) {
		if (mail.ownChange()) {
			return "You";
		}
		return mail.changedBy() == null ? "A KnowGauge administrator"
				: mail.changedBy() + ", an admin of your organization,";
	}

	private static String inTheOrganization(AccessChangeMail mail) {
		return organization(mail) ? " in the organization \"" + mail.tenantName() + "\"" : "";
	}

	private static boolean organization(AccessChangeMail mail) {
		return mail.tenantType() == TenantType.ORGANIZATION;
	}

	/** As the UI names the roles. */
	private static String role(Role role) {
		return switch (role) {
		case ADMIN, TENANT_ADMIN -> "Admin";
		case TENANT_USER -> "User";
		case TENANT_VIEWER -> "Viewer";
		};
	}
}
