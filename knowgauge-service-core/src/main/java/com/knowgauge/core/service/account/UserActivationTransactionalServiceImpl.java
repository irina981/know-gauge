package com.knowgauge.core.service.account;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.enums.UserStatus;
import com.knowgauge.core.port.repository.UserRepository;

/** The short transactions of {@link UserActivationServiceImpl}. */
@Service
public class UserActivationTransactionalServiceImpl {

	private final UserRepository userRepository;

	public UserActivationTransactionalServiceImpl(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	/** @return whether the user was active and is deactivated now */
	@Transactional
	public boolean deactivate(Long userId, Long deactivatedBy) {
		return userRepository.setStatus(userId, UserStatus.DEACTIVATED, deactivatedBy);
	}

	/** @return whether the user was deactivated and is active now */
	@Transactional
	public boolean activate(Long userId, Long activatedBy) {
		return userRepository.setStatus(userId, UserStatus.ACTIVE, activatedBy);
	}
}
