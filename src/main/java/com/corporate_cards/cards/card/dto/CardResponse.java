package com.corporate_cards.cards.card.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.corporate_cards.cards.card.Card;
import com.corporate_cards.cards.card.CardStatus;

import io.swagger.v3.oas.annotations.media.Schema;

public record CardResponse(
        UUID id,
        UUID companyId,
        String holderName,
        String lastFourDigits,
        @Schema(example = "**** 4242")
        String maskedNumber,
        CardStatus status,
        BigDecimal monthlyLimit,
        BigDecimal perTransactionLimit,
        List<String> blockedMccs,
        Instant createdAt) {

    public static CardResponse from(Card card) {
        return new CardResponse(card.getId(), card.getCompany().getId(), card.getHolderName(),
                card.getLastFourDigits(), "**** " + card.getLastFourDigits(), card.getStatus(),
                card.getMonthlyLimit(), card.getPerTransactionLimit(),
                card.getBlockedMccs().stream().sorted().toList(), card.getCreatedAt());
    }
}
