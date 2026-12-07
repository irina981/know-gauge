package com.knowgauge.core.port.identity;

/** Where users' sign-ins are kept (ADR018). KnowGauge never sees a password: the provider's emailed link sets it. */
public interface IdentityProvider {

	enum Outcome {
		/** The user was created and got the email. */
		CREATED,
		/** The user existed but had not confirmed the email yet; it was sent again. */
		SENT_AGAIN,
		/** The user's account is complete (or disabled); nothing was done. */
		UNCHANGED
	}

	/** @return whether the provider is configured, so users can be created */
	boolean isEnabled();

	/**
	 * Creates a user without a password and emails them a link to confirm the address and choose one.
	 *
	 * @param returnUrl where the link leads to afterwards
	 * @throws com.knowgauge.core.exception.IdentityProviderException when the provider fails
	 */
	Outcome createAndInvite(String email, String firstName, String lastName, String returnUrl);

	/**
	 * Deletes a user with their sessions, so they can no longer sign in (ADR021). A user the provider does not know
	 * (already deleted) is fine.
	 *
	 * @param externalId the provider's id of the user: the token's subject ({@code users.external_id})
	 * @throws com.knowgauge.core.exception.IdentityProviderException when the provider fails
	 */
	void deleteUser(String externalId);

	/**
	 * Disables a user and ends their sessions, so they can neither sign in nor refresh a token, or enables them again
	 * (KG-73). Their password, email and subject stay. A user the provider does not know is fine.
	 *
	 * @param externalId the provider's id of the user ({@code users.external_id})
	 * @throws com.knowgauge.core.exception.IdentityProviderException when the provider fails
	 */
	void setEnabled(String externalId, boolean enabled);
}
