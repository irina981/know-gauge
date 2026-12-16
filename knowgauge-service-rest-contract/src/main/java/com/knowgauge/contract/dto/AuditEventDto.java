package com.knowgauge.contract.dto;

import java.time.Instant;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Who did what to which user or workspace (ADR024). Names are the last known ones, also of deleted users and workspaces")
public record AuditEventDto(
		Long id,
		Instant occurredAt,
		@Schema(description = "USER, SYSTEM (a sign-in or a job), or ADMINISTRATOR: an application admin, whom a workspace's own log does not name", allowableValues = {
				"USER", "SYSTEM", "ADMINISTRATOR" }) String actorType,
		@Schema(description = "Who did it; null unless actorType is USER") Long actorUserId,
		String actorName,
		@Schema(description = "Whether the actor's account was deleted since") boolean actorDeleted,
		@Schema(allowableValues = { "CREATE", "UPDATE", "DELETE" }) String action,
		@Schema(description = "TENANT is a workspace", allowableValues = { "USER", "TENANT" }) String objectType,
		Long objectId,
		String objectName,
		boolean objectDeleted,
		@Schema(description = "The workspace it happened in") Long tenantId,
		String tenantName,
		boolean tenantDeleted,
		@Schema(description = "What changed; empty for a deletion") List<AuditChangeDto> changes) {
}
