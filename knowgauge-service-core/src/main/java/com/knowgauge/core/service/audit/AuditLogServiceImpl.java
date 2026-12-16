package com.knowgauge.core.service.audit;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongPredicate;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.AuditEventSummary;
import com.knowgauge.core.model.AuditSearch;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.SettingOwner;
import com.knowgauge.core.model.enums.SettingType;
import com.knowgauge.core.port.repository.AuditEventRepository;
import com.knowgauge.core.service.settings.SettingDefinition;
import com.knowgauge.core.service.settings.SystemSettingsService;

@Service
public class AuditLogServiceImpl implements AuditLogService {

	/** What a tenant's admins see of a user or their tenant; the configuration's keys come on top, the limits' never. */
	private static final Set<String> SHOWN_TO_TENANT = Set.of(User.AUDIT_TENANT, User.AUDIT_ROLE, User.AUDIT_ACTIVE,
			Tenant.AUDIT_TYPE);

	private final AuditEventRepository repository;
	private final SystemSettingsService systemSettings;

	public AuditLogServiceImpl(AuditEventRepository repository, SystemSettingsService systemSettings) {
		this.repository = repository;
		this.systemSettings = systemSettings;
	}

	@Override
	@Transactional(readOnly = true)
	public Page<AuditEntry> all(AuditSearch search, Pageable pageable) {
		requireSortable(pageable);
		return entries(repository.findAll(search, pageable), name -> true, tenantId -> true);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<AuditEntry> ofTenant(long tenantId, AuditSearch search, Pageable pageable) {
		requireSortable(pageable);
		Set<String> shown = new HashSet<>(SHOWN_TO_TENANT);
		systemSettings.definitions(SettingOwner.TENANT).stream().map(SettingDefinition::key)
				.filter(key -> systemSettings.config(key).getType() == SettingType.CONFIG).forEach(shown::add);
		return entries(repository.findByTenantId(tenantId, shown, search, pageable), shown::contains,
				id -> id == tenantId);
	}

	/** Checked here: thrown from the repository it would be wrapped in a persistence exception (500, not 400). */
	private static void requireSortable(Pageable pageable) {
		for (Sort.Order order : pageable.getSort()) {
			if (!AuditSearch.SORTABLE.equals(order.getProperty())) {
				throw new IllegalArgumentException("Cannot sort the audit log by '" + order.getProperty()
						+ "'. Sortable: " + AuditSearch.SORTABLE);
			}
		}
	}

	private Page<AuditEntry> entries(Page<AuditEventSummary> page, Predicate<String> valueShown,
			LongPredicate tenantShown) {
		Set<Long> tenantIds = new HashSet<>();
		page.forEach(summary -> {
			Map<?, ?> moved = change(summary, User.AUDIT_TENANT);
			Stream.of("from", "to").map(moved::get).filter(Number.class::isInstance)
					.map(id -> ((Number) id).longValue()).filter(tenantShown::test).forEach(tenantIds::add);
		});
		Map<Long, String> tenantNames = repository.findTenantNames(tenantIds);
		Map<String, String> labels = new HashMap<>();
		systemSettings.definitions().forEach(setting -> labels.put(setting.key(), setting.label()));
		return page.map(summary -> new AuditEntry(summary, changes(summary, valueShown, labels, tenantNames)));
	}

	private static List<AuditEntry.Change> changes(AuditEventSummary summary, Predicate<String> valueShown,
			Map<String, String> labels, Map<Long, String> tenantNames) {
		Map<String, Object> details = summary.event().getDetails();
		if (details == null) {
			return List.of();
		}
		// Sorted, because jsonb does not keep the order of the keys.
		return details.keySet().stream().filter(valueShown).sorted().map(name -> {
			Map<?, ?> change = change(summary, name);
			Map<Long, String> names = User.AUDIT_TENANT.equals(name) ? tenantNames : null;
			return new AuditEntry.Change(name, labels.get(name), text(change.get("from"), names),
					text(change.get("to"), names));
		}).toList();
	}

	private static Map<?, ?> change(AuditEventSummary summary, String name) {
		Map<String, Object> details = summary.event().getDetails();
		return details != null && details.get(name) instanceof Map<?, ?> change ? change : Map.of();
	}

	/** @param tenantNames given when the value is a tenant's id: a tenant without a name here may not be shown */
	private static String text(Object value, Map<Long, String> tenantNames) {
		if (value == null) {
			return null;
		}
		return tenantNames == null ? value.toString() : tenantNames.get(((Number) value).longValue());
	}
}
