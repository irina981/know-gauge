package com.knowgauge.infra.repository.jpa.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.knowgauge.core.model.Tenant;
import com.knowgauge.infra.repository.jpa.entity.TenantEntity;

@Mapper(componentModel = "spring")
public interface TenantEntityMapper {
	Tenant toDomain(TenantEntity entity);

	@Mapping(target = "deletedAt", ignore = true)
	@Mapping(target = "deletedBy", ignore = true)
	TenantEntity toEntity(Tenant domain);
}
