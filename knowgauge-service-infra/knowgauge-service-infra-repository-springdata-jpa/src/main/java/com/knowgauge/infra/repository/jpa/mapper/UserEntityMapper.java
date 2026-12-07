package com.knowgauge.infra.repository.jpa.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.knowgauge.core.model.User;
import com.knowgauge.infra.repository.jpa.entity.UserEntity;

@Mapper(componentModel = "spring")
public interface UserEntityMapper {
	User toDomain(UserEntity entity);

	@Mapping(target = "deleted", ignore = true)
	@Mapping(target = "deactivatedAt", ignore = true)
	@Mapping(target = "deactivatedBy", ignore = true)
	UserEntity toEntity(User domain);
}
