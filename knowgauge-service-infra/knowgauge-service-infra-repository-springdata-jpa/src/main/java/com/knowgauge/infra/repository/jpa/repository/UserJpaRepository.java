package com.knowgauge.infra.repository.jpa.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.knowgauge.infra.repository.jpa.entity.UserEntity;

@Repository
public interface UserJpaRepository extends JpaRepository<UserEntity, Long> {

	Optional<UserEntity> findByExternalId(String externalId);

	List<UserEntity> findByTenantId(Long tenantId);

	/** Native: the entity's restriction hides deleted users from JPQL (KG-80). */
	@Query(value = "SELECT EXISTS (SELECT 1 FROM users WHERE external_id = :externalId AND deleted_at IS NOT NULL)", nativeQuery = true)
	boolean existsDeletedByExternalId(String externalId);

	/** Native, as above: the display name, else the email, of a deleted user. */
	@Query(value = "SELECT COALESCE(display_name, email) FROM users WHERE id = :id AND deleted_at IS NOT NULL", nativeQuery = true)
	Optional<String> findDeletedUserName(Long id);
}
