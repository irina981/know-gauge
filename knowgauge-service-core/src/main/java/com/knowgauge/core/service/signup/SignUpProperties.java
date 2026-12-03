package com.knowgauge.core.service.signup;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

/** Creating an account (ADR018). */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "kg.sign-up")
public class SignUpProperties {

	/** Only emails with an open workspace invitation may sign up; else anyone (an invitation then only decides the workspace). */
	private boolean invitedOnly = false;

	/** Sign-up requests from one client address per hour. */
	private int maxPerAddressPerHour = 20;

	/** Sign-up emails to one recipient per hour. */
	private int maxEmailsPerRecipientPerHour = 3;
}
