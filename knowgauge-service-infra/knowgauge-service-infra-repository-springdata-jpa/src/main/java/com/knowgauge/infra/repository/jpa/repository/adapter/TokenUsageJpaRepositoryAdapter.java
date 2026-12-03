package com.knowgauge.infra.repository.jpa.repository.adapter;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.TokenUsage;
import com.knowgauge.core.port.repository.TokenUsageRepository;
import com.knowgauge.infra.repository.jpa.mapper.TokenUsageEntityMapper;
import com.knowgauge.infra.repository.jpa.repository.TokenUsageJpaRepository;

@Repository
public class TokenUsageJpaRepositoryAdapter implements TokenUsageRepository {

	private final TokenUsageJpaRepository jpaRepository;
	private final TokenUsageEntityMapper mapper;

	public TokenUsageJpaRepositoryAdapter(TokenUsageJpaRepository jpaRepository, TokenUsageEntityMapper mapper) {
		this.jpaRepository = jpaRepository;
		this.mapper = mapper;
	}

	// Of its own: a transaction around the call that rolls back must not undo what was used.
	@Override
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void save(TokenUsage usage) {
		jpaRepository.save(mapper.toEntity(usage));
	}
}
