package com.knowgauge.core.port.notification;

import java.util.List;

import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;

/**
 * Tells users that their access to KnowGauge changed (KG-79). Implemented by an infra mail adapter.
 */
public interface AccessChangeMailer {

	/**
	 * @param to             recipient address
	 * @param recipientName  the user's name, or {@code null}
	 * @param change         what changed
	 * @param tenantName     name of the user's workspace, or {@code null} when the change is not about one
	 * @param tenantType     its type, or {@code null}
	 * @param role           the role in the workspace they have now; only for {@link AccessChange#ROLE_CHANGED}
	 * @param changedBy      the organization's admin who made the change; {@code null} for a KnowGauge administrator
	 * @param ownChange      whether the recipient made the change themselves
	 * @param contactAddress where to ask about it
	 */
	record AccessChangeMail(String to, String recipientName, AccessChange change, String tenantName,
			TenantType tenantType, Role role, String changedBy, boolean ownChange, String contactAddress) {
	}

	/**
	 * Sends each mail, over one connection. One that fails does not stop the others.
	 *
	 * @throws com.knowgauge.core.exception.MailDeliveryException if any could not be sent; the message names the
	 *                                                            recipients
	 */
	void send(List<AccessChangeMail> mails);
}
