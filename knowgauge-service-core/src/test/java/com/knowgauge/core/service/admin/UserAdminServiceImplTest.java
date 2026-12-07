package com.knowgauge.core.service.admin;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.knowgauge.core.model.UserSearch;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.port.repository.UserRepository;

class UserAdminServiceImplTest {

	private final UserRepository users = mock(UserRepository.class);
	private final UserAdminServiceImpl service = new UserAdminServiceImpl(users,
			Clock.fixed(Instant.parse("2026-11-24T10:00:00Z"), ZoneOffset.UTC));

	@BeforeEach
	void setUp() {
		when(users.findUserSummaries(any(), any(), any(), any())).thenReturn(Page.empty());
	}

	@Test
	void anUnknownSortPropertyIsRefusedBeforeTheQuery() {
		PageRequest page = PageRequest.of(0, 20, Sort.by("externalId"));

		assertThatThrownBy(() -> service.listUsers(new UserSearch(null, null, null, null, null), page))
				.isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Sortable: createdAt, email");
		verify(users, never()).findUserSummaries(any(), any(), any(), any());
	}

	@Test
	void everySortableColumnReachesTheRepositoryWithTheCurrentMonth() {
		UserSearch search = new UserSearch("ana", 3L, Role.TENANT_USER, false, null);
		for (String property : UserSearch.SORTABLE) {
			PageRequest page = PageRequest.of(0, 20, Sort.by(property));
			service.listUsers(search, page);
			verify(users).findUserSummaries(search, page, Instant.parse("2026-11-01T00:00:00Z"),
					Instant.parse("2026-12-01T00:00:00Z"));
		}
	}
}
