package com.knowgauge.core.exception;

/** The identity provider is not configured, could not be reached or refused a request. */
public class IdentityProviderException extends BaseException {

	private static final long serialVersionUID = 1L;

	public IdentityProviderException(String message) {
		super(message);
	}

	public IdentityProviderException(String message, Throwable cause) {
		super(message, cause);
	}
}
