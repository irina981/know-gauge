package com.knowgauge.restapi.mapper;

import org.mapstruct.Named;
import org.springframework.stereotype.Component;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.User;
import com.knowgauge.core.port.repository.UserRepository;

/** MapStruct helper: a user's name for a user id. One query per user and request (the persistence context caches it). */
@Component
public class UserNameMapping {

	private final UserRepository userRepository;

	public UserNameMapping(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Named("userName")
	public String userName(Long userId) {
		if (userId == null || userId == ExecutionContext.SYSTEM_USER_ID) {
			return null;
		}
		return userRepository.findById(userId).map(UserNameMapping::nameOf).orElse(null);
	}

	private static String nameOf(User user) {
		return user.getDisplayName() != null ? user.getDisplayName() : user.getEmail();
	}
}
