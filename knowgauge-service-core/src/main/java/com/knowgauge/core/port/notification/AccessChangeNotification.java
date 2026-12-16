package com.knowgauge.core.port.notification;

import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;

/**
 * Tells a user that their access to KnowGauge changed (KG-79).
 *
 * @param recipientName  the user's name; optional
 * @param tenantName     name of the user's workspace, or {@code null} when the change is not about one
 * @param tenantType     its type, or {@code null}
 * @param role           the role in the workspace they have now; only for {@link AccessChange#ROLE_CHANGED}
 * @param changedBy      the organization's admin who made the change; {@code null} for a KnowGauge administrator
 * @param ownChange      whether the recipient made the change themselves
 * @param contactAddress where to ask about it
 */
public record AccessChangeNotification(AccessChange change, String recipientName, String tenantName,
		TenantType tenantType, Role role, String changedBy, boolean ownChange, String contactAddress) implements NotificationContent {

	public AccessChangeNotification {
		recipientName = NotificationContent.blankToNull(recipientName);
	}

	public boolean organization() {
		return tenantType == TenantType.ORGANIZATION;
	}
}
