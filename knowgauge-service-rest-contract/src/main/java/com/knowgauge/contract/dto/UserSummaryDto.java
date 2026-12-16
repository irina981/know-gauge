package com.knowgauge.contract.dto;

import java.time.Instant;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A user for admins: their workspace, roles and this month's activity (KG-76)")
public record UserSummaryDto(
		Long userId,
		@Schema(description = "Email from the identity provider at the last sign-in") String email,
		String displayName,
		@Schema(description = "The user's one workspace; send it in the X-KG-Tenant header to read its content") Long tenantId,
		String tenantName,
		@Schema(allowableValues = { "PERSONAL", "ORGANIZATION", "LIBRARY" }) String tenantType,
		@Schema(description = "The user's roles from user_roles, e.g. TENANT_ADMIN; ADMIN for an application admin (ADR012)") List<String> roles,
		@Schema(description = "When the user first signed in to KnowGauge") Instant createdAt,
		@Schema(description = "When the user last signed in; null if never") Instant lastSeenAt,
		@Schema(description = "Tests the user created this calendar month (UTC)") long testsThisMonth,
		@Schema(description = "LLM tokens (input + output) of the user's calls this calendar month (UTC), embeddings included") long tokensThisMonth,
		@Schema(description = "Whether the user may use KnowGauge (KG-73)", allowableValues = { "ACTIVE", "DEACTIVATED" }) String status,
		@Schema(description = "An application admin listed in kg.account.admin-emails; their admin role cannot be revoked (KG-72)") boolean defaultAdmin) {
}
