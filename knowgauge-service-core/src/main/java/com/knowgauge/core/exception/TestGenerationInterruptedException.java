package com.knowgauge.core.exception;

/** The test was marked FAILED (or deleted) while it was still being generated, so its result is dropped (ADR020). */
public class TestGenerationInterruptedException extends BaseException {

	private static final long serialVersionUID = 1L;

	public TestGenerationInterruptedException(Long testId) {
		super("The generation of test " + testId + " took too long and was stopped. Please generate the test again.");
	}
}
