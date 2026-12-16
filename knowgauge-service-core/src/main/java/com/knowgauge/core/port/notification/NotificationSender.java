package com.knowgauge.core.port.notification;

import java.util.List;

/**
 * Notifies people (KG-93). How they are reached, and the wording, is the infra adapter's: today an email.
 */
public interface NotificationSender {

	/** @throws com.knowgauge.core.exception.NotificationDeliveryException if it could not be sent */
	default void send(Notification notification) {
		sendAll(List.of(notification));
	}

	/**
	 * Sends each notification. One that fails does not stop the others.
	 *
	 * @throws com.knowgauge.core.exception.NotificationDeliveryException if any could not be sent; the message names the
	 *                                                                    recipients
	 */
	void sendAll(List<Notification> notifications);
}
