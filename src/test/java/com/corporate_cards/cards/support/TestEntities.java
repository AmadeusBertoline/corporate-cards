package com.corporate_cards.cards.support;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.corporate_cards.cards.card.Card;
import com.corporate_cards.cards.card.CardStatus;
import com.corporate_cards.cards.company.Company;
import com.corporate_cards.cards.company.CompanyStatus;

/** In-memory entity builders for unit tests (no database). */
public final class TestEntities {

    private TestEntities() {
    }

    public static Company company(CompanyStatus status, String cnpj) {
        Company company = new Company();
        company.setName("Acme Ltda");
        company.setCnpj(cnpj);
        company.setStatus(status);
        company.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));
        return company;
    }

    public static Company company(CompanyStatus status) {
        Company company = company(status, "12345678000195");
        company.setId(UUID.randomUUID());
        return company;
    }

    public static Card card(Company company, CardStatus status, String monthlyLimit, String perTransactionLimit) {
        Card card = new Card();
        card.setCompany(company);
        card.setHolderName("Maria Souza");
        card.setLastFourDigits("4242");
        card.setStatus(status);
        card.setMonthlyLimit(new BigDecimal(monthlyLimit));
        card.setPerTransactionLimit(new BigDecimal(perTransactionLimit));
        card.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));
        return card;
    }
}
