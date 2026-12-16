package com.knowgauge.infra.repository.jpa.mapper;

import org.mapstruct.Mapper;

import com.knowgauge.core.model.AuditEvent;
import com.knowgauge.infra.repository.jpa.entity.AuditEventEntity;

@Mapper(componentModel = "spring")
public interface AuditEventEntityMapper {
	AuditEvent toDomain(AuditEventEntity entity);

	AuditEventEntity toEntity(AuditEvent domain);
}
