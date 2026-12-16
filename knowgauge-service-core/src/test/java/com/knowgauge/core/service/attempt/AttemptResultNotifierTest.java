package com.knowgauge.core.service.attempt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.knowgauge.core.exception.NotificationDeliveryException;
import com.knowgauge.core.model.Attempt;
import com.knowgauge.core.model.enums.AttemptStatus;
import com.knowgauge.core.port.notification.AttemptResultNotification;
import com.knowgauge.core.port.notification.Notification;
import com.knowgauge.core.port.notification.NotificationSender;
import com.knowgauge.core.service.invitation.InvitationProperties;

class AttemptResultNotifierTest {

	private NotificationSender notificationSender;
	private AttemptResultNotifier notifier;

	@BeforeEach
	void setUp() {
		notificationSender = mock(NotificationSender.class);
		InvitationProperties properties = new InvitationProperties();
		properties.setLinkBaseUrl("https://tests.example.com");
		notifier = new AttemptResultNotifier(notificationSender, properties);
	}

	@Test
	void sendsTheScoreAndTheResultsLinkToTheParticipant() {
		notifier.onScored(new AttemptScoredEvent(scored("ana@example.com"), "Safety basics"));

		ArgumentCaptor<Notification> sent = ArgumentCaptor.forClass(Notification.class);
		verify(notificationSender).send(sent.capture());
		assertThat(sent.getValue().recipient()).isEqualTo("ana@example.com");
		assertThat(sent.getValue().content()).isEqualTo(new AttemptResultNotification("Ana", "Safety basics", 8, 10, 80.0,
				"https://tests.example.com/r/attempt-token"));
	}

	@Test
	void sendsNothingForAttemptsWithoutAnEmail() {
		notifier.onScored(new AttemptScoredEvent(scored(null), "Safety basics"));

		verify(notificationSender, never()).send(any());
	}

	@Test
	void aMailFailureIsOnlyLogged() {
		doThrow(new NotificationDeliveryException("Connection refused", null)).when(notificationSender).send(any());

		notifier.onScored(new AttemptScoredEvent(scored("ana@example.com"), "Safety basics"));

		verify(notificationSender).send(any());
	}

	private static Attempt scored(String email) {
		return Attempt.builder().id(42L).testId(5L).participantName("Ana").participantEmail(email)
				.publicToken("attempt-token").status(AttemptStatus.SCORED).totalQuestions(10).correctCount(8)
				.wrongCount(2).scorePercent(80.0).build();
	}
}
