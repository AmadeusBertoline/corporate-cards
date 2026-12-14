package com.corporate_cards.cards.company.dto;

import java.time.Instant;
import java.util.UUID;

import com.corporate_cards.cards.company.Company;
import com.corporate_cards.cards.company.CompanyStatus;

public record CompanyResponse(
        UUID id,
        String name,
        String cnpj,
        CompanyStatus status,
        Instant createdAt) {

    public static CompanyResponse from(Company company) {
        return new CompanyResponse(company.getId(), company.getName(), company.getCnpj(),
                company.getStatus(), company.getCreatedAt());
    }
}
