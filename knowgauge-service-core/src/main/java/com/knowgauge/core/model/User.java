package com.knowgauge.core.model;

import java.time.Instant;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.knowgauge.core.model.enums.AuditObjectType;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.UserStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * A person who signs in through the identity provider (Keycloak). The local row
 * links the provider's subject to a tenant; the provider owns the password and
 * email verification. KnowGauge owns the roles (ADR012).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class User extends AuditableObject implements AuditedObject {

	/** The audit value that names the user's tenant. */
	public static final String AUDIT_TENANT = "tenant";
	public static final String AUDIT_ROLE = "role";
	public static final String AUDIT_ACTIVE = "active";

	/** Subject ({@code sub} claim) of the identity provider; unique. */
	private String externalId;

	/** The one tenant the user belongs to; changes when they accept a workspace invitation (ADR015). */
	private Long tenantId;

	/**
	 * The user's roles (table {@code user_roles}, ADR012): {@link Role#TENANT_ADMIN} of their tenant for every user,
	 * plus {@link Role#ADMIN} for application admins. Kept by KnowGauge, never taken from the identity provider.
	 */
	@Builder.Default
	private Set<Role> roles = EnumSet.noneOf(Role.class);

	/** Email from the identity provider at the last sign-in. */
	private String email;

	private String displayName;

	/** When the service last resolved the user from a token (not on every request). */
	private Instant lastSeenAt;

	/** Settings the user chose for the app; {@code null} until they change one. */
	private UserPreferences preferences;

	/**
	 * Whether the user may use KnowGauge (KG-73). Changed only through {@code UserRepository.setStatus}, never by
	 * saving the user; who changed it last, and when, is in {@code updatedBy} / {@code updatedAt}.
	 */
	@Builder.Default
	private UserStatus status = UserStatus.ACTIVE;

	public boolean hasRole(Role role) {
		return roles != null && roles.contains(role);
	}

	public boolean isActive() {
		return status != UserStatus.DEACTIVATED;
	}

	@Override
	public AuditObjectType auditObjectType() {
		return AuditObjectType.USER;
	}

	@Override
	public Long auditTenantId() {
		return tenantId;
	}

	/** Not the name and email: the kept row has them, also of a deleted user (KG-80). */
	@Override
	public Map<String, Object> auditValues() {
		Map<String, Object> values = new LinkedHashMap<>();
		values.put(AUDIT_TENANT, tenantId);
		values.put(AUDIT_ROLE, roles == null ? null
				: roles.stream().filter(role -> role != Role.ADMIN).map(Role::name).sorted().findFirst().orElse(null));
		values.put("admin", hasRole(Role.ADMIN));
		values.put(AUDIT_ACTIVE, isActive());
		return values;
	}
}
