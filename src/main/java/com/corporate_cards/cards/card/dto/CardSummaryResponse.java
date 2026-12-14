package com.corporate_cards.cards.card.dto;

import java.math.BigDecimal;

public record CardSummaryResponse(
        CardResponse card,
        BigDecimal monthlyLimit,
        BigDecimal spentThisMonth,
        BigDecimal availableLimit) {
}
