package com.knowgauge.core.service.tenant;

import org.springframework.stereotype.Component;

import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.enums.AuditAction;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.service.audit.Audited;

/** Audited creation of a tenant inside the caller's transaction (ADR024). */
@Component
public class TenantWriter {

	private final TenantRepository tenantRepository;

	public TenantWriter(TenantRepository tenantRepository) {
		this.tenantRepository = tenantRepository;
	}

	@Audited(AuditAction.CREATE)
	public Tenant create(Tenant tenant) {
		return tenantRepository.save(tenant);
	}
}
