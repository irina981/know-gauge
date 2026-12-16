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
import com.knowgauge.core.port.notification.AccessChangeMailer;
import com.knowgauge.core.port.notification.AccessChangeMailer.AccessChangeMail;

import lombok.extern.slf4j.Slf4j;

/**
 * Emails users whose access changed (KG-79), so they don't find out from a refused request. Runs after the change
 * commits, or at once when it was published outside a transaction ({@code fallbackExecution}): mail never holds a
 * transaction open, and a failed one is only logged.
 */
@Slf4j
@Component
public class AccessChangeNotifier {

	private final AccessChangeMailer mailer;
	private final String supportEmail;

	public AccessChangeNotifier(AccessChangeMailer mailer, @Value("${kg.mail.support}") String supportEmail) {
		this.mailer = mailer;
		this.supportEmail = supportEmail;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	public void onAccessChanged(AccessChangedEvent event) {
		List<Long> userIds = event.users().stream().map(User::getId).toList();
		try {
			List<AccessChangeMail> mails = event.users().stream().filter(user -> isTold(user, event))
					.map(user -> mail(user, event)).toList();
			if (mails.isEmpty()) {
				return;
			}
			mailer.send(mails);
			log.info("Access change {} of users {} - {} emails sent", event.change(), userIds, mails.size());
		} catch (RuntimeException e) {
			log.warn("Access change {} of users {} - not every email could be sent: {}", event.change(), userIds,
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

	private AccessChangeMail mail(User user, AccessChangedEvent event) {
		Tenant tenant = event.tenant();
		boolean ownChange = isOwnChange(user, event);
		User admin = isAdminOfTheOrganization(event.changedBy(), tenant) ? event.changedBy() : null;
		boolean askTheAdmin = admin != null && !ownChange && hasText(admin.getEmail());
		return new AccessChangeMail(user.getEmail(), user.getDisplayName(), event.change(),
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
