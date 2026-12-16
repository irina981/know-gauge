package com.knowgauge.infra.mail.springmail;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.port.notification.AccessChangeNotification;
import com.knowgauge.core.port.notification.AttemptResultNotification;
import com.knowgauge.core.port.notification.NotificationContent;
import com.knowgauge.core.port.notification.TenantInvitationNotification;
import com.knowgauge.core.port.notification.TestInvitationNotification;
import com.samskivert.mustache.Mustache;
import com.samskivert.mustache.Template;

/**
 * Fills the Mustache templates in {@code mailtemplates/} (KG-93). A template is plain text: {@code Subject: …} on the
 * first line, an empty line, then the body. A value it names that the notification does not have is an error; one that is
 * {@code null} may only be used in a section.
 */
@Component
public class EmailTemplateRenderer {

	private static final String FOLDER = "mailtemplates/";
	private static final String SUBJECT = "Subject: ";

	record Rendered(String subject, String body) {
	}

	private record EmailTemplate(Template subject, Template body) {
	}

	private final Mustache.Compiler compiler = Mustache.compiler().escapeHTML(false)
			.withFormatter(EmailTemplateRenderer::format)
			// Used inside a line, so without the line break the file ends with.
			.withLoader(name -> new StringReader(read("partials/" + name).stripTrailing()));

	private final Map<String, EmailTemplate> templates = new ConcurrentHashMap<>();

	Rendered render(NotificationContent content) {
		EmailTemplate template = templates.computeIfAbsent(templateOf(content), this::load);
		// A subject is one line, whatever a name in it contains.
		String subject = template.subject().execute(content).replaceAll("\\s+", " ").trim();
		// Always one line break at the end, also after a partial on the last line.
		return new Rendered(subject, template.body().execute(content).stripTrailing() + "\n");
	}

	/** The file of each kind of notification; a new kind does not compile without one. Each access change has its own. */
	private static String templateOf(NotificationContent content) {
		return switch (content) {
		case TestInvitationNotification invitation -> "test-invitation";
		case TenantInvitationNotification invitation -> "tenant-invitation";
		case AttemptResultNotification result -> "attempt-result";
		case AccessChangeNotification access -> "access-"
				+ access.change().name().toLowerCase(Locale.ROOT).replace("_", "-");
		};
	}

	private EmailTemplate load(String name) {
		String[] parts = read(name).split("\n\n", 2);
		if (parts.length != 2 || !parts[0].startsWith(SUBJECT) || parts[0].contains("\n")) {
			throw new IllegalStateException("Email template " + name
					+ " must start with one line \"Subject: …\" and an empty line.");
		}
		return new EmailTemplate(compiler.compile(parts[0].substring(SUBJECT.length())), compiler.compile(parts[1]));
	}

	/** With {@code \n} line breaks, also when the files were checked out on Windows. */
	private static String read(String name) {
		try {
			return new ClassPathResource(FOLDER + name + ".txt").getContentAsString(StandardCharsets.UTF_8)
					.replace("\r\n", "\n");
		} catch (IOException e) {
			throw new UncheckedIOException("Email template " + name + " cannot be read", e);
		}
	}

	private static String format(Object value) {
		if (value instanceof Double number) {
			return new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(number);
		}
		if (value instanceof Role role) {
			return label(role);
		}
		return String.valueOf(value);
	}

	/** As the UI names the roles in a workspace. */
	private static String label(Role role) {
		return switch (role) {
		case ADMIN, TENANT_ADMIN -> "Admin";
		case TENANT_USER -> "User";
		case TENANT_VIEWER -> "Viewer";
		};
	}
}
