package com.corporate_cards.cards.card.dto;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateCardRequest(
        @NotNull
        UUID companyId,

        @Schema(example = "Maria Souza")
        @NotBlank @Size(max = 150)
        String holderName,

        @Schema(example = "5000.00")
        @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2)
        BigDecimal monthlyLimit,

        @Schema(example = "1000.00")
        @NotNull @PositiveOrZero @Digits(integer = 17, fraction = 2)
        BigDecimal perTransactionLimit,

        @Schema(example = "[\"7995\", \"5813\"]", description = "Optional. 4-digit MCCs this card cannot be used for")
        Set<@NotNull @Pattern(regexp = "\\d{4}", message = "must have exactly 4 numeric digits") String> blockedMccs) {
}
