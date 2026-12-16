package com.knowgauge.core.service.account;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.exception.ResourceNotFoundException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.UserPreferences;
import com.knowgauge.core.model.TenantInvitation;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.port.repository.TenantInvitationRepository;
import com.knowgauge.core.service.settings.TenantSettingsService;
import com.knowgauge.core.service.tenant.TenantJoiner;
import com.knowgauge.core.service.tenant.TenantWriter;
import com.knowgauge.core.util.Emails;

import lombok.extern.slf4j.Slf4j;

/** Short transactions of {@link AccountServiceImpl}. */
@Slf4j
@Service
public class AccountTransactionalServiceImpl {

	private static final String DEFAULT_TENANT_NAME = "Personal workspace";

	private final UserRepository userRepository;
	private final TenantRepository tenantRepository;
	private final AccountProperties properties;
	private final TenantSettingsService tenantSettings;
	private final TenantInvitationRepository invitationRepository;
	private final TenantJoiner joiner;
	private final UserWriter userWriter;
	private final TenantWriter tenantWriter;

	public AccountTransactionalServiceImpl(UserRepository userRepository, TenantRepository tenantRepository,
			AccountProperties properties, TenantSettingsService tenantSettings,
			TenantInvitationRepository invitationRepository, TenantJoiner joiner,
			UserWriter userWriter, TenantWriter tenantWriter) {
		this.userRepository = userRepository;
		this.tenantRepository = tenantRepository;
		this.properties = properties;
		this.tenantSettings = tenantSettings;
		this.invitationRepository = invitationRepository;
		this.joiner = joiner;
		this.userWriter = userWriter;
		this.tenantWriter = tenantWriter;
	}

	@Transactional
	public User signIn(String externalId, String email, boolean emailVerified, String displayName) {
		Instant now = Instant.now();
		Optional<User> existing = userRepository.findByExternalId(externalId);
		if (existing.isPresent()) {
			User user = existing.get();
			// Their requests are refused (KG-73): nothing to note, and updated_at / updated_by keep who deactivated them.
			if (!user.isActive()) {
				return user;
			}
			// The provider owns these: keep them as it reports them now.
			if (email != null && !Objects.equals(email, user.getEmail())) {
				user.setEmail(email);
			}
			if (displayName != null && !Objects.equals(displayName, user.getDisplayName())) {
				user.setDisplayName(displayName);
			}
			user.setLastSeenAt(now);
			if (mayBeAdminInTheirTenant(user) && becomesAdmin(user, emailVerified)) {
				User admin = userWriter.changeRoles(user, withAdmin(user));
				giveAdminTenantNoLimits(admin);
				return admin;
			}
			return userRepository.save(user);
		}
		// Their token may still be valid for minutes; without this it would sign in a new user (KG-80, ADR021).
		if (userRepository.isDeleted(externalId)) {
			throw new IllegalArgumentException("This account was deleted.");
		}
		Optional<User> invited = joinInvitedTenant(externalId, email, emailVerified, displayName, now);
		if (invited.isPresent()) {
			return invited.get();
		}
		return createWithPersonalTenant(externalId, email, emailVerified, displayName, now);
	}

	/**
	 * A first sign-in with a verified email that has a pending workspace invitation (ADR015) joins that workspace (the
	 * oldest invitation) instead of getting an empty personal one. Others stay pending: accepting one later moves the
	 * user again.
	 */
	private Optional<User> joinInvitedTenant(String externalId, String email, boolean emailVerified,
			String displayName, Instant now) {
		String address = emailVerified ? Emails.normalizeOrNull(email) : null;
		if (address == null) {
			return Optional.empty();
		}
		Optional<TenantInvitation> pending = invitationRepository.findOldestPendingByEmail(address);
		if (pending.isEmpty()) {
			return Optional.empty();
		}
		TenantInvitation invitation = pending.get();
		Optional<Tenant> tenant = tenantRepository.findById(invitation.getTenantId());
		boolean takenPersonal = tenant.isPresent() && tenant.get().getType() == TenantType.PERSONAL
				&& tenant.get().getOwnerUserId() != null;
		if (tenant.isEmpty() || tenant.get().getType() == TenantType.LIBRARY || takenPersonal) {
			return Optional.empty();
		}
		// An admin is never in an organization (KG-72): they get a personal workspace, the invitation stays pending.
		if (tenant.get().getType() == TenantType.ORGANIZATION && properties.isAdminEmail(email)) {
			log.warn("First sign-in: invitation {} to organization {} not accepted, the email is in kg.account.admin-emails",
					invitation.getId(), tenant.get().getId());
			return Optional.empty();
		}
		User newUser = User.builder().externalId(externalId).roles(EnumSet.noneOf(Role.class)).email(email)
				.displayName(displayName).lastSeenAt(now).build();
		// An admin keeps ADMIN, but the workspace keeps the limits it was given (no "no limits" as for their own).
		if (becomesAdmin(newUser, emailVerified)) {
			newUser.setRoles(withAdmin(newUser));
		}
		User user = joiner.join(newUser, invitation, tenant.get(), now);
		log.info("First sign-in: user {} joined tenant {} through invitation {}", user.getId(), tenant.get().getId(),
				invitation.getId());
		return Optional.of(user);
	}

	@Transactional(readOnly = true)
	public Optional<Tenant> findTenant(Long tenantId) {
		return tenantRepository.findById(tenantId);
	}

	@Transactional(readOnly = true)
	public UserPreferences getPreferences(Long userId) {
		if (userId == null) {
			return UserPreferences.defaults();
		}
		return userRepository.findById(userId).map(User::getPreferences).orElseGet(UserPreferences::defaults);
	}

	@Transactional
	public UserPreferences updatePreferences(Long userId, UserPreferences preferences) {
		User user = (userId == null ? Optional.<User>empty() : userRepository.findById(userId))
				.orElseThrow(() -> new ResourceNotFoundException("No stored user to keep the settings for."));
		user.setPreferences(preferences);
		return userRepository.save(user).getPreferences();
	}

	private User createWithPersonalTenant(String externalId, String email, boolean emailVerified, String displayName,
			Instant now) {
		String tenantName = displayName != null ? displayName : email != null ? email : DEFAULT_TENANT_NAME;
		Tenant tenant = tenantWriter
				.create(Tenant.builder().type(TenantType.PERSONAL).name(tenantName).build());
		// Every user administers their own tenant for now; more roles come with organization tenants.
		User newUser = User.builder().externalId(externalId).tenantId(tenant.getId())
				.roles(EnumSet.of(Role.TENANT_ADMIN)).email(email).displayName(displayName).lastSeenAt(now).build();
		boolean madeAdmin = becomesAdmin(newUser, emailVerified);
		if (madeAdmin) {
			newUser.setRoles(withAdmin(newUser));
		}
		User user = userWriter.create(newUser);
		tenant.setOwnerUserId(user.getId());
		tenantRepository.save(tenant);
		if (madeAdmin) {
			giveAdminTenantNoLimits(user);
		}
		log.info("First sign-in: user {} created with personal tenant {}", user.getId(), tenant.getId());
		return user;
	}

	/** Only the user of a personal workspace becomes an admin (KG-72). Looks only when a listed email is no admin yet. */
	private boolean mayBeAdminInTheirTenant(User user) {
		if (user.hasRole(Role.ADMIN) || !properties.isAdminEmail(user.getEmail())) {
			return true;
		}
		boolean personal = user.getTenantId() != null && tenantRepository.findById(user.getTenantId())
				.filter(tenant -> tenant.getType() == TenantType.PERSONAL).isPresent();
		if (!personal) {
			log.warn("User {} is in kg.account.admin-emails but not made ADMIN: tenant {} is not a personal one",
					user.getId(), user.getTenantId());
		}
		return personal;
	}

	/**
	 * Makes the first application admins: a verified email listed in {@code kg.account.admin-emails} gets ADMIN.
	 * Only adds; an admin keeps the role when their email leaves the list.
	 *
	 * @return whether the user gets the role now; the caller adds it
	 */
	private boolean becomesAdmin(User user, boolean emailVerified) {
		if (emailVerified && !user.hasRole(Role.ADMIN) && properties.isAdminEmail(user.getEmail())) {
			log.info("Subject {} granted ADMIN: their verified email is in kg.account.admin-emails", user.getExternalId());
			return true;
		}
		return false;
	}

	private static Set<Role> withAdmin(User user) {
		Set<Role> roles = EnumSet.of(Role.ADMIN);
		if (user.getRoles() != null) {
			roles.addAll(user.getRoles());
		}
		return roles;
	}

	/**
	 * An application admin's own tenant has no limits (ADR014): its own value 0 for each, which an admin may change
	 * later on the Workspaces page.
	 */
	private void giveAdminTenantNoLimits(User admin) {
		tenantSettings.setUnlimited(admin.getTenantId());
		log.info("Tenant {} of admin user {} set to no limits", admin.getTenantId(), admin.getId());
	}
}
