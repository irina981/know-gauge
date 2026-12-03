package com.knowgauge.core.service.signup;

import java.time.Clock;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.knowgauge.core.exception.IdentityProviderException;
import com.knowgauge.core.exception.SignUpLimitReachedException;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.repository.TenantInvitationRepository;
import com.knowgauge.core.service.invitation.InvitationProperties;
import com.knowgauge.core.util.Emails;

import lombok.extern.slf4j.Slf4j;

/** Non-transactional: the identity provider is called outside any DB transaction. */
@Slf4j
@Service
public class SignUpServiceImpl implements SignUpService {

	private static final int MAX_NAME_LENGTH = 100;

	/** Letters of any script, marks, spaces, apostrophes, dots and hyphens: no markup, no links. */
	private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{M}][\\p{L}\\p{M} .'’-]*");

	private final IdentityProvider identityProvider;
	private final TenantInvitationRepository invitationRepository;
	private final SignUpProperties properties;
	private final InvitationProperties links;
	private final Executor executor;
	private final HourlyLimit perAddress;
	private final HourlyLimit perRecipient;

	@Autowired
	public SignUpServiceImpl(IdentityProvider identityProvider, TenantInvitationRepository invitationRepository,
			SignUpProperties properties, InvitationProperties links) {
		this(identityProvider, invitationRepository, properties, links, backgroundExecutor(), Clock.systemUTC());
	}

	SignUpServiceImpl(IdentityProvider identityProvider, TenantInvitationRepository invitationRepository,
			SignUpProperties properties, InvitationProperties links, Executor executor, Clock clock) {
		this.identityProvider = identityProvider;
		this.invitationRepository = invitationRepository;
		this.properties = properties;
		this.links = links;
		this.executor = executor;
		this.perAddress = new HourlyLimit(properties.getMaxPerAddressPerHour(), clock);
		this.perRecipient = new HourlyLimit(properties.getMaxEmailsPerRecipientPerHour(), clock);
	}

	@Override
	public void signUp(String email, String firstName, String lastName, String clientAddress) {
		if (!identityProvider.isEnabled()) {
			throw new IdentityProviderException("Creating an account is not possible here at the moment.");
		}
		if (!perAddress.tryUse(String.valueOf(clientAddress))) {
			throw new SignUpLimitReachedException("Too many requests. Please try again in an hour.");
		}
		String address = Emails.normalize(email);
		String first = name(firstName, "first name");
		String last = name(lastName, "last name");
		try {
			executor.execute(() -> createAccount(address, first, last));
		} catch (RejectedExecutionException e) {
			log.warn("Sign-up refused: too many are waiting");
			throw new SignUpLimitReachedException("Too many requests at the moment. Please try again later.");
		}
	}

	private void createAccount(String email, String firstName, String lastName) {
		try {
			if (properties.isInvitedOnly() && invitationRepository.findOldestPendingByEmail(email).isEmpty()) {
				log.info("Sign-up ignored: the email has no open workspace invitation");
				return;
			}
			if (!perRecipient.tryUse(email)) {
				log.info("Sign-up ignored: the email got enough messages this hour");
				return;
			}
			IdentityProvider.Outcome outcome = identityProvider.createAndInvite(email, firstName, lastName,
					links.signUpCompleteLink());
			log.info("Sign-up: {}", outcome);
		} catch (RuntimeException e) {
			log.error("Sign-up failed: {}", e.getMessage(), e);
		}
	}

	private static String name(String value, String label) {
		String name = value == null ? "" : value.trim().replaceAll("\\s+", " ");
		if (name.length() > MAX_NAME_LENGTH || !NAME.matcher(name).matches()) {
			throw new IllegalArgumentException("Please enter a valid " + label + ".");
		}
		return name;
	}

	private static Executor backgroundExecutor() {
		ThreadPoolExecutor executor = new ThreadPoolExecutor(2, 2, 60, TimeUnit.SECONDS, new LinkedBlockingQueue<>(100),
				task -> {
					Thread thread = new Thread(task, "sign-up");
					thread.setDaemon(true);
					return thread;
				});
		executor.allowCoreThreadTimeOut(true);
		return executor;
	}
}
