package com.corporate_cards.cards.shared.money;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Monetary helpers. All amounts are BRL with 2 decimal places. */
public final class Money {

    public static final int SCALE = 2;

    private Money() {
    }

    /** Normalizes an amount to the monetary scale (inputs are already validated to 2 decimals). */
    public static BigDecimal of(BigDecimal amount) {
        return amount.setScale(SCALE, RoundingMode.HALF_EVEN);
    }

    public static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(SCALE);
    }
}
