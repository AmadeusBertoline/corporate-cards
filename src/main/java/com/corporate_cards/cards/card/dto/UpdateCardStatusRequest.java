package com.corporate_cards.cards.card.dto;

import com.corporate_cards.cards.card.CardStatus;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateCardStatusRequest(
        @Schema(example = "FROZEN")
        @NotNull
        CardStatus status) {
}
