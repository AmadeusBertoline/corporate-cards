package com.corporate_cards.cards.authorization.dto;

import java.math.BigDecimal;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AuthorizationRequest(
        @NotNull
        UUID cardId,

        @Schema(example = "149.90")
        @NotNull @Positive @Digits(integer = 17, fraction = 2)
        BigDecimal amount,

        @Schema(example = "Uber Trip")
        @NotBlank @Size(max = 150)
        String merchantName,

        @Schema(example = "4121", description = "Merchant category code, 4 numeric digits")
        @NotNull @Pattern(regexp = "\\d{4}", message = "must have exactly 4 numeric digits")
        String mcc) {
}
