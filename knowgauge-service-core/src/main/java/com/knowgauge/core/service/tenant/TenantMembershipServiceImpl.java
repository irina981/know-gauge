package com.knowgauge.core.service.tenant;

import java.util.OptionalLong;

import org.springframework.stereotype.Service;

import com.knowgauge.core.context.ExecutionContext;

import lombok.extern.slf4j.Slf4j;

/**
 * Not transactional: accepting commits the move first, then deletes the personal workspace the user left (ADR021),
 * whose files and embeddings are outside the main database.
 */
@Slf4j
@Service
public class TenantMembershipServiceImpl implements TenantMembershipService {

	private final TenantMembershipTransactionalServiceImpl transactional;
	private final TenantDeletionService deletionService;
	private final ExecutionContext executionContext;

	public TenantMembershipServiceImpl(TenantMembershipTransactionalServiceImpl transactional,
			TenantDeletionService deletionService, ExecutionContext executionContext) {
		this.transactional = transactional;
		this.deletionService = deletionService;
		this.executionContext = executionContext;
	}

	@Override
	public InvitationPreview preview(String token) {
		return transactional.preview(token);
	}

	@Override
	public Joined accept(String token, boolean emailVerified) {
		Joined joined = transactional.accept(token, emailVerified);
		OptionalLong userId = executionContext.userId();
		if (joined.previousTenantId() != null && userId.isPresent()) {
			try {
				deletionService.deleteLeftTenant(joined.previousTenantId(), userId.getAsLong());
			} catch (RuntimeException e) {
				// The user has joined; the workspace they left stays until an ADMIN deletes it.
				log.error("User {} joined tenant {}, but the tenant they left ({}) could not be deleted: {}",
						userId.getAsLong(), joined.tenantId(), joined.previousTenantId(), e.getMessage(), e);
			}
		}
		return joined;
	}
}
