package com.knowgauge.core.model;

/** What one user's tests amount to in a period; see {@link UserUsage}. */
public record UserActivity(Long userId, long tests, long questions, long submittedAttempts) {
}
