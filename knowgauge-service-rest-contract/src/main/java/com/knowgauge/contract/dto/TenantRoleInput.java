package com.knowgauge.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "A user's new role in the workspace (KG-75): exactly one workspace role per user (ADR017)")
public record TenantRoleInput(
		@Schema(description = "TENANT_ADMIN, TENANT_USER or TENANT_VIEWER", example = "TENANT_VIEWER") @NotBlank String role) {
}
