package com.knowgauge.core.service.account;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.context.CurrentRolesProvider;
import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.exception.AdminRoleConflictException;
import com.knowgauge.core.exception.PermissionDeniedException;
import com.knowgauge.core.exception.ResourceNotFoundException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.service.account.UserActivationService.ChangedUser;
import com.knowgauge.core.service.settings.TenantSettingsService;

import lombok.extern.slf4j.Slf4j;

/**
 * One short transaction each: no external calls. Both lock the admins' roles first, so two admins revoking each other
 * at the same moment run one after the other and the second is refused: someone is always left.
 */
@Slf4j
@Service
public class AdminRoleServiceImpl implements AdminRoleService {

	private final UserRepository userRepository;
	private final TenantRepository tenantRepository;
	private final AccountProperties properties;
	private final TenantSettingsService tenantSettings;
	private final CurrentRolesProvider rolesProvider;
	private final ExecutionContext executionContext;

	public AdminRoleServiceImpl(UserRepository userRepository, TenantRepository tenantRepository,
			AccountProperties properties, TenantSettingsService tenantSettings, CurrentRolesProvider rolesProvider,
			ExecutionContext executionContext) {
		this.userRepository = userRepository;
		this.tenantRepository = tenantRepository;
		this.properties = properties;
		this.tenantSettings = tenantSettings;
		this.rolesProvider = rolesProvider;
		this.executionContext = executionContext;
	}

	@Override
	@Transactional
	public ChangedUser grant(Long userId) {
		Long callerId = requireAdmin(userRepository.lockAdminIds());
		User user = requireUser(userId);
		ChangedUser changed = new ChangedUser(user.getId(), user.getExternalId());
		if (user.hasRole(Role.ADMIN)) {
			return changed;
		}
		boolean personal = user.getTenantId() != null && tenantRepository.findById(user.getTenantId())
				.map(Tenant::getType).filter(type -> type == TenantType.PERSONAL).isPresent();
		if (!personal) {
			throw new AdminRoleConflictException(
					"Only the user of a personal workspace can become an application admin.");
		}
		if (!user.isActive()) {
			throw new AdminRoleConflictException("This user is deactivated. Reactivate them first.");
		}
		Set<Role> roles = rolesOf(user);
		roles.add(Role.ADMIN);
		user.setRoles(roles);
		userRepository.save(user);
		tenantSettings.setUnlimited(user.getTenantId());
		log.info("User {} granted ADMIN to user {}; their tenant {} has no limits now", callerId, userId,
				user.getTenantId());
		return changed;
	}

	@Override
	@Transactional
	public ChangedUser revoke(Long userId) {
		List<Long> adminIds = userRepository.lockAdminIds();
		Long callerId = requireAdmin(adminIds);
		User user = requireUser(userId);
		ChangedUser changed = new ChangedUser(user.getId(), user.getExternalId());
		if (!user.hasRole(Role.ADMIN)) {
			return changed;
		}
		if (properties.isAdminEmail(user.getEmail())) {
			throw new AdminRoleConflictException("The default application admin always keeps the admin role.");
		}
		if (Objects.equals(user.getId(), callerId)) {
			throw new AdminRoleConflictException("You cannot revoke your own admin role.");
		}
		if (adminIds.stream().allMatch(id -> Objects.equals(id, user.getId()))) {
			throw new AdminRoleConflictException("The last application admin keeps the admin role.");
		}
		Set<Role> roles = rolesOf(user);
		roles.remove(Role.ADMIN);
		user.setRoles(roles);
		userRepository.save(user);
		log.info("User {} revoked ADMIN from user {}", callerId, userId);
		return changed;
	}

	private User requireUser(Long userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
	}

	private static Set<Role> rolesOf(User user) {
		Set<Role> roles = EnumSet.noneOf(Role.class);
		if (user.getRoles() != null) {
			roles.addAll(user.getRoles());
		}
		return roles;
	}

	/**
	 * @param adminIds the admins as the database has them now: the request's roles may be older than a revoke
	 * @return the signed-in application admin's user id
	 */
	private Long requireAdmin(List<Long> adminIds) {
		Optional<Set<Role>> roles = rolesProvider.currentRoles();
		OptionalLong userId = executionContext.userId();
		if (roles.isEmpty() || userId.isEmpty()) {
			throw new PermissionDeniedException("Changing the admin role needs a signed-in user.");
		}
		if (!roles.get().contains(Role.ADMIN) || !adminIds.contains(userId.getAsLong())) {
			throw new PermissionDeniedException("Only an application admin can change who is one.");
		}
		return userId.getAsLong();
	}
}
