package com.knowgauge.core.service.signup;

/** Creating an account from KnowGauge's own form (ADR018). */
public interface SignUpService {

	/**
	 * Starts creating an account: if the email may sign up and has no complete account yet, the identity provider emails
	 * it a link to choose a password. The work runs in the background and the caller learns nothing about the email, so
	 * nobody can find out who is invited or has an account.
	 *
	 * @param clientAddress where the request came from, for the request limit
	 * @throws IllegalArgumentException for an invalid name or email
	 * @throws com.knowgauge.core.exception.SignUpLimitReachedException after too many requests
	 * @throws com.knowgauge.core.exception.IdentityProviderException when sign-up is not configured
	 */
	void signUp(String email, String firstName, String lastName, String clientAddress);
}
