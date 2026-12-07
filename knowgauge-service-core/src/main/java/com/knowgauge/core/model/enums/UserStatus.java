package com.knowgauge.core.model.enums;

/**
 * Whether a user may use KnowGauge (KG-73). A deactivated user keeps their account, roles and content, but their
 * requests are refused and their sign-in is disabled until an admin reactivates them.
 */
public enum UserStatus {
	ACTIVE, DEACTIVATED
}
