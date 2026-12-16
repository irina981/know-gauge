package com.knowgauge.core.model.enums;

/** A change to a user's access that they are told about by email (KG-79). */
public enum AccessChange {
	/** Another role in their organization (KG-75). */
	ROLE_CHANGED,
	DEACTIVATED,
	REACTIVATED,
	/** Removed from their organization, which deletes their account (KG-65). */
	REMOVED,
	/** Made an application admin (KG-72). */
	ADMIN_GRANTED,
	ADMIN_REVOKED,
	/** Their workspace or organization was deleted, and their account with it (ADR021). */
	TENANT_DELETED
}
