package com.corporate_cards.cards.company.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCompanyRequest(
        @Schema(example = "Acme Tecnologia Ltda")
        @NotBlank @Size(max = 150)
        String name,

        @Schema(example = "12345678000195", description = "14 numeric digits, no punctuation")
        @NotNull @Pattern(regexp = "\\d{14}", message = "must have exactly 14 numeric digits")
        String cnpj) {
}
