package com.knowgauge.restapi.controller;

import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.knowgauge.contract.api.AdminApi;
import com.knowgauge.contract.dto.AuditEventDto;
import com.knowgauge.contract.dto.TenantSettingDto;
import com.knowgauge.contract.dto.TenantSettingsInput;
import com.knowgauge.contract.dto.TenantSummaryDto;
import com.knowgauge.contract.dto.UserSummaryDto;
import com.knowgauge.core.model.AuditSearch;
import com.knowgauge.core.model.TenantSearch;
import com.knowgauge.core.model.UserSearch;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.UserStatus;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.service.admin.TenantAdminService;
import com.knowgauge.core.service.admin.UserAdminService;
import com.knowgauge.core.service.account.AdminRoleService;
import com.knowgauge.core.service.account.UserActivationService;
import com.knowgauge.core.service.account.UserActivationService.ChangedUser;
import com.knowgauge.core.service.audit.AuditLogService;
import com.knowgauge.core.service.settings.SettingDefinition;
import com.knowgauge.core.service.settings.TenantSettingsService;
import com.knowgauge.core.service.tenant.TenantDeletionService;
import com.knowgauge.restapi.mapper.AdminMapper;
import com.knowgauge.restapi.mapper.AuditMapper;
import com.knowgauge.restapi.security.AccountResolver;
import com.knowgauge.restapi.security.Roles;
import com.knowgauge.restapi.util.EnumParser;

import jakarta.annotation.security.RolesAllowed;

/** Application administration. Everything under /api/admin needs the ADMIN role (SecurityConfig, ADR012). */
@RestController
public class AdminController implements AdminApi {

	private final TenantAdminService tenantAdminService;
	private final UserAdminService userAdminService;
	private final TenantSettingsService tenantSettingsService;
	private final AdminMapper adminMapper;

	private final TenantDeletionService deletionService;
	private final UserActivationService activationService;
	private final AdminRoleService adminRoleService;
	private final ObjectProvider<AccountResolver> accountResolver;
	private final AuditLogService auditLog;
	private final AuditMapper auditMapper;

	public AdminController(TenantAdminService tenantAdminService, UserAdminService userAdminService,
			TenantSettingsService tenantSettingsService, AdminMapper adminMapper,
			TenantDeletionService deletionService, UserActivationService activationService,
			AdminRoleService adminRoleService, ObjectProvider<AccountResolver> accountResolver,
			AuditLogService auditLog, AuditMapper auditMapper) {
		this.auditLog = auditLog;
		this.auditMapper = auditMapper;
		this.activationService = activationService;
		this.adminRoleService = adminRoleService;
		this.tenantAdminService = tenantAdminService;
		this.userAdminService = userAdminService;
		this.tenantSettingsService = tenantSettingsService;
		this.adminMapper = adminMapper;
		this.deletionService = deletionService;
		this.accountResolver = accountResolver;
	}

	@Override
	@RolesAllowed(Roles.ADMIN)
	public ResponseEntity<Void> deleteTenant(Long id) {
		TenantController.forgetDeletedUsers(accountResolver, deletionService.deleteTenant(id));
		return ResponseEntity.noContent().build();
	}

	@Override
	public ResponseEntity<TenantSummaryDto> tenant(Long id) {
		return ResponseEntity.ok(adminMapper.toDto(tenantAdminService.getTenant(id)));
	}

	@Override
	public ResponseEntity<Page<TenantSummaryDto>> tenants(String search, String type, Pageable pageable) {
		TenantSearch filter = new TenantSearch(search, EnumParser.parse(TenantType.class, type));
		return ResponseEntity.ok(tenantAdminService.listTenants(filter, pageable).map(adminMapper::toDto));
	}

	@Override
	public ResponseEntity<Page<UserSummaryDto>> users(String search, Long tenantId, String role, Boolean admin,
			String status, Pageable pageable) {
		UserSearch filter = new UserSearch(search, tenantId, EnumParser.parse(Role.class, role), admin,
				EnumParser.parse(UserStatus.class, status));
		return ResponseEntity.ok(userAdminService.listUsers(filter, pageable).map(adminMapper::toDto));
	}

	@Override
	public ResponseEntity<Page<AuditEventDto>> auditEvents(Instant from, Instant to, String actor, String action,
			String objectType, String object, Long tenantId, Pageable pageable) {
		AuditSearch search = auditMapper.toSearch(from, to, actor, action, objectType, object, tenantId);
		return ResponseEntity.ok(auditLog.all(search, pageable).map(auditMapper::toDto));
	}

	@Override
	@RolesAllowed(Roles.ADMIN)
	public ResponseEntity<Void> deactivateUser(Long userId) {
		forget(accountResolver, activationService.deactivatePersonal(userId));
		return ResponseEntity.noContent().build();
	}

	@Override
	@RolesAllowed(Roles.ADMIN)
	public ResponseEntity<Void> activateUser(Long userId) {
		forget(accountResolver, activationService.activatePersonal(userId));
		return ResponseEntity.noContent().build();
	}

	@Override
	@RolesAllowed(Roles.ADMIN)
	public ResponseEntity<Void> grantAdmin(Long userId) {
		forget(accountResolver, adminRoleService.grant(userId));
		return ResponseEntity.noContent().build();
	}

	@Override
	@RolesAllowed(Roles.ADMIN)
	public ResponseEntity<Void> revokeAdmin(Long userId) {
		forget(accountResolver, adminRoleService.revoke(userId));
		return ResponseEntity.noContent().build();
	}

	/** The user's next request reads their new state (KG-72, KG-73). Also used by {@link TenantController}. */
	static void forget(ObjectProvider<AccountResolver> accountResolver, ChangedUser changed) {
		accountResolver.ifAvailable(resolver -> resolver.evict(changed.userSubject()));
	}

	@Override
	public ResponseEntity<List<TenantSettingDto>> tenantSettings(Long id) {
		return ResponseEntity.ok(tenantSettingsService.list(id).stream().map(AdminController::toDto).toList());
	}

	@Override
	public ResponseEntity<List<TenantSettingDto>> saveTenantSettings(Long id, TenantSettingsInput input) {
		return ResponseEntity
				.ok(tenantSettingsService.setAll(id, input.values()).stream().map(AdminController::toDto).toList());
	}

	@Override
	public ResponseEntity<List<TenantSettingDto>> resetTenantSettings(Long id) {
		return ResponseEntity.ok(tenantSettingsService.resetAll(id).stream().map(AdminController::toDto).toList());
	}

	/** Also used by {@link TenantController}. */
	static TenantSettingDto toDto(TenantSettingsService.TenantSettingValue setting) {
		SettingDefinition d = setting.definition();
		return new TenantSettingDto(d.key(), d.group(), d.label(), d.description(), d.type().name(), d.min(), d.max(),
				d.options(), setting.suggestions(), setting.config().getType().name(), setting.systemValue(),
				setting.ownValue(), setting.value());
	}
}
