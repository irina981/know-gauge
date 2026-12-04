package com.knowgauge.core.service.tenant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.port.repository.UserRepository;

/** The short transaction of {@link TenantLeavingServiceImpl}. */
@Service
public class TenantLeavingTransactionalServiceImpl {

	private final UserRepository userRepository;

	public TenantLeavingTransactionalServiceImpl(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	/** @return whether the user was still there */
	@Transactional
	public boolean deleteUser(Long userId) {
		return userRepository.softDelete(userId, userId);
	}
}
