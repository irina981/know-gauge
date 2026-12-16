package com.knowgauge.core.service.account;

import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.notification.AccessChangeNotification;
import com.knowgauge.core.port.notification.Notification;
import com.knowgauge.core.port.notification.NotificationSender;

import lombok.extern.slf4j.Slf4j;

/**
 * Notifies users whose access changed (KG-79), so they don't find out from a refused request. Runs after the change
 * commits, or at once when it was published outside a transaction ({@code fallbackExecution}): sending never holds a
 * transaction open, and a failure is only logged.
 */
@Slf4j
@Component
public class AccessChangeNotifier {

	private final NotificationSender notificationSender;
	private final String supportEmail;

	public AccessChangeNotifier(NotificationSender notificationSender, @Value("${kg.mail.support}") String supportEmail) {
		this.notificationSender = notificationSender;
		this.supportEmail = supportEmail;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	public void onAccessChanged(AccessChangedEvent event) {
		List<Long> userIds = event.users().stream().map(User::getId).toList();
		try {
			List<Notification> notifications = event.users().stream().filter(user -> isTold(user, event))
					.map(user -> new Notification(user.getEmail(), content(user, event))).toList();
			if (notifications.isEmpty()) {
				return;
			}
			notificationSender.sendAll(notifications);
			log.info("Access change {} of users {} - {} notified", event.change(), userIds, notifications.size());
		} catch (RuntimeException e) {
			log.warn("Access change {} of users {} - not everyone could be notified: {}", event.change(), userIds,
					e.getMessage());
		}
	}

	/**
	 * Nobody is told what they just did themselves, except that their account is gone for good: that is worth a
	 * confirmation.
	 */
	private static boolean isTold(User user, AccessChangedEvent event) {
		if (user.getEmail() == null || user.getEmail().isBlank()) {
			return false;
		}
		return event.change() == AccessChange.TENANT_DELETED || !isOwnChange(user, event);
	}

	private AccessChangeNotification content(User user, AccessChangedEvent event) {
		Tenant tenant = event.tenant();
		boolean ownChange = isOwnChange(user, event);
		User admin = isAdminOfTheOrganization(event.changedBy(), tenant) ? event.changedBy() : null;
		boolean askTheAdmin = admin != null && !ownChange && hasText(admin.getEmail());
		return new AccessChangeNotification(event.change(), user.getDisplayName(),
				tenant == null ? null : tenant.getName(), tenant == null ? null : tenant.getType(), event.role(),
				admin == null ? null : nameOf(admin), ownChange, askTheAdmin ? admin.getEmail() : supportEmail);
	}

	private static boolean isOwnChange(User user, AccessChangedEvent event) {
		return event.changedBy() != null && Objects.equals(user.getId(), event.changedBy().getId());
	}

	/** Otherwise an application admin did it, who is not named. */
	private static boolean isAdminOfTheOrganization(User changedBy, Tenant tenant) {
		return changedBy != null && tenant != null && tenant.getType() == TenantType.ORGANIZATION
				&& Objects.equals(changedBy.getTenantId(), tenant.getId()) && changedBy.hasRole(Role.TENANT_ADMIN);
	}

	private static String nameOf(User admin) {
		return hasText(admin.getDisplayName()) ? admin.getDisplayName()
				: hasText(admin.getEmail()) ? admin.getEmail() : "an administrator";
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}
}
