package com.knowgauge.core.service.tenant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.port.repository.UserRepository;

/** The short transaction of {@link TenantMemberRemovalServiceImpl}. */
@Service
public class TenantMemberRemovalTransactionalServiceImpl {

	private final UserRepository userRepository;

	public TenantMemberRemovalTransactionalServiceImpl(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	/**
	 * @param deletedBy the user themselves when they leave, the tenant admin who removes them otherwise
	 * @return whether the user was still there
	 */
	@Transactional
	public boolean deleteUser(Long userId, Long deletedBy) {
		return userRepository.softDelete(userId, deletedBy);
	}
}
