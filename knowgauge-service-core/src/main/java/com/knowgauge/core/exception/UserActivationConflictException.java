package com.knowgauge.core.exception;

/**
 * A user cannot be deactivated (KG-73): it is the caller themselves, an application admin, the last active tenant
 * admin of an organization, or (for an application admin) a user who is not in a personal workspace. Maps to HTTP 409.
 */
public class UserActivationConflictException extends BaseException {

	private static final long serialVersionUID = 1L;

	public UserActivationConflictException(String message) {
		super(message);
	}
}
