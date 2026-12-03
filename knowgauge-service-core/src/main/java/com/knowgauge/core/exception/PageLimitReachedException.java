package com.knowgauge.core.exception;

/** A document has more pages than the tenant's documents may have. */
public class PageLimitReachedException extends BaseException {

	private static final long serialVersionUID = 1L;

	public PageLimitReachedException(String message) {
		super(message);
	}
}
