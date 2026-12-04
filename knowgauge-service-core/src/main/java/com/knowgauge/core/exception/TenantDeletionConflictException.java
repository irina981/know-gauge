package com.knowgauge.core.exception;

/**
 * The workspace cannot be deleted because of what it is (ADR021): a shared library, or an organization (not possible
 * yet). Maps to HTTP 409.
 */
public class TenantDeletionConflictException extends BaseException {

	private static final long serialVersionUID = 1L;

	public TenantDeletionConflictException(String message) {
		super(message);
	}
}
