package com.knowgauge.infra.repository.jpa.entity;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.Type;

import com.knowgauge.core.model.UserPreferences;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.UserStatus;

import io.hypersistence.utils.hibernate.type.json.JsonType;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** A deleted user (KG-80) keeps its row but is left out of every query. */
@Entity
@SQLRestriction("deleted = false")
@Getter
@Setter
@Table(name = "users")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class UserEntity extends AuditableEntity {

	@Column(name = "external_id", nullable = false, unique = true, updatable = false)
	private String externalId;

	/** {@code null} only for the system user (id 0). Changes when the user accepts a workspace invitation (ADR015). */
	@Column(name = "tenant_id")
	private Long tenantId;

	/** Rows of {@code user_roles} (ADR012); empty for the system user (id 0). Loaded with the user. */
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
	@Column(name = "role_code", length = 30, nullable = false)
	@Enumerated(EnumType.STRING)
	@Builder.Default
	private Set<Role> roles = new HashSet<>();

	@Column(length = 320)
	private String email;

	@Column(name = "display_name", length = 200)
	private String displayName;

	/**
	 * Set only by native updates: {@code TenantJpaRepositoryAdapter.deleteWithUsersAndContent} (KG-80) and
	 * {@code UserJpaRepositoryAdapter.softDelete} (KG-77), which also set {@code updated_at} / {@code updated_by}.
	 */
	@Column(name = "deleted", nullable = false, insertable = false, updatable = false)
	private boolean deleted;

	/**
	 * Set only by native updates ({@code UserJpaRepositoryAdapter.setStatus}, KG-73), which also set
	 * {@code updated_at} / {@code updated_by}, so a sign-in saving the user at the same moment cannot undo it.
	 */
	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, insertable = false, updatable = false, length = 20)
	private UserStatus status;

	@Column(name = "last_seen_at")
	private Instant lastSeenAt;

	/** {@code null} until the user changes a setting. */
	@Column(name = "preferences_json", columnDefinition = "jsonb")
	@Type(JsonType.class)
	private UserPreferences preferences;
}
