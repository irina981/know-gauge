package com.knowgauge.restapi.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import com.knowgauge.contract.dto.TopicDto;
import com.knowgauge.contract.dto.TopicCreateInput;
import com.knowgauge.contract.dto.TopicTreeNodeInput;
import com.knowgauge.contract.dto.TopicUpdateInput;
import com.knowgauge.core.model.Topic;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.ERROR,
    uses = ContentAccessMapping.class
)
public interface TopicMapper {

    /**
     * Input DTO -> Domain
     * For create requests you usually ignore id and let persistence assign it.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tenantId", source = "libraryTenantId") // only read for a root topic (ADR015)
    @Mapping(target = "children", ignore = true)
    @Mapping(target = "path", ignore = true)
    @Mapping(target = "position", ignore = true)
    @Mapping(target = "createdAt", ignore = true)      // set by service/DB
    @Mapping(target = "createdBy", ignore = true)      // set by service/DB
    @Mapping(target = "updatedAt", ignore = true)      // set by service/DB
    @Mapping(target = "updatedBy", ignore = true)      // set by service/DB
    Topic toDomain(TopicCreateInput input);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tenantId", source = "libraryTenantId") // only read on the root node (ADR015)
    @Mapping(target = "parentId", ignore = true) // set later in service while linking tree
    @Mapping(target = "path", ignore = true)
    @Mapping(target = "position", ignore = true)
    @Mapping(target = "createdAt", ignore = true)      // set by service/DB
    @Mapping(target = "createdBy", ignore = true)      // set by service/DB
    @Mapping(target = "updatedAt", ignore = true)      // set by service/DB
    @Mapping(target = "updatedBy", ignore = true)      // set by service/DB
    Topic toDomain(TopicTreeNodeInput input);

    /**
     * Update input -> Domain. Only name and description are updatable; the id is taken from the path.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tenantId", ignore = true)
    @Mapping(target = "parentId", ignore = true)
    @Mapping(target = "path", ignore = true)
    @Mapping(target = "position", ignore = true)
    @Mapping(target = "children", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    Topic toDomain(TopicUpdateInput input);

    /**
     * Domain -> Response DTO
     * If Topic has children, MapStruct will map List<Topic> -> List<TopicDto> automatically.
     */
    @Mapping(target = "readOnly", source = "tenantId", qualifiedByName = "readOnly")
    @Mapping(target = "shared", source = "tenantId", qualifiedByName = "shared")
    @Mapping(target = "libraryTenantId", source = "tenantId", qualifiedByName = "libraryTenantId")
    TopicDto toDto(Topic topic);
}
