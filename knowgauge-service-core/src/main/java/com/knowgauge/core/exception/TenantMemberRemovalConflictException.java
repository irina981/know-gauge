package com.knowgauge.core.exception;

/**
 * A member's account cannot be deleted, whether they leave their organization (KG-77) or a tenant admin removes them
 * (KG-65): they are an application admin, whose account is never deleted, the last tenant admin, or they created tests
 * that have attempts. Also a personal workspace, which is not left, and a tenant admin removing themselves. Maps to
 * HTTP 409.
 */
public class TenantMemberRemovalConflictException extends BaseException {

	private static final long serialVersionUID = 1L;

	public TenantMemberRemovalConflictException(String message) {
		super(message);
	}
}
