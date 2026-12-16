package com.knowgauge.core.port.notification;

/**
 * One notification to one person.
 *
 * @param recipient the person's email address, which is all KnowGauge knows of participants and invitees
 * @param content   what they are told
 */
public record Notification(String recipient, NotificationContent content) {
}
