package com.knowgauge.restapi.mapper;

import java.util.List;
import java.util.Set;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import com.knowgauge.contract.dto.TenantSummaryDto;
import com.knowgauge.contract.dto.TokenPriceDto;
import com.knowgauge.contract.dto.TokenPriceSuggestionDto;
import com.knowgauge.contract.dto.UserSummaryDto;
import com.knowgauge.core.model.TenantSummary;
import com.knowgauge.core.model.TokenPrice;
import com.knowgauge.core.model.TokenPriceSuggestion;
import com.knowgauge.core.model.UserSummary;
import com.knowgauge.core.model.enums.Role;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AdminMapper {

	TenantSummaryDto toDto(TenantSummary workspace);

	UserSummaryDto toDto(UserSummary user);

	TokenPriceDto toDto(TokenPrice price);

	TokenPriceSuggestionDto toDto(TokenPriceSuggestion suggestion);

	/** In the order of {@link Role}: ADMIN first, then the tenant roles. */
	default List<String> roles(Set<Role> roles) {
		return roles.stream().sorted().map(Role::name).toList();
	}
}
