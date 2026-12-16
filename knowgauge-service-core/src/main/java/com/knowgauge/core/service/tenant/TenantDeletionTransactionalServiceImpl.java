package com.knowgauge.core.service.tenant;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AuditAction;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.vectorstore.VectorStore;
import com.knowgauge.core.service.audit.Audited;

/** Short transactions of {@link TenantDeletionServiceImpl}, one per schema (ADR011). */
@Service
public class TenantDeletionTransactionalServiceImpl {

	private final TenantRepository tenantRepository;
	private final VectorStore vectorStore;

	public TenantDeletionTransactionalServiceImpl(TenantRepository tenantRepository, VectorStore vectorStore) {
		this.tenantRepository = tenantRepository;
		this.vectorStore = vectorStore;
	}

	/** @return the number of embeddings deleted */
	@Transactional(transactionManager = "vectorTransactionManager")
	public long deleteEmbeddings(Long tenantId) {
		return vectorStore.deleteByTenantId(tenantId);
	}

	/**
	 * @param users the tenant's users, who are deleted with it: each gets an audit event of their own
	 * @return whether the tenant still existed
	 */
	@Transactional
	@Audited(AuditAction.DELETE)
	public boolean deleteRows(Tenant tenant, List<User> users, Long deletedBy) {
		return tenantRepository.deleteWithUsersAndContent(tenant.getId(), deletedBy);
	}
}
