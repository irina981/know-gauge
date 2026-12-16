package com.knowgauge.core.service.settings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.knowgauge.core.model.Setting;
import com.knowgauge.core.model.TenantSettings;
import com.knowgauge.core.model.enums.AuditAction;
import com.knowgauge.core.port.repository.SettingRepository;
import com.knowgauge.core.service.audit.Audited;

/** Audited changes to a tenant's own settings inside the caller's transaction (ADR024). */
@Component
public class TenantSettingsWriter {

	private final SettingRepository repository;

	public TenantSettingsWriter(SettingRepository repository) {
		this.repository = repository;
	}

	/**
	 * @param settings the tenant's own settings as they are now
	 * @param changes  valid values by key; {@code null} removes the own value
	 * @return the tenant's own settings after the change
	 */
	@Audited(AuditAction.UPDATE)
	public TenantSettings change(TenantSettings settings, Map<String, String> changes) {
		Map<String, Setting> rows = repository.findByTenantId(settings.tenantId()).stream()
				.collect(Collectors.toMap(Setting::getKey, Function.identity()));
		Map<String, String> values = new HashMap<>(settings.values());
		List<Setting> save = new ArrayList<>();
		List<Setting> remove = new ArrayList<>();
		changes.forEach((key, value) -> {
			Setting row = rows.get(key);
			if (value == null) {
				values.remove(key);
				if (row != null) {
					remove.add(row);
				}
				return;
			}
			values.put(key, value);
			if (row == null) {
				save.add(Setting.tenant(settings.tenantId(), key, value));
			} else {
				row.setValue(value);
				save.add(row);
			}
		});
		repository.deleteAll(remove);
		repository.saveAll(save);
		return new TenantSettings(settings.tenantId(), values);
	}

	/** Removes every own value. */
	@Audited(AuditAction.UPDATE)
	public TenantSettings reset(TenantSettings settings) {
		repository.deleteByTenantId(settings.tenantId());
		return new TenantSettings(settings.tenantId(), Map.of());
	}
}
