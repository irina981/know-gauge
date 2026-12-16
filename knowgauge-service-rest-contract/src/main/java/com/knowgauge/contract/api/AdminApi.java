package com.knowgauge.contract.api;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import com.knowgauge.contract.dto.AuditEventDto;
import com.knowgauge.contract.dto.TenantSettingDto;
import com.knowgauge.contract.dto.TenantSettingsInput;
import com.knowgauge.contract.dto.TenantSummaryDto;
import com.knowgauge.contract.dto.UserSummaryDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Application administration: tenants, their settings and users. Everything under /api/admin needs the ADMIN role. */
@Tag(name = "Admin", description = "Application administration (ADMIN role)")
public interface AdminApi {

	@GetMapping("/api/admin/tenants/{id}")
	@Operation(summary = "Get one tenant", description = "A tenant with its type, owner, content counts and limits in effect (ADR013, ADR014).")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Tenant returned"),
			@ApiResponse(responseCode = "403", description = "Not an ADMIN"),
			@ApiResponse(responseCode = "404", description = "No such tenant") })
	ResponseEntity<TenantSummaryDto> tenant(@PathVariable Long id);

	@GetMapping("/api/admin/tenants")
	@Operation(summary = "List tenants (filtered, sorted, paged)", description = "Tenants (user workspaces and libraries) with their type, owner and content counts. search matches the name and the owner's name or email; type keeps one tenant type. Sort by name (default), type, owner, topics, documents, storage (bytes of documents), usage (this month's tokens) or createdAt. Each tenant comes with its storage and its LLM tokens this calendar month (UTC), each with its limit. An ADMIN reads any of them through the normal content API: send the tenant id in the X-KG-Tenant header on GET requests to the tenant APIs, which then return that tenant's data, read-only (ADR013).")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Tenants returned"),
			@ApiResponse(responseCode = "400", description = "Unknown type or sort property"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not an ADMIN") })
	ResponseEntity<Page<TenantSummaryDto>> tenants(@RequestParam(required = false) String search,
			@RequestParam(required = false) String type, @PageableDefault(size = 20, sort = "name") Pageable pageable);

	@GetMapping("/api/admin/users")
	@Operation(summary = "List users (filtered, sorted, paged)", description = "The users of every workspace with their workspace, roles, when they first signed in and were last seen, and the tests they created and the LLM tokens of their calls this calendar month (UTC). search matches the name or email; tenantId keeps the users of one workspace; role keeps the users who have that role (ADMIN, TENANT_ADMIN, TENANT_USER or TENANT_VIEWER); admin=true keeps only application admins, admin=false the others; status keeps the users with that status, ACTIVE or DEACTIVATED (KG-73). Sort by name (default), email, tenant (its name), createdAt, lastSeenAt, tests or usage (this month's tokens).")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Users returned"),
			@ApiResponse(responseCode = "400", description = "Unknown role, status or sort property"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not an ADMIN") })
	ResponseEntity<Page<UserSummaryDto>> users(@RequestParam(required = false) String search,
			@RequestParam(required = false) Long tenantId, @RequestParam(required = false) String role,
			@RequestParam(required = false) Boolean admin, @RequestParam(required = false) String status,
			@PageableDefault(size = 20, sort = "name") Pageable pageable);

	@GetMapping("/api/admin/audit-events")
	@Operation(summary = "List audit events (filtered, paged)", description = "Who created, changed or deleted a user or workspace, newest first, for 12 months (ADR024). from (inclusive) and to (exclusive) are ISO 8601 instants; actor matches the name or email of who did it, object that of the user or the name of the workspace it was done to; action is CREATE, UPDATE or DELETE; objectType is USER or TENANT (a workspace); tenantId keeps the events of one workspace. Sort by occurredAt.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Events returned"),
			@ApiResponse(responseCode = "400", description = "Unknown action, object type or sort property"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not an ADMIN") })
	ResponseEntity<Page<AuditEventDto>> auditEvents(@RequestParam(required = false) Instant from,
			@RequestParam(required = false) Instant to, @RequestParam(required = false) String actor,
			@RequestParam(required = false) String action, @RequestParam(required = false) String objectType,
			@RequestParam(required = false) String object,
			@RequestParam(required = false) Long tenantId,
			@PageableDefault(size = 20, sort = "occurredAt", direction = Sort.Direction.DESC) Pageable pageable);

	@PostMapping("/api/admin/users/{userId}/deactivate")
	@Operation(summary = "Deactivate the user of a personal workspace", description = "Takes the user's access away until they are reactivated (KG-73): their requests are refused at once, also with a token issued before, and their sign-in is disabled (not deleted) with their sessions ended. Their account, roles and content stay. Only for the user of a personal workspace: an organization's tenant admins manage its users. Not yourself and not an application admin.")
	@ApiResponses({ @ApiResponse(responseCode = "204", description = "Deactivated, or already deactivated"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not an ADMIN"),
			@ApiResponse(responseCode = "404", description = "No such user"),
			@ApiResponse(responseCode = "409", description = "Yourself, an application admin, or a user who is not in a personal workspace"),
			@ApiResponse(responseCode = "503", description = "The sign-in service failed; the user stays active, try again") })
	ResponseEntity<Void> deactivateUser(@PathVariable Long userId);

	@PostMapping("/api/admin/users/{userId}/activate")
	@Operation(summary = "Reactivate the user of a personal workspace", description = "Enables the user's sign-in again and lets their requests through (KG-73): they sign in with the same password and account as before.")
	@ApiResponses({ @ApiResponse(responseCode = "204", description = "Reactivated, or already active"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not an ADMIN"),
			@ApiResponse(responseCode = "404", description = "No such user"),
			@ApiResponse(responseCode = "409", description = "A user who is not in a personal workspace"),
			@ApiResponse(responseCode = "503", description = "The sign-in service failed; the user stays deactivated, try again") })
	ResponseEntity<Void> activateUser(@PathVariable Long userId);

	@PutMapping("/api/admin/users/{userId}/roles/ADMIN")
	@Operation(summary = "Make a user an application admin", description = "Grants the ADMIN role (KG-72). Only to the active user of a personal workspace, never to a member of an organization. They keep their workspace and their role in it, and the workspace gets no limits. Applies at once, also to a token issued before.")
	@ApiResponses({ @ApiResponse(responseCode = "204", description = "Granted, or already an application admin"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not an ADMIN"),
			@ApiResponse(responseCode = "404", description = "No such user"),
			@ApiResponse(responseCode = "409", description = "A user who is not in a personal workspace, or a deactivated one") })
	ResponseEntity<Void> grantAdmin(@PathVariable Long userId);

	@DeleteMapping("/api/admin/users/{userId}/roles/ADMIN")
	@Operation(summary = "Take the application admin role back", description = "Revokes the ADMIN role (KG-72). The user keeps their workspace, with the limits it has now, and their role in it. Applies at once, also to a token issued before. Never from yourself, the last admin, or a default admin (an email the application is configured with).")
	@ApiResponses({ @ApiResponse(responseCode = "204", description = "Revoked, or not an application admin"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not an ADMIN"),
			@ApiResponse(responseCode = "404", description = "No such user"),
			@ApiResponse(responseCode = "409", description = "Yourself, a default admin or the last admin") })
	ResponseEntity<Void> revokeAdmin(@PathVariable Long userId);

	@GetMapping("/api/admin/tenants/{id}/settings")
	@Operation(summary = "List a tenant's settings", description = "The tenant-level settings (for now the tenant limits) of one tenant: the system value, the tenant's own value if it has one, and the value in effect (ADR014).")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Settings returned"),
			@ApiResponse(responseCode = "403", description = "Not an ADMIN"),
			@ApiResponse(responseCode = "404", description = "No such tenant") })
	ResponseEntity<List<TenantSettingDto>> tenantSettings(@PathVariable Long id);

	@PutMapping("/api/admin/tenants/{id}/settings")
	@Operation(summary = "Save a tenant's settings", description = "Saves the tenant's own values, which override the system values for it and apply at once. An empty value removes the tenant's own value. For a limit, 0 means no limit. All values are checked first: if one does not fit, nothing is saved.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Settings saved; the tenant's settings returned"),
			@ApiResponse(responseCode = "400", description = "A value does not fit, or the setting applies to the whole system only"),
			@ApiResponse(responseCode = "403", description = "Not an ADMIN"),
			@ApiResponse(responseCode = "404", description = "No such tenant or setting") })
	ResponseEntity<List<TenantSettingDto>> saveTenantSettings(@PathVariable Long id,
			@Valid @RequestBody TenantSettingsInput input);

	@DeleteMapping("/api/admin/tenants/{id}/settings")
	@Operation(summary = "Reset a tenant's settings", description = "Removes all of the tenant's own values, so the system values apply to it again.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Settings reset; the tenant's settings returned"),
			@ApiResponse(responseCode = "403", description = "Not an ADMIN"),
			@ApiResponse(responseCode = "404", description = "No such tenant") })
	ResponseEntity<List<TenantSettingDto>> resetTenantSettings(@PathVariable Long id);

	@DeleteMapping("/api/admin/tenants/{id}")
	@Operation(summary = "Delete a tenant", description = "Deletes a personal workspace or an organization for good, with everything in it (topics, documents and their files, tests, attempts, settings) and the account of every user in it, including the sign-in (ADR021). A library never.")
	@ApiResponses({ @ApiResponse(responseCode = "204", description = "Tenant deleted"),
			@ApiResponse(responseCode = "403", description = "Not an ADMIN"),
			@ApiResponse(responseCode = "404", description = "No such tenant"),
			@ApiResponse(responseCode = "409", description = "A library, or a workspace an ADMIN owns or is a member of: an admin's account is never deleted"),
			@ApiResponse(responseCode = "503", description = "Storage or the sign-in service failed; nothing of the tenant's rows was deleted, try again") })
	ResponseEntity<Void> deleteTenant(@PathVariable Long id);
}
