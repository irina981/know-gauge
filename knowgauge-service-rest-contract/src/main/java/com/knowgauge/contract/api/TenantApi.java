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
import com.knowgauge.contract.dto.TenantInvitationDto;
import com.knowgauge.contract.dto.TenantInviteInput;
import com.knowgauge.contract.dto.TenantRoleInput;
import com.knowgauge.contract.dto.TenantSettingDto;
import com.knowgauge.contract.dto.TenantSettingsInput;
import com.knowgauge.contract.dto.TenantUserDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * The signed-in user's own organization workspace, for its tenant admins (ADR016). Everything under /api/tenant
 * needs the TENANT_ADMIN role; workspaces that are not organizations are refused.
 */
@Tag(name = "Workspace", description = "Users, invitations and configuration of the current organization workspace (TENANT_ADMIN role)")
public interface TenantApi {

	@GetMapping("/api/tenant/users")
	@Operation(summary = "List the workspace's users", description = "The users of the current organization workspace with their roles, by name. An ADMIN reads those of any workspace with X-KG-Tenant (ADR013).")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Users returned"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, or not an organization workspace") })
	ResponseEntity<List<TenantUserDto>> tenantUsers();

	@GetMapping("/api/tenant/audit-events")
	@Operation(summary = "List the workspace's audit events (filtered, paged)", description = "Who added, changed or removed a user of the current organization workspace, or changed its configuration, newest first, for 12 months (ADR024). Changed limits are left out, an application admin is not named (actorType ADMINISTRATOR), and neither is another workspace a user came from or went to. from (inclusive) and to (exclusive) are ISO 8601 instants; actor matches the name or email of who did it, object that of the user or the name of the workspace it was done to; action is CREATE, UPDATE or DELETE; objectType is USER or TENANT (a workspace). Sort by occurredAt. An ADMIN reads those of any workspace with X-KG-Tenant (ADR013).")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Events returned"),
			@ApiResponse(responseCode = "400", description = "Unknown action, object type or sort property"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, or not an organization workspace") })
	ResponseEntity<Page<AuditEventDto>> tenantAuditEvents(@RequestParam(required = false) Instant from,
			@RequestParam(required = false) Instant to, @RequestParam(required = false) String actor,
			@RequestParam(required = false) String action, @RequestParam(required = false) String objectType,
			@RequestParam(required = false) String object,
			@PageableDefault(size = 20, sort = "occurredAt", direction = Sort.Direction.DESC) Pageable pageable);

	@DeleteMapping("/api/tenant/users/{userId}")
	@Operation(summary = "Remove a user from the workspace", description = "Deletes the user's account, including the sign-in, as when they leave (ADR021); their tokens are refused at once. Everything they created (topics, documents, tests) stays in the workspace. Not yourself, not the last TENANT_ADMIN, not an application admin, and not a user who created tests that have attempts (hasTestsWithAttempts).")
	@ApiResponses({ @ApiResponse(responseCode = "204", description = "User removed"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, not an organization workspace, or another user's workspace viewed with X-KG-Tenant"),
			@ApiResponse(responseCode = "404", description = "No such user in this workspace"),
			@ApiResponse(responseCode = "409", description = "Yourself, the last TENANT_ADMIN, an application admin, or a user who created tests that have attempts"),
			@ApiResponse(responseCode = "503", description = "The sign-in service failed; nothing was removed, try again") })
	ResponseEntity<Void> removeTenantUser(@PathVariable Long userId);

	@PutMapping("/api/tenant/users/{userId}/role")
	@Operation(summary = "Change a user's role in the workspace", description = "Replaces the user's workspace role with TENANT_ADMIN, TENANT_USER or TENANT_VIEWER (exactly one, ADR017); an application admin keeps the ADMIN role. Takes effect at once, also for tokens already issued. What the user created stays. A tenant admin may give up the role while another one is left. An invited address that has not joined gets its role by being invited again.")
	@ApiResponses({ @ApiResponse(responseCode = "204", description = "Role changed, or the user had it already"),
			@ApiResponse(responseCode = "400", description = "Not a workspace role"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, not an organization workspace, or another user's workspace viewed with X-KG-Tenant"),
			@ApiResponse(responseCode = "404", description = "No such user in this workspace"),
			@ApiResponse(responseCode = "409", description = "The last TENANT_ADMIN would lose the role") })
	ResponseEntity<Void> changeTenantUserRole(@PathVariable Long userId, @RequestBody @Valid TenantRoleInput input);

	@PostMapping("/api/tenant/users/{userId}/deactivate")
	@Operation(summary = "Deactivate a user of the workspace", description = "Takes the user's access away until they are reactivated (KG-73): their requests are refused at once, also with a token issued before, and their sign-in is disabled (not deleted) with their sessions ended. Their account, roles and content stay. Not yourself, not an application admin and not the last active TENANT_ADMIN.")
	@ApiResponses({ @ApiResponse(responseCode = "204", description = "Deactivated, or already deactivated"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, not an organization workspace, or another user's workspace viewed with X-KG-Tenant"),
			@ApiResponse(responseCode = "404", description = "No such user in this workspace"),
			@ApiResponse(responseCode = "409", description = "Yourself, an application admin, or the last active TENANT_ADMIN"),
			@ApiResponse(responseCode = "503", description = "The sign-in service failed; the user stays active, try again") })
	ResponseEntity<Void> deactivateTenantUser(@PathVariable Long userId);

	@PostMapping("/api/tenant/users/{userId}/activate")
	@Operation(summary = "Reactivate a user of the workspace", description = "Enables the user's sign-in again and lets their requests through (KG-73): they sign in with the same password and account, roles and content as before.")
	@ApiResponses({ @ApiResponse(responseCode = "204", description = "Reactivated, or already active"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, not an organization workspace, or another user's workspace viewed with X-KG-Tenant"),
			@ApiResponse(responseCode = "404", description = "No such user in this workspace"),
			@ApiResponse(responseCode = "503", description = "The sign-in service failed; the user stays deactivated, try again") })
	ResponseEntity<Void> activateTenantUser(@PathVariable Long userId);

	@GetMapping("/api/tenant/invitations")
	@Operation(summary = "List the workspace's invitations", description = "Oldest first, with the role each gives and whether it was delivered and accepted. An ADMIN reads those of any workspace with X-KG-Tenant (ADR013).")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Invitations returned"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, or not an organization workspace") })
	ResponseEntity<List<TenantInvitationDto>> tenantInvitations();

	@PostMapping("/api/tenant/invitations")
	@Operation(summary = "Invite people to the workspace", description = "Emails each address a link to join as TENANT_ADMIN (default), TENANT_USER or TENANT_VIEWER (ADR016). An address invited before gets its link again with the new role; one that already joined is returned unchanged. Someone who accepts leaves their current workspace (ADR015).")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Invitations sent; one per address"),
			@ApiResponse(responseCode = "400", description = "Invalid address or role, or too many addresses at once"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, or not an organization workspace") })
	ResponseEntity<List<TenantInvitationDto>> inviteToTenant(@Valid @RequestBody TenantInviteInput input);

	@PostMapping("/api/tenant/invitations/{invitationId}/resend")
	@Operation(summary = "Send a workspace invitation again", description = "Same link as before.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Sent, or the send error is on the invitation"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, or not an organization workspace"),
			@ApiResponse(responseCode = "404", description = "No such invitation in this workspace"),
			@ApiResponse(responseCode = "409", description = "Already accepted") })
	ResponseEntity<TenantInvitationDto> resendTenantInvitation(@PathVariable Long invitationId);

	@DeleteMapping("/api/tenant/invitations/{invitationId}")
	@Operation(summary = "Revoke a workspace invitation", description = "Deletes an invitation nobody accepted yet; its link stops working.")
	@ApiResponses({ @ApiResponse(responseCode = "204", description = "Revoked"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, or not an organization workspace"),
			@ApiResponse(responseCode = "404", description = "No such invitation in this workspace"),
			@ApiResponse(responseCode = "409", description = "Already accepted") })
	ResponseEntity<Void> revokeTenantInvitation(@PathVariable Long invitationId);

	@GetMapping("/api/tenant/settings")
	@Operation(summary = "List the workspace's configuration", description = "The configuration (CONFIG settings) a workspace may have a value of its own for (ADR014): the system value, the workspace's own value and the value in effect. Its limits are not listed: only an ADMIN sets them.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Configuration returned"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, or not an organization workspace") })
	ResponseEntity<List<TenantSettingDto>> tenantSettings();

	@PutMapping("/api/tenant/settings")
	@Operation(summary = "Save the workspace's configuration", description = "Saves the workspace's own values of CONFIG settings, which override the system values for it and apply at once. An empty value removes the workspace's own value. All values are checked first: if one does not fit, nothing is saved.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Configuration saved; the workspace's configuration returned"),
			@ApiResponse(responseCode = "400", description = "A value does not fit, or the setting applies to the whole system only"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, not an organization workspace, or a limit"),
			@ApiResponse(responseCode = "404", description = "No such setting") })
	ResponseEntity<List<TenantSettingDto>> saveTenantSettings(@Valid @RequestBody TenantSettingsInput input);

	@DeleteMapping("/api/tenant/settings")
	@Operation(summary = "Reset the workspace's configuration", description = "Removes the workspace's own CONFIG values, so the system values apply to it again. Its limits stay.")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Configuration reset; the workspace's configuration returned"),
			@ApiResponse(responseCode = "403", description = "Not a TENANT_ADMIN, or not an organization workspace") })
	ResponseEntity<List<TenantSettingDto>> resetTenantSettings();

	@DeleteMapping("/api/tenant")
	@Operation(summary = "Delete the current workspace", description = "Deletes the signed-in user's own workspace for good, with everything in it (topics, documents and their files, tests, attempts, settings) and the account of every user in it, including the sign-in (ADR021). A personal workspace only its owner may delete, an organization only its TENANT_ADMIN (an ADMIN either). The caller's token is refused afterwards: sign out.")
	@ApiResponses({ @ApiResponse(responseCode = "204", description = "Workspace and account deleted"),
			@ApiResponse(responseCode = "401", description = "Not signed in"),
			@ApiResponse(responseCode = "403", description = "Not the owner of the personal workspace, or not a TENANT_ADMIN of the organization"),
			@ApiResponse(responseCode = "409", description = "A workspace an ADMIN owns or is a member of: an admin's account is never deleted"),
			@ApiResponse(responseCode = "503", description = "Storage or the sign-in service failed; nothing of the workspace's rows was deleted, try again") })
	ResponseEntity<Void> deleteTenant();
}
