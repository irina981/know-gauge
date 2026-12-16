package com.knowgauge.core.port.notification;

/**
 * What someone is told, as values without wording (KG-93): one record per kind. The adapter has a text for each;
 * it reads the record's components and its other methods without parameters by name.
 */
public sealed interface NotificationContent permits TestInvitationNotification, TenantInvitationNotification,
		AttemptResultNotification, AccessChangeNotification {

	/** For optional values: their part is left out when they are {@code null}. */
	static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
