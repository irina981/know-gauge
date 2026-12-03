package com.knowgauge.core.service.signup;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** Counts uses of a key in one-hour windows, in memory (one app instance). */
class HourlyLimit {

	/** Past this many keys, new keys are refused until windows end, so memory stays bounded. */
	private static final int MAX_KEYS = 10_000;

	private static final Duration WINDOW = Duration.ofHours(1);

	private record Window(Instant start, int uses) {
	}

	private final int max;
	private final Clock clock;
	private final Map<String, Window> windows = new HashMap<>();

	HourlyLimit(int max, Clock clock) {
		this.max = max;
		this.clock = clock;
	}

	/** @return whether the key may be used once more; counts the use if so */
	synchronized boolean tryUse(String key) {
		Instant now = clock.instant();
		Window window = windows.get(key);
		if (window == null && windows.size() >= MAX_KEYS) {
			windows.values().removeIf(w -> ended(w, now));
			if (windows.size() >= MAX_KEYS) {
				return false;
			}
		}
		if (window == null || ended(window, now)) {
			window = new Window(now, 0);
		}
		if (window.uses() >= max) {
			return false;
		}
		windows.put(key, new Window(window.start(), window.uses() + 1));
		return true;
	}

	private static boolean ended(Window window, Instant now) {
		return !window.start().plus(WINDOW).isAfter(now);
	}
}
