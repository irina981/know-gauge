package com.knowgauge.core.service.tenant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AuditAction;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.service.audit.Audited;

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
	@Audited(AuditAction.DELETE)
	public boolean deleteUser(User user, Long deletedBy) {
		return userRepository.softDelete(user.getId(), deletedBy);
	}
}
