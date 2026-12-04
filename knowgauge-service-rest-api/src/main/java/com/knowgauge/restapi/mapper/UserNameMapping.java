package com.knowgauge.restapi.mapper;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.mapstruct.Named;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.User;
import com.knowgauge.core.port.repository.UserRepository;

/**
 * MapStruct helper: a user's name for a user id, also for a user who left their organization (KG-77), whose row is
 * soft deleted. One query per user and request: the persistence context caches users, and the request caches deleted
 * users' names.
 */
@Component
public class UserNameMapping {

	private static final String DELETED_NAMES = UserNameMapping.class.getName() + ".deletedNames";

	private final UserRepository userRepository;

	public UserNameMapping(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Named("userName")
	public String userName(Long userId) {
		if (isNobody(userId)) {
			return null;
		}
		return userRepository.findById(userId).map(UserNameMapping::nameOf)
				.or(() -> deletedUserName(userId)).orElse(null);
	}

	/** Whether the user's account was deleted: they left the organization (KG-77). */
	@Named("userLeft")
	public boolean userLeft(Long userId) {
		return !isNobody(userId) && userRepository.findById(userId).isEmpty() && deletedUserName(userId).isPresent();
	}

	private static boolean isNobody(Long userId) {
		return userId == null || userId == ExecutionContext.SYSTEM_USER_ID;
	}

	private Optional<String> deletedUserName(Long userId) {
		Map<Long, Optional<String>> cache = requestCache();
		return cache == null ? userRepository.findDeletedUserName(userId)
				: cache.computeIfAbsent(userId, userRepository::findDeletedUserName);
	}

	@SuppressWarnings("unchecked")
	private static Map<Long, Optional<String>> requestCache() {
		RequestAttributes request = RequestContextHolder.getRequestAttributes();
		if (request == null) {
			return null;
		}
		Object cache = request.getAttribute(DELETED_NAMES, RequestAttributes.SCOPE_REQUEST);
		if (cache == null) {
			cache = new HashMap<Long, Optional<String>>();
			request.setAttribute(DELETED_NAMES, cache, RequestAttributes.SCOPE_REQUEST);
		}
		return (Map<Long, Optional<String>>) cache;
	}

	private static String nameOf(User user) {
		return user.getDisplayName() != null ? user.getDisplayName() : user.getEmail();
	}
}
