package com.knowgauge.core.service.account;

import java.util.Set;

import org.springframework.stereotype.Component;

import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AuditAction;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.service.audit.Audited;

/** Audited changes to a user inside the caller's transaction (ADR024). Each receives the user as it is before. */
@Component
public class UserWriter {

	private final UserRepository userRepository;

	public UserWriter(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Audited(AuditAction.CREATE)
	public User create(User user) {
		return userRepository.save(user);
	}

	@Audited(AuditAction.UPDATE)
	public User changeRoles(User user, Set<Role> roles) {
		user.setRoles(roles);
		return userRepository.save(user);
	}

	/** Moves the user into another tenant with the given roles (ADR015). */
	@Audited(AuditAction.UPDATE)
	public User move(User user, Long tenantId, Set<Role> roles) {
		user.setTenantId(tenantId);
		user.setRoles(roles);
		return userRepository.save(user);
	}
}
