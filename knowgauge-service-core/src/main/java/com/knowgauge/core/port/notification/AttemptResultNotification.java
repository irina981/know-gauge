package com.knowgauge.core.port.notification;

/**
 * Tells a participant their score (ADR009).
 *
 * @param participantName optional
 * @param resultsLink     the participant's personal results page
 */
public record AttemptResultNotification(String participantName, String testName, int correctCount, int totalQuestions,
		double scorePercent, String resultsLink) implements NotificationContent {

	public AttemptResultNotification {
		participantName = NotificationContent.blankToNull(participantName);
	}
}
