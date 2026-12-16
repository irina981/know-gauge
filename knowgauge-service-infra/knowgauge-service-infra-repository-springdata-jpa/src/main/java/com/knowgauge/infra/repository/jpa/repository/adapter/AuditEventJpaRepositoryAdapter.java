package com.knowgauge.infra.repository.jpa.repository.adapter;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.AuditEvent;
import com.knowgauge.core.port.repository.AuditEventRepository;
import com.knowgauge.infra.repository.jpa.mapper.AuditEventEntityMapper;
import com.knowgauge.infra.repository.jpa.repository.AuditEventJpaRepository;

@Repository
public class AuditEventJpaRepositoryAdapter implements AuditEventRepository {

	private final AuditEventJpaRepository jpaRepository;
	private final AuditEventEntityMapper mapper;

	public AuditEventJpaRepositoryAdapter(AuditEventJpaRepository jpaRepository, AuditEventEntityMapper mapper) {
		this.jpaRepository = jpaRepository;
		this.mapper = mapper;
	}

	@Override
	@Transactional
	public void appendAll(List<AuditEvent> events) {
		if (events.stream().anyMatch(event -> event.getId() != null)) {
			throw new IllegalArgumentException("Audit events are append-only");
		}
		jpaRepository.saveAll(events.stream().map(mapper::toEntity).toList());
	}

	@Override
	@Transactional
	public int deleteOccurredBefore(Instant before) {
		return jpaRepository.deleteOccurredBefore(before);
	}
}
