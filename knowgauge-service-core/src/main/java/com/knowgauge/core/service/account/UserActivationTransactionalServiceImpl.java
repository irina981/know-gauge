package com.knowgauge.core.service.account;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AuditAction;
import com.knowgauge.core.model.enums.UserStatus;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.service.audit.Audited;

/** The short transactions of {@link UserActivationServiceImpl}. */
@Service
public class UserActivationTransactionalServiceImpl {

	private final UserRepository userRepository;

	public UserActivationTransactionalServiceImpl(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	/** @return whether the user was active and is deactivated now */
	@Transactional
	@Audited(AuditAction.UPDATE)
	public boolean deactivate(User user, Long deactivatedBy) {
		return setStatus(user, UserStatus.DEACTIVATED, deactivatedBy);
	}

	/** @return whether the user was deactivated and is active now */
	@Transactional
	@Audited(AuditAction.UPDATE)
	public boolean activate(User user, Long activatedBy) {
		return setStatus(user, UserStatus.ACTIVE, activatedBy);
	}

	private boolean setStatus(User user, UserStatus status, Long changedBy) {
		boolean changed = userRepository.setStatus(user.getId(), status, changedBy);
		if (changed) {
			user.setStatus(status);
		}
		return changed;
	}
}
