package com.knowgauge.core.port.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.knowgauge.core.model.User;
import com.knowgauge.core.model.UserSearch;
import com.knowgauge.core.model.UserSummary;

public interface UserRepository {
	User save(User user);

	Optional<User> findById(Long id);

	/** @param externalId the identity provider's subject ({@code sub}) */
	Optional<User> findByExternalId(String externalId);

	/** @return the users whose one tenant is the given one */
	List<User> findByTenantId(Long tenantId);

	/** @return whether a deleted user (KG-80) had this identity provider subject: their tokens are refused for good */
	boolean isDeleted(String externalId);

	/**
	 * The name of a deleted user (KG-80), whose row the other queries leave out: someone who left their organization
	 * (KG-77) stays named on what they created.
	 *
	 * @return the display name, else the email; empty when the user is not deleted or unknown
	 */
	Optional<String> findDeletedUserName(Long id);

	/**
	 * Soft deletes one user (KG-77): {@code deleted} is set, {@code updated_at} / {@code updated_by} record when and by
	 * whom, and the row with its email, name and roles stays.
	 *
	 * @return whether the user was there and not deleted yet
	 */
	boolean softDelete(Long id, Long deletedBy);

	/**
	 * Deactivates one user (KG-73), or reactivates them: {@code deactivated_at} and {@code deactivated_by} are set to now
	 * and {@code deactivatedBy}, or cleared. Only this changes them; saving a user leaves them as they are.
	 *
	 * @param deactivatedBy the user who deactivates them; {@code null} reactivates
	 * @return whether the user was there and changed
	 */
	boolean setDeactivated(Long id, Long deactivatedBy);

	/**
	 * Users of every tenant for the admin list (KG-76), without the system user and deleted users, filtered, sorted by
	 * {@link UserSearch#SORTABLE} properties and paged, with their roles. Tests and tokens count in [usageFrom,
	 * usageTo).
	 */
	Page<UserSummary> findUserSummaries(UserSearch search, Pageable pageable, Instant usageFrom, Instant usageTo);
}
