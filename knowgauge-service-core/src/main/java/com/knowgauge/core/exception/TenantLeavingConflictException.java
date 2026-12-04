package com.knowgauge.core.exception;

/**
 * The user cannot leave their workspace (KG-77): it is not an organization, they are its last tenant admin, or they are
 * an application admin, whose account is never deleted. Maps to HTTP 409.
 */
public class TenantLeavingConflictException extends BaseException {

	private static final long serialVersionUID = 1L;

	public TenantLeavingConflictException(String message) {
		super(message);
	}
}
