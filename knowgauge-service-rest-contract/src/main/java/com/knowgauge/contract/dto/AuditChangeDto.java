package com.knowgauge.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "One changed value of an audit event")
public record AuditChangeDto(
		@Schema(description = "tenant, role, admin or active of a user, type of a workspace, or a setting's key") String name,
		@Schema(description = "The setting's label; null for the other values") String label,
		@Schema(description = "The old value (a workspace by its name); null if there was none, or it is another workspace that may not be shown") String from,
		@Schema(description = "The new value, likewise") String to) {
}
