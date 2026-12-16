package com.knowgauge.core.service.admin;

import java.time.Clock;
import java.util.TreeSet;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.UserSearch;
import com.knowgauge.core.model.UserSummary;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.service.account.AccountProperties;
import com.knowgauge.core.service.usage.UsagePeriod;

@Service
public class UserAdminServiceImpl implements UserAdminService {

	private final UserRepository userRepository;
	private final AccountProperties accountProperties;
	private final Clock clock;

	@Autowired
	public UserAdminServiceImpl(UserRepository userRepository, AccountProperties accountProperties) {
		this(userRepository, accountProperties, Clock.systemUTC());
	}

	UserAdminServiceImpl(UserRepository userRepository, AccountProperties accountProperties, Clock clock) {
		this.userRepository = userRepository;
		this.accountProperties = accountProperties;
		this.clock = clock;
	}

	@Override
	@Transactional(readOnly = true)
	public Page<UserSummary> listUsers(UserSearch search, Pageable pageable) {
		// Checked here: thrown from the repository it would be wrapped in a persistence exception (500, not 400).
		for (Sort.Order order : pageable.getSort()) {
			if (!UserSearch.SORTABLE.contains(order.getProperty())) {
				throw new IllegalArgumentException("Cannot sort users by '" + order.getProperty() + "'. Sortable: "
						+ String.join(", ", new TreeSet<>(UserSearch.SORTABLE)));
			}
		}
		// This month (UTC), like the tenant list and the usage page.
		UsagePeriod month = UsagePeriod.currentMonth(clock);
		return userRepository.findUserSummaries(search, pageable, month.from(), month.to())
				.map(user -> user.withDefaultAdmin(
						user.roles().contains(Role.ADMIN) && accountProperties.isAdminEmail(user.email())));
	}
}
