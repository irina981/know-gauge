package com.knowgauge.core.port.notification;

import com.knowgauge.core.model.enums.TenantType;

/**
 * Invites someone to join a workspace (ADR015).
 *
 * @param invitedAddress  the address to sign in with to accept
 * @param tenantType      {@link TenantType#PERSONAL} or {@link TenantType#ORGANIZATION}
 * @param link            the recipient's link to accept
 * @param personalMessage optional note from the admin
 */
public record TenantInvitationNotification(String invitedAddress, String tenantName, TenantType tenantType, String link,
		String personalMessage) implements NotificationContent {

	public TenantInvitationNotification {
		personalMessage = NotificationContent.blankToNull(personalMessage);
	}

	public boolean personal() {
		return tenantType == TenantType.PERSONAL;
	}
}
