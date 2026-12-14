package com.corporate_cards.cards.card.dto;

import java.math.BigDecimal;
import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

/** Full replacement of the card's spending policies (PUT semantics). */
public record UpdateCardPoliciesRequest(
        @Schema(example = "8000.00")
        @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2)
        BigDecimal monthlyLimit,

        @Schema(example = "1500.00")
        @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2)
        BigDecimal perTransactionLimit,

        @Schema(example = "[\"7995\"]", description = "Replaces the current list. Omit or send [] to unblock all")
        Set<@NotNull @Pattern(regexp = "\\d{4}", message = "must have exactly 4 numeric digits") String> blockedMccs) {
}
