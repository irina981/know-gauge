package com.knowgauge.core.port.notification;

/**
 * Invites someone to take a test (ADR009).
 *
 * @param testDescription optional
 * @param link            the recipient's personal link
 * @param personalMessage optional note from the inviter
 */
public record TestInvitationNotification(String testName, String testDescription, int questionCount, String link,
		String personalMessage) implements NotificationContent {

	public TestInvitationNotification {
		testDescription = NotificationContent.blankToNull(testDescription);
		personalMessage = NotificationContent.blankToNull(personalMessage);
	}

	public boolean oneQuestion() {
		return questionCount == 1;
	}
}
