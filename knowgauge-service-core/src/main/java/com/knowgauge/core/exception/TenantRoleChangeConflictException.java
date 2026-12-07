package com.knowgauge.core.exception;

/**
 * A user's role in an organization cannot be changed (KG-75): the change would leave the organization without a tenant
 * admin. Maps to HTTP 409.
 */
public class TenantRoleChangeConflictException extends BaseException {

	private static final long serialVersionUID = 1L;

	public TenantRoleChangeConflictException(String message) {
		super(message);
	}
}
