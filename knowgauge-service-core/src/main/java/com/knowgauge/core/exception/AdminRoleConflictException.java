package com.knowgauge.core.exception;

/**
 * The application admin role cannot be granted to or revoked from a user (KG-72): the user is not in a personal
 * workspace or is deactivated, or it is the caller themselves, a default admin ({@code kg.account.admin-emails}) or
 * the last admin. Maps to HTTP 409.
 */
public class AdminRoleConflictException extends BaseException {

	private static final long serialVersionUID = 1L;

	public AdminRoleConflictException(String message) {
		super(message);
	}
}
