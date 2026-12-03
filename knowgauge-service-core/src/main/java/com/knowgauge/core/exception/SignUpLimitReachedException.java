package com.knowgauge.core.exception;

/** Too many sign-up requests. */
public class SignUpLimitReachedException extends BaseException {

	private static final long serialVersionUID = 1L;

	public SignUpLimitReachedException(String message) {
		super(message);
	}
}
