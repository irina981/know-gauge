package com.knowgauge.core.exception;

/**
 * A notification could not be handed over for delivery, for example to the mail server. Invitation sending records
 * the message on the invitation instead of failing the whole request.
 */
public class NotificationDeliveryException extends BaseException {

	private static final long serialVersionUID = 1L;

	public NotificationDeliveryException(String message, Throwable cause) {
		super(message, cause);
	}
}
