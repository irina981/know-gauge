package com.knowgauge.core.service.usage;

import java.util.Optional;
import java.util.OptionalLong;

import org.springframework.stereotype.Component;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.Document;
import com.knowgauge.core.model.User;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.service.content.ContentScope;

/**
 * Which tenant pays for the AI calls on a document (ADR022): its tokens count towards that tenant's usage and monthly
 * limit. Not always the document's tenant: a library never pays.
 */
@Component
public class UsagePayer {

	private final ContentScope contentScope;
	private final UserRepository userRepository;
	private final ExecutionContext executionContext;

	public UsagePayer(ContentScope contentScope, UserRepository userRepository, ExecutionContext executionContext) {
		this.contentScope = contentScope;
		this.userRepository = userRepository;
		this.executionContext = executionContext;
	}

	/**
	 * Call it before the work switches to the document's tenant ({@link ExecutionContext#runAs}).
	 * <ul>
	 * <li>A tenant's own document: that tenant.</li>
	 * <li>A library document processed by a signed-in user: the user's tenant, which is the current one.</li>
	 * <li>A library document processed by a job: the tenant of whoever uploaded it.</li>
	 * </ul>
	 * In security mode {@code fixed} the configured tenant is everyone's workspace and pays, also when it is a library.
	 *
	 * @return the paying tenant; empty when no user caused the work (sample documents, a deleted uploader): nobody pays
	 *         and no limit applies
	 */
	public Optional<Long> forDocument(Document document) {
		if (!contentScope.isLibrary(document.getTenantId())) {
			return Optional.of(document.getTenantId());
		}
		OptionalLong userId = executionContext.userId();
		if (userId.isPresent() && userId.getAsLong() != ExecutionContext.SYSTEM_USER_ID) {
			return Optional.of(executionContext.tenantId());
		}
		return Optional.ofNullable(document.getCreatedBy()).flatMap(userRepository::findById).map(User::getTenantId)
				.filter(tenantId -> !contentScope.isLibrary(tenantId));
	}
}
