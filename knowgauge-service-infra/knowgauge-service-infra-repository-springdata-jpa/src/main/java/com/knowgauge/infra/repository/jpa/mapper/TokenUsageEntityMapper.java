package com.knowgauge.infra.repository.jpa.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import com.knowgauge.core.model.TokenUsage;
import com.knowgauge.infra.repository.jpa.entity.TokenUsageEntity;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TokenUsageEntityMapper {

	@Mapping(target = "id", ignore = true)
	TokenUsageEntity toEntity(TokenUsage usage);
}
