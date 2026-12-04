package com.knowgauge.core.service.admin;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.knowgauge.core.model.UserSearch;
import com.knowgauge.core.model.UserSummary;

/** The users of every tenant for an {@code ADMIN} (KG-76). */
public interface UserAdminService {

	/**
	 * Users with their tenant, roles and this month's tests and tokens, filtered, sorted and paged.
	 *
	 * @throws IllegalArgumentException for an unknown sort property
	 */
	Page<UserSummary> listUsers(UserSearch search, Pageable pageable);
}
