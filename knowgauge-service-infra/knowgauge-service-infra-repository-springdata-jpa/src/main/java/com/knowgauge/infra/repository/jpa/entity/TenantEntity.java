package com.knowgauge.infra.repository.jpa.entity;

import java.time.Instant;

import org.hibernate.annotations.SQLRestriction;

import com.knowgauge.core.model.enums.TenantType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** A deleted tenant (KG-80) keeps its row but is left out of every query. */
@Entity
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@Table(name = "tenants")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class TenantEntity extends AuditableEntity {

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private TenantType type;

	@Column(nullable = false, length = 200)
	private String name;

	@Column(name = "owner_user_id")
	private Long ownerUserId;

	/** Set only by {@code TenantJpaRepositoryAdapter.deleteWithUsersAndContent} (KG-80). */
	@Column(name = "deleted_at", insertable = false, updatable = false)
	private Instant deletedAt;

	@Column(name = "deleted_by", insertable = false, updatable = false)
	private Long deletedBy;
}
