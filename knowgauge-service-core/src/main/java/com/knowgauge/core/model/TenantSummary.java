package com.knowgauge.core.model;

import java.time.Instant;

import com.knowgauge.core.model.enums.TenantType;

/**
 * A tenant as the admin list shows it: type, owner, how much content it holds (ADR013), the storage its documents
 * take and its LLM tokens this month, each against the limit in effect for it ({@code null} when there is none), and
 * whether it has limits of its own (ADR014). {@code invitations} counts its workspace invitations (ADR015), accepted
 * or not. {@code adminAccount}: an application admin works in it or owns it, so it is never deleted (KG-70).
 */
public record TenantSummary(Long tenantId, String name, TenantType type, Long ownerUserId, String ownerName,
		String ownerEmail, Instant createdAt, long topics, long documents, long invitations, long storageBytes,
		Long storageLimitBytes,
		long tokensThisMonth, Long tokenLimit, Integer concurrentGenerationsLimit, boolean ownLimits,
		boolean adminAccount) {

	/** For the repository query, which knows the amounts but not the limits. */
	public TenantSummary(Long tenantId, String name, TenantType type, Long ownerUserId, String ownerName,
			String ownerEmail, Instant createdAt, long topics, long documents, long invitations, long storageBytes,
			long tokensThisMonth, boolean adminAccount) {
		this(tenantId, name, type, ownerUserId, ownerName, ownerEmail, createdAt, topics, documents, invitations, storageBytes, null,
				tokensThisMonth, null, null, false, adminAccount);
	}

	/** This tenant with its limits in effect (ADR014). */
	public TenantSummary withLimits(TenantLimits limits, boolean ownLimits) {
		return new TenantSummary(tenantId, name, type, ownerUserId, ownerName, ownerEmail, createdAt, topics, documents,
				invitations, storageBytes, limits.storageBytes(), tokensThisMonth, limits.monthlyTokens(),
				limits.concurrentGenerations(), ownLimits, adminAccount);
	}
}
