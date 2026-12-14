package com.corporate_cards.cards.card;

import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.corporate_cards.cards.company.Company;
import com.corporate_cards.cards.company.CompanyStatus;
import com.corporate_cards.cards.support.IntegrationTest;

class CardControllerIT extends IntegrationTest {

    private Map<String, Object> issueBody(UUID companyId) {
        Map<String, Object> body = new HashMap<>();
        body.put("companyId", companyId);
        body.put("holderName", "Maria Souza");
        body.put("monthlyLimit", 5000);
        body.put("perTransactionLimit", 1000.50);
        body.put("blockedMccs", List.of("7995", "5813"));
        return body;
    }

    // --- POST /cards -------------------------------------------------------------------------

    @Test
    void issue_withValidPayload_returns201ActiveMaskedCard() throws Exception {
        Company company = testData.company(CompanyStatus.ACTIVE);

        mockMvc.perform(post("/api/v1/cards").contentType(MediaType.APPLICATION_JSON)
                        .content(json(issueBody(company.getId()))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/cards/")))
                .andExpect(jsonPath("$.companyId").value(company.getId().toString()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.lastFourDigits").value(matchesPattern("\\d{4}")))
                .andExpect(jsonPath("$.maskedNumber").value(matchesPattern("\\*{4} \\d{4}")))
                .andExpect(jsonPath("$.monthlyLimit").value(5000.00))
                .andExpect(jsonPath("$.perTransactionLimit").value(1000.50))
                .andExpect(jsonPath("$.blockedMccs[0]").value("5813"))
                .andExpect(jsonPath("$.blockedMccs[1]").value("7995"));
    }

    @Test
    void issue_withoutBlockedMccs_returnsEmptyList() throws Exception {
        Map<String, Object> body = issueBody(testData.company(CompanyStatus.ACTIVE).getId());
        body.remove("blockedMccs");

        mockMvc.perform(post("/api/v1/cards").contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.blockedMccs").isEmpty());
    }

    @Test
    void issue_whenCompanyDoesNotExist_returns404() throws Exception {
        mockMvc.perform(post("/api/v1/cards").contentType(MediaType.APPLICATION_JSON)
                        .content(json(issueBody(UUID.randomUUID()))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void issue_withInvalidMccNegativeLimitAndThreeDecimals_returns400() throws Exception {
        Map<String, Object> body = issueBody(testData.company(CompanyStatus.ACTIVE).getId());
        body.put("blockedMccs", List.of("79"));
        body.put("monthlyLimit", -1);
        body.put("perTransactionLimit", 10.555);

        mockMvc.perform(post("/api/v1/cards").contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields.monthlyLimit").exists())
                .andExpect(jsonPath("$.fields.perTransactionLimit").exists())
                .andExpect(jsonPath("$.fields['blockedMccs[]']").exists());
    }

    // --- PATCH /cards/{id}/status ------------------------------------------------------------

    @Test
    void changeStatus_activeToFrozen_returns200() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000", "500");

        mockMvc.perform(patch("/api/v1/cards/{id}/status", card.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "FROZEN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"));
    }

    @Test
    void changeStatus_canceledToActive_returns422() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), CardStatus.CANCELED, "1000", "500");

        mockMvc.perform(patch("/api/v1/cards/{id}/status", card.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "ACTIVE"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(header().string("Content-Type", "application/problem+json"))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.error").value("INVALID_STATE_TRANSITION"))
                .andExpect(jsonPath("$.detail").value("Card cannot change from CANCELED to ACTIVE"));
    }

    @Test
    void changeStatus_withUnknownStatus_returns400() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000", "500");

        mockMvc.perform(patch("/api/v1/cards/{id}/status", card.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "STOLEN"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"));
    }

    @Test
    void changeStatus_whenCardDoesNotExist_returns404() throws Exception {
        mockMvc.perform(patch("/api/v1/cards/{id}/status", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "FROZEN"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void changeStatus_withInvalidUuid_returns400() throws Exception {
        mockMvc.perform(patch("/api/v1/cards/not-a-uuid/status").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "FROZEN"))))
                .andExpect(status().isBadRequest());
    }

    // --- PUT /cards/{id}/policies ------------------------------------------------------------

    @Test
    void updatePolicies_replacesLimitsAndMccs() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000", "500", "7995");

        mockMvc.perform(put("/api/v1/cards/{id}/policies", card.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("monthlyLimit", 8000, "perTransactionLimit", 1500,
                                "blockedMccs", List.of("5813")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyLimit").value(8000.00))
                .andExpect(jsonPath("$.perTransactionLimit").value(1500.00))
                .andExpect(jsonPath("$.blockedMccs.length()").value(1))
                .andExpect(jsonPath("$.blockedMccs[0]").value("5813"));
    }

    @Test
    void updatePolicies_whenCardCanceled_returns422() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), CardStatus.CANCELED, "1000", "500");

        mockMvc.perform(put("/api/v1/cards/{id}/policies", card.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("monthlyLimit", 8000, "perTransactionLimit", 1500))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("CARD_CANCELED"));
    }

    @Test
    void updatePolicies_withMissingLimits_returns400() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000", "500");

        mockMvc.perform(put("/api/v1/cards/{id}/policies", card.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.monthlyLimit").exists())
                .andExpect(jsonPath("$.fields.perTransactionLimit").exists());
    }

    // --- GET /cards/{id}/summary -------------------------------------------------------------

    @Test
    void summary_countsOnlyApprovedOfCurrentMonth() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000", "1000");
        Instant startOfMonth = YearMonth.now(ZoneOffset.UTC).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        testData.approvedTransaction(card, "300.00", startOfMonth);
        testData.approvedTransaction(card, "999.00", startOfMonth.minusSeconds(1)); // previous month

        mockMvc.perform(get("/api/v1/cards/{id}/summary", card.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.card.id").value(card.getId().toString()))
                .andExpect(jsonPath("$.monthlyLimit").value(1000.00))
                .andExpect(jsonPath("$.spentThisMonth").value(300.00))
                .andExpect(jsonPath("$.availableLimit").value(700.00));
    }

    @Test
    void summary_whenCardDoesNotExist_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/cards/{id}/summary", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    // --- GET /cards and /cards/{id}/transactions ---------------------------------------------

    @Test
    void list_filtersByStatusAndPaginates() throws Exception {
        Company company = testData.company(CompanyStatus.ACTIVE);
        testData.card(company, "1000", "500");
        testData.card(company, "1000", "500");
        testData.card(company, CardStatus.FROZEN, "1000", "500");

        mockMvc.perform(get("/api/v1/cards").param("status", "ACTIVE").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void list_withUnknownSortProperty_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/cards").param("sort", "nope"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_SORT"));
    }

    @Test
    void transactions_returnsCardTransactionsNewestFirst() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000", "1000");
        testData.approvedTransaction(card, "10.00", Instant.parse("2026-01-01T10:00:00Z"));
        testData.approvedTransaction(card, "20.00", Instant.parse("2026-01-02T10:00:00Z"));

        mockMvc.perform(get("/api/v1/cards/{id}/transactions", card.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].amount").value(20.00))
                .andExpect(jsonPath("$.content[0].cardId").value(card.getId().toString()));
    }

    @Test
    void transactions_whenCardDoesNotExist_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/cards/{id}/transactions", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }
}
