package com.knowgauge.core.service.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.knowgauge.core.model.UserSearch;
import com.knowgauge.core.model.UserSummary;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.model.enums.UserStatus;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.service.account.AccountProperties;

class UserAdminServiceImplTest {

	private final UserRepository users = mock(UserRepository.class);
	private final AccountProperties account = new AccountProperties();
	private final UserAdminServiceImpl service = new UserAdminServiceImpl(users, account,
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

	@Test
	void onlyAnAdminWithAListedEmailIsADefaultAdmin() {
		account.setAdminEmails(List.of("Default@example.com", "member@example.com"));
		when(users.findUserSummaries(any(), any(), any(), any())).thenReturn(new PageImpl<>(List.of(
				summary(1, "default@example.com", Role.TENANT_ADMIN, Role.ADMIN),
				summary(2, "granted@example.com", Role.TENANT_ADMIN, Role.ADMIN),
				summary(3, "member@example.com", Role.TENANT_USER))));

		Page<UserSummary> page = service.listUsers(new UserSearch(null, null, null, null, null), PageRequest.of(0, 20));

		assertThat(page.getContent()).extracting(UserSummary::defaultAdmin).containsExactly(true, false, false);
	}

	private static UserSummary summary(long id, String email, Role... roles) {
		return new UserSummary(id, email, null, id, null, TenantType.PERSONAL, null, null, 0, 0, UserStatus.ACTIVE)
				.withRoles(Set.of(roles));
	}
}
