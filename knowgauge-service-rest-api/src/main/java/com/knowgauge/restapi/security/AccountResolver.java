package com.knowgauge.restapi.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.security.oauth2.jwt.Jwt;

import com.knowgauge.core.model.User;
import com.knowgauge.core.service.account.AccountService;

/**
 * Maps a token to the local user (and so the tenant), creating both on the first sign-in. Results are cached per
 * subject for {@code kg.security.oidc.account-cache-minutes}, so most requests don't touch the database.
 */
public class AccountResolver {

	/** Bounds memory; the cache is simply emptied when it gets this big. */
	private static final int MAX_CACHED = 10_000;
	/** Longer than any access token of the realm lives. */
	private static final Duration DELETED_FOR = Duration.ofHours(1);

	private record Cached(User user, Instant loadedAt) {
	}

	private final AccountService accountService;
	private final Duration refreshAfter;
	private final Map<String, Cached> cache = new ConcurrentHashMap<>();
	/** Subjects of deleted users, until when their tokens are refused. */
	private final Map<String, Instant> deleted = new ConcurrentHashMap<>();

	public AccountResolver(AccountService accountService, Duration refreshAfter) {
		this.accountService = accountService;
		this.refreshAfter = refreshAfter;
	}

	public User resolve(Jwt jwt) {
		String subject = jwt.getSubject();
		Instant now = Instant.now();
		refuseDeleted(subject, now);
		Cached cached = subject == null ? null : cache.get(subject);
		if (cached != null && cached.loadedAt().plus(refreshAfter).isAfter(now)) {
			return cached.user();
		}
		User user = accountService.signIn(subject, jwt.getClaimAsString("email"),
				Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified")), displayName(jwt));
		if (cache.size() >= MAX_CACHED) {
			cache.clear();
		}
		cache.put(subject, new Cached(user, now));
		return user;
	}

	/** Forgets the cached user of {@code subject}, e.g. after they moved to another workspace (ADR015). */
	public void evict(String subject) {
		if (subject != null) {
			cache.remove(subject);
		}
	}

	/**
	 * Forgets a deleted user and refuses their tokens from now on (ADR021). A token stays valid until it expires (5
	 * minutes in the realm), and without this its next request would sign in a new user with a new workspace. A new
	 * sign-up with the same email gets a new subject, so it is not refused. Kept in memory for {@link #DELETED_FOR}:
	 * one app instance (deploy/).
	 */
	public void forgetDeleted(String subject) {
		if (subject == null) {
			return;
		}
		Instant now = Instant.now();
		deleted.values().removeIf(until -> until.isBefore(now));
		deleted.put(subject, now.plus(DELETED_FOR));
		cache.remove(subject);
	}

	private void refuseDeleted(String subject, Instant now) {
		Instant until = subject == null ? null : deleted.get(subject);
		if (until != null && until.isAfter(now)) {
			throw new IllegalArgumentException("This account was deleted.");
		}
	}

	private static String displayName(Jwt jwt) {
		String name = jwt.getClaimAsString("name");
		return name != null && !name.isBlank() ? name : jwt.getClaimAsString("preferred_username");
	}
}
