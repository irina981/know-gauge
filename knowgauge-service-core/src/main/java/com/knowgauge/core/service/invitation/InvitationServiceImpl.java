package com.knowgauge.core.service.invitation;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.service.access.RolePermissions;
import com.knowgauge.core.exception.NotificationDeliveryException;
import com.knowgauge.core.model.Attempt;
import com.knowgauge.core.model.TestInvitation;
import com.knowgauge.core.port.notification.Notification;
import com.knowgauge.core.port.notification.NotificationSender;
import com.knowgauge.core.port.notification.TestInvitationNotification;
import com.knowgauge.core.service.invitation.InvitationTransactionalServiceImpl.Prepared;
import com.knowgauge.core.util.Emails;

import lombok.extern.slf4j.Slf4j;

/**
 * Non-transactional: mail goes out between the short transactions of
 * {@link InvitationTransactionalServiceImpl}, never inside one.
 */
@Slf4j
@Service
public class InvitationServiceImpl implements InvitationService {

	private static final int MAX_MESSAGE_LENGTH = 2000;

	private final InvitationTransactionalServiceImpl transactionalService;
	private final NotificationSender notificationSender;
	private final InvitationProperties properties;
	private final ExecutionContext executionContext;

	private final RolePermissions permissions;

	public InvitationServiceImpl(InvitationTransactionalServiceImpl transactionalService,
			NotificationSender notificationSender, InvitationProperties properties, ExecutionContext executionContext,
			RolePermissions permissions) {
		this.permissions = permissions;
		this.transactionalService = transactionalService;
		this.notificationSender = notificationSender;
		this.properties = properties;
		this.executionContext = executionContext;
	}

	@Override
	public List<InvitationView> invite(Long testId, List<String> emails, String personalMessage) {
		permissions.requireChangeTest(testId);
		List<String> addresses = normalizeAll(emails);
		String message = normalizeMessage(personalMessage);
		long tenantId = executionContext.tenantId();
		Prepared prepared = transactionalService.prepare(tenantId, testId, addresses);

		List<InvitationView> result = new ArrayList<>(prepared.invitations().size());
		int sent = 0;
		for (TestInvitation invitation : prepared.invitations()) {
			Attempt attempt = prepared.attemptsByInvitation().get(invitation.getId());
			if (attempt != null) {
				// A used link is not sent again; the result shows its attempt instead.
				result.add(new InvitationView(invitation, attempt));
				continue;
			}
			TestInvitation updated = send(tenantId, prepared, invitation, message);
			if (updated.getSendError() == null) {
				sent++;
			}
			result.add(new InvitationView(updated, null));
		}
		log.info("Test {} - invited {} addresses, {} emails sent", testId, addresses.size(), sent);
		return result;
	}

	@Override
	public InvitationView resend(Long testId, Long invitationId, String personalMessage) {
		permissions.requireChangeTest(testId);
		String message = normalizeMessage(personalMessage);
		long tenantId = executionContext.tenantId();
		Prepared prepared = transactionalService.prepareResend(tenantId, testId, invitationId);
		return new InvitationView(send(tenantId, prepared, prepared.invitations().get(0), message), null);
	}

	@Override
	public List<InvitationView> list(Long testId) {
		return transactionalService.list(executionContext.tenantId(), testId);
	}

	@Override
	public PublicInvitationView getByToken(String invitationToken) {
		// Participants are anonymous: the tenant comes from the invitation itself.
		return transactionalService.getByToken(invitationToken);
	}

	private TestInvitation send(long tenantId, Prepared prepared, TestInvitation invitation, String message) {
		String error = null;
		try {
			notificationSender.send(new Notification(invitation.getEmail(),
					new TestInvitationNotification(prepared.test().getName(), prepared.test().getDescription(),
							prepared.questionCount(), properties.linkFor(invitation.getPublicToken()), message)));
		} catch (NotificationDeliveryException e) {
			error = e.getMessage();
			log.warn("Test {} - invitation {} to {} could not be sent: {}", prepared.test().getId(),
					invitation.getId(), invitation.getEmail(), error);
		}
		return transactionalService.recordSend(tenantId, invitation.getId(), error);
	}

	private List<String> normalizeAll(List<String> emails) {
		Set<String> addresses = new LinkedHashSet<>();
		List<String> invalid = new ArrayList<>();
		if (emails != null) {
			for (String email : emails) {
				if (email == null || email.isBlank()) {
					continue;
				}
				String normalized = Emails.normalizeOrNull(email);
				if (normalized == null) {
					invalid.add(email.trim());
				} else {
					addresses.add(normalized);
				}
			}
		}
		if (!invalid.isEmpty()) {
			throw new IllegalArgumentException("These are not valid email addresses: " + String.join(", ", invalid));
		}
		if (addresses.isEmpty()) {
			throw new IllegalArgumentException("Enter at least one email address.");
		}
		if (addresses.size() > properties.getMaxPerRequest()) {
			throw new IllegalArgumentException("At most " + properties.getMaxPerRequest()
					+ " addresses can be invited at once, but " + addresses.size() + " were given.");
		}
		return List.copyOf(addresses);
	}

	private static String normalizeMessage(String message) {
		if (message == null || message.isBlank()) {
			return null;
		}
		String trimmed = message.trim();
		if (trimmed.length() > MAX_MESSAGE_LENGTH) {
			throw new IllegalArgumentException("The message can be at most " + MAX_MESSAGE_LENGTH + " characters.");
		}
		return trimmed;
	}
}
