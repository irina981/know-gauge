package com.knowgauge.core.service.attempt;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.knowgauge.core.model.Attempt;
import com.knowgauge.core.port.notification.AttemptResultNotification;
import com.knowgauge.core.port.notification.Notification;
import com.knowgauge.core.port.notification.NotificationSender;
import com.knowgauge.core.service.invitation.InvitationProperties;

import lombok.extern.slf4j.Slf4j;

/**
 * Emails participants their score and a link to their results page (ADR009).
 * Runs after the scoring transaction commits, so mail never holds a DB
 * transaction open and a mail failure never undoes or fails the submit.
 */
@Slf4j
@Component
public class AttemptResultNotifier {

	private final NotificationSender notificationSender;
	private final InvitationProperties properties;

	public AttemptResultNotifier(NotificationSender notificationSender, InvitationProperties properties) {
		this.notificationSender = notificationSender;
		this.properties = properties;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onScored(AttemptScoredEvent event) {
		Attempt attempt = event.attempt();
		if (attempt.getParticipantEmail() == null) {
			return; // taken by an administrator through the admin API
		}
		try {
			notificationSender.send(new Notification(attempt.getParticipantEmail(),
					new AttemptResultNotification(attempt.getParticipantName(), event.testName(), attempt.getCorrectCount(),
							attempt.getTotalQuestions(), attempt.getScorePercent(),
							properties.resultsLinkFor(attempt.getPublicToken()))));
			log.info("Attempt {} on test {} - result sent to {}", attempt.getId(), attempt.getTestId(),
					attempt.getParticipantEmail());
		} catch (RuntimeException e) {
			log.warn("Attempt {} on test {} - result could not be sent to {}: {}", attempt.getId(),
					attempt.getTestId(), attempt.getParticipantEmail(), e.getMessage());
		}
	}
}
