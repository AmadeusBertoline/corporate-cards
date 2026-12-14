package com.corporate_cards.cards.shared.time;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * PostgreSQL stores {@code timestamptz} with microsecond precision. Truncating "now" to micros keeps the
 * value returned on the first response identical to the one read back later (e.g. an idempotent replay).
 */
public final class Timestamps {

    private Timestamps() {
    }

    public static Instant now(Clock clock) {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }
}
