package com.knowgauge.infra.repository.jpa.repository;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.knowgauge.infra.repository.jpa.entity.AuditEventEntity;

@Repository
public interface AuditEventJpaRepository extends JpaRepository<AuditEventEntity, Long> {

	@Modifying
	@Query("delete from AuditEventEntity e where e.occurredAt < :before")
	int deleteOccurredBefore(@Param("before") Instant before);
}
