package com.knowgauge.restapi.controller;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.knowgauge.contract.api.TenantApi;
import com.knowgauge.contract.dto.AuditEventDto;
import com.knowgauge.contract.dto.TenantInvitationDto;
import com.knowgauge.contract.dto.TenantInviteInput;
import com.knowgauge.contract.dto.TenantRoleInput;
import com.knowgauge.contract.dto.TenantSettingDto;
import com.knowgauge.contract.dto.TenantSettingsInput;
import com.knowgauge.contract.dto.TenantUserDto;
import com.knowgauge.core.model.AuditSearch;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.UserUsage;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.UserStatus;
import com.knowgauge.core.service.account.UserActivationService;
import com.knowgauge.core.service.tenant.OrganizationTenantService;
import com.knowgauge.core.service.tenant.TenantDeletionService;
import com.knowgauge.core.service.tenant.TenantDeletionService.DeletedTenant;
import com.knowgauge.core.service.tenant.TenantMemberRemovalService;
import com.knowgauge.core.service.tenant.TenantMemberRemovalService.RemovedMember;
import com.knowgauge.core.service.tenant.TenantMemberRoleService;
import com.knowgauge.restapi.security.AccountResolver;
import com.knowgauge.restapi.mapper.AccountMapper;
import com.knowgauge.restapi.mapper.AuditMapper;
import com.knowgauge.restapi.mapper.TenantInvitationMapper;
import com.knowgauge.restapi.security.Roles;
import com.knowgauge.restapi.util.EnumParser;

import jakarta.annotation.security.RolesAllowed;

/**
 * The signed-in user's own organization workspace, for its tenant admins (ADR016). Everything under /api/tenant
 * needs the TENANT_ADMIN role (SecurityConfig); the service refuses workspaces that are not organizations, except
 * deleting, which is also for the owner of a personal workspace (ADR021).
 */
@RolesAllowed(Roles.TENANT_ADMIN)
@RestController
public class TenantController implements TenantApi {

	private final OrganizationTenantService tenantService;
	private final TenantInvitationMapper tenantInvitationMapper;
	private final AccountMapper accountMapper;

	private final TenantDeletionService deletionService;
	private final TenantMemberRemovalService removalService;
	private final TenantMemberRoleService roleService;
	private final UserActivationService activationService;
	private final ObjectProvider<AccountResolver> accountResolver;
	private final AuditMapper auditMapper;

	public TenantController(OrganizationTenantService tenantService, TenantInvitationMapper tenantInvitationMapper,
			AccountMapper accountMapper, TenantDeletionService deletionService,
			TenantMemberRemovalService removalService, TenantMemberRoleService roleService,
			UserActivationService activationService, ObjectProvider<AccountResolver> accountResolver,
			AuditMapper auditMapper) {
		this.auditMapper = auditMapper;
		this.accountMapper = accountMapper;
		this.activationService = activationService;
		this.removalService = removalService;
		this.roleService = roleService;
		this.tenantService = tenantService;
		this.tenantInvitationMapper = tenantInvitationMapper;
		this.deletionService = deletionService;
		this.accountResolver = accountResolver;
	}

	/** The owner of a personal workspace is its TENANT_ADMIN; the service checks the ownership (ADR021). */
	@Override
	public ResponseEntity<Void> deleteTenant() {
		forgetDeletedUsers(accountResolver, deletionService.deleteOwnTenant());
		return ResponseEntity.noContent().build();
	}

	/** Refuses the deleted users' tokens from now on. Also used by {@link AdminController}. */
	static void forgetDeletedUsers(ObjectProvider<AccountResolver> accountResolver, DeletedTenant deleted) {
		accountResolver.ifAvailable(resolver -> deleted.userSubjects().forEach(resolver::forgetDeleted));
	}

	@Override
	public ResponseEntity<List<TenantUserDto>> tenantUsers() {
		List<User> users = tenantService.users();
		Map<Long, UserUsage> usage = tenantService.usageByUser();
		Set<Long> withAttempts = removalService.usersWithTestAttempts();
		return ResponseEntity.ok(users.stream()
				.map(user -> toDto(user, usage.getOrDefault(user.getId(), UserUsage.none(user.getId())),
						withAttempts.contains(user.getId())))
				.toList());
	}

	@Override
	public ResponseEntity<Page<AuditEventDto>> tenantAuditEvents(Instant from, Instant to, String actor, String action,
			String objectType, String object, Pageable pageable) {
		AuditSearch search = auditMapper.toSearch(from, to, actor, action, objectType, object, null);
		return ResponseEntity.ok(tenantService.auditEvents(search, pageable).map(auditMapper::toDto));
	}

	@Override
	public ResponseEntity<Void> deactivateTenantUser(Long userId) {
		AdminController.forget(accountResolver, activationService.deactivateInOwnTenant(userId));
		return ResponseEntity.noContent().build();
	}

	@Override
	public ResponseEntity<Void> activateTenantUser(Long userId) {
		AdminController.forget(accountResolver, activationService.activateInOwnTenant(userId));
		return ResponseEntity.noContent().build();
	}

	@Override
	public ResponseEntity<Void> removeTenantUser(Long userId) {
		RemovedMember removed = removalService.remove(userId);
		accountResolver.ifAvailable(resolver -> resolver.forgetDeleted(removed.userSubject()));
		return ResponseEntity.noContent().build();
	}

	/** The cached account is forgotten, so the new role applies to the user's next request (KG-75). */
	@Override
	public ResponseEntity<Void> changeTenantUserRole(Long userId, TenantRoleInput input) {
		User changed = roleService.changeRole(userId, EnumParser.parse(Role.class, input.role()));
		accountResolver.ifAvailable(resolver -> resolver.evict(changed.getExternalId()));
		return ResponseEntity.noContent().build();
	}

	@Override
	public ResponseEntity<List<TenantInvitationDto>> tenantInvitations() {
		return ResponseEntity.ok(tenantService.invitations().stream().map(tenantInvitationMapper::toDto).toList());
	}

	@Override
	public ResponseEntity<List<TenantInvitationDto>> inviteToTenant(TenantInviteInput input) {
		return ResponseEntity.ok(tenantService.invite(input.emails(), roleOf(input), input.message()).stream()
				.map(tenantInvitationMapper::toDto).toList());
	}

	@Override
	public ResponseEntity<TenantInvitationDto> resendTenantInvitation(Long invitationId) {
		return ResponseEntity.ok(tenantInvitationMapper.toDto(tenantService.resendInvitation(invitationId)));
	}

	@Override
	public ResponseEntity<Void> revokeTenantInvitation(Long invitationId) {
		tenantService.revokeInvitation(invitationId);
		return ResponseEntity.noContent().build();
	}

	/** The invitation's role; TENANT_ADMIN when it names none. Also used by {@link TenantAdminController}. */
	static Role roleOf(TenantInviteInput input) {
		Role role = EnumParser.parse(Role.class, input.role());
		return role == null ? Role.TENANT_ADMIN : role;
	}

	@Override
	public ResponseEntity<List<TenantSettingDto>> tenantSettings() {
		return ResponseEntity.ok(tenantService.settings().stream().map(AdminController::toDto).toList());
	}

	@Override
	public ResponseEntity<List<TenantSettingDto>> saveTenantSettings(TenantSettingsInput input) {
		return ResponseEntity.ok(
				tenantService.saveSettings(input.values()).stream().map(AdminController::toDto).toList());
	}

	@Override
	public ResponseEntity<List<TenantSettingDto>> resetTenantSettings() {
		return ResponseEntity.ok(tenantService.resetSettings().stream().map(AdminController::toDto).toList());
	}

	private TenantUserDto toDto(User user, UserUsage usage, boolean hasTestsWithAttempts) {
		List<String> roles = user.getRoles().stream().sorted().map(Role::name).toList();
		return new TenantUserDto(user.getId(), user.getEmail(), user.getDisplayName(), roles, user.getCreatedAt(),
				user.getLastSeenAt(), accountMapper.toDto(usage), hasTestsWithAttempts,
				user.isActive() ? UserStatus.ACTIVE.name() : UserStatus.DEACTIVATED.name());
	}
}
