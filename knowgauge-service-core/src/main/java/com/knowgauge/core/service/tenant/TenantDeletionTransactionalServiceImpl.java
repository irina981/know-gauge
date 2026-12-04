package com.knowgauge.core.service.tenant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.vectorstore.VectorStore;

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

	/** @return whether the tenant still existed */
	@Transactional
	public boolean deleteRows(Long tenantId, Long deletedBy) {
		return tenantRepository.deleteWithUsersAndContent(tenantId, deletedBy);
	}
}
