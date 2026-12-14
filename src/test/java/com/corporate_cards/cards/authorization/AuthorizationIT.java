package com.corporate_cards.cards.authorization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.ResultActions;

import com.corporate_cards.cards.card.Card;
import com.corporate_cards.cards.card.CardStatus;
import com.corporate_cards.cards.company.CompanyStatus;
import com.corporate_cards.cards.support.IntegrationTest;
import com.corporate_cards.cards.transaction.DeclineReason;
import com.corporate_cards.cards.transaction.MonthlySpending;
import com.corporate_cards.cards.transaction.TransactionRepository;
import com.corporate_cards.cards.transaction.TransactionStatus;
import com.corporate_cards.cards.transaction.dto.TransactionResponse;

class AuthorizationIT extends IntegrationTest {

    private static final String URL = "/api/v1/authorizations";

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private MonthlySpending monthlySpending;

    private Map<String, Object> purchase(Card card, String amount, String mcc) {
        return Map.of("cardId", card.getId(), "amount", new BigDecimal(amount), "merchantName", "Loja Teste",
                "mcc", mcc);
    }

    private ResultActions authorize(String key, Map<String, Object> body) throws Exception {
        return mockMvc.perform(post(URL).header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    // --- Results -----------------------------------------------------------------------------

    @Test
    void authorize_whenAllRulesPass_returns200Approved() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000", "500");

        authorize("k-1", purchase(card, "149.90", "4121"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").isNotEmpty())
                .andExpect(jsonPath("$.cardId").value(card.getId().toString()))
                .andExpect(jsonPath("$.amount").value(149.90))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.declineReason").doesNotExist());
    }

    @Test
    void authorize_whenDeclined_returns200AndPersistsTheDecline() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000", "500", "7995");

        authorize("k-1", purchase(card, "50", "7995"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.declineReason").value("BLOCKED_MCC"));

        assertThat(transactionRepository.countByCardId(card.getId())).isEqualTo(1);
        assertThat(monthlySpending.approvedInCurrentMonth(card.getId())).isEqualByComparingTo("0");
    }

    @Test
    void authorize_whenCompanyBlockedAndCardFrozen_declinesWithCompanyInactive() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.BLOCKED), CardStatus.FROZEN, "1000", "500");

        authorize("k-1", purchase(card, "50", "5411"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.declineReason").value("COMPANY_INACTIVE"));
    }

    // --- Idempotency -------------------------------------------------------------------------

    @Test
    void authorize_withSameIdempotencyKeyTwice_persistsOnceAndConsumesLimitOnce() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000", "500");
        Map<String, Object> body = purchase(card, "300", "5411");

        String first = authorize("same-key", body).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String second = authorize("same-key", body).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(second).isEqualTo(first);
        assertThat(transactionRepository.countByCardId(card.getId())).isEqualTo(1);
        mockMvc.perform(get("/api/v1/cards/{id}/summary", card.getId()))
                .andExpect(jsonPath("$.spentThisMonth").value(300.00))
                .andExpect(jsonPath("$.availableLimit").value(700.00));
    }

    @Test
    void authorize_replayOfDecline_staysDeclinedEvenAfterCardIsUnfrozen() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), CardStatus.FROZEN, "1000", "500");
        Map<String, Object> body = purchase(card, "100", "5411");
        authorize("k-frozen", body).andExpect(jsonPath("$.declineReason").value("CARD_NOT_ACTIVE"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/cards/{id}/status", card.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", "ACTIVE"))))
                .andExpect(status().isOk());

        authorize("k-frozen", body)
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.declineReason").value("CARD_NOT_ACTIVE"));
        assertThat(transactionRepository.countByCardId(card.getId())).isEqualTo(1);
    }

    // --- Concurrency (real threads, real HTTP, real PostgreSQL row locks) ---------------------

    @Test
    void authorize_twoSimultaneous700PurchasesOn1000Limit_approvesExactlyOne() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000.00", "1000.00");

        List<TransactionResponse> results = runConcurrently(2, i -> "concurrent-" + i, card, "700.00");

        assertThat(results).extracting(TransactionResponse::status)
                .containsExactlyInAnyOrder(TransactionStatus.APPROVED, TransactionStatus.DECLINED);
        assertThat(results).filteredOn(r -> r.status() == TransactionStatus.DECLINED)
                .extracting(TransactionResponse::declineReason)
                .containsExactly(DeclineReason.INSUFFICIENT_MONTHLY_LIMIT);
        assertThat(monthlySpending.approvedInCurrentMonth(card.getId())).isEqualByComparingTo("700.00");
    }

    @Test
    void authorize_manyParallelPurchases_neverExceedTheMonthlyLimit() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000.00", "1000.00");

        List<TransactionResponse> results = runConcurrently(25, i -> "parallel-" + i, card, "100.00");

        assertThat(results).filteredOn(r -> r.status() == TransactionStatus.APPROVED).hasSize(10);
        assertThat(results).filteredOn(r -> r.status() == TransactionStatus.DECLINED).hasSize(15);
        assertThat(monthlySpending.approvedInCurrentMonth(card.getId())).isEqualByComparingTo("1000.00");
    }

    @Test
    void authorize_sameKeyInParallel_persistsOneTransactionAndReturnsItToEveryone() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000.00", "1000.00");

        List<TransactionResponse> results = runConcurrently(10, i -> "one-key", card, "100.00");

        assertThat(results).extracting(TransactionResponse::transactionId).containsOnly(results.get(0).transactionId());
        assertThat(transactionRepository.countByCardId(card.getId())).isEqualTo(1);
        assertThat(monthlySpending.approvedInCurrentMonth(card.getId())).isEqualByComparingTo("100.00");
    }

    /** Fires {@code threads} HTTP requests released at the same instant by a latch; all must return 200. */
    private List<TransactionResponse> runConcurrently(int threads, java.util.function.IntFunction<String> keyFor,
                                                      Card card, String amount) throws Exception {
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            List<Future<ResponseEntity<TransactionResponse>>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.set("Idempotency-Key", keyFor.apply(i));
                HttpEntity<Map<String, Object>> request = new HttpEntity<>(purchase(card, amount, "5411"), headers);
                Callable<ResponseEntity<TransactionResponse>> call = () -> {
                    ready.countDown();
                    start.await();
                    return restTemplate.postForEntity(URL, request, TransactionResponse.class);
                };
                futures.add(executor.submit(call));
            }
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<TransactionResponse> results = new ArrayList<>();
            for (Future<ResponseEntity<TransactionResponse>> future : futures) {
                ResponseEntity<TransactionResponse> response = future.get(30, TimeUnit.SECONDS);
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                results.add(response.getBody());
            }
            return results;
        } finally {
            executor.shutdownNow();
        }
    }

    // --- Contract errors (4xx) ---------------------------------------------------------------

    @Test
    void authorize_withoutIdempotencyKey_returns400() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000", "500");

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json(purchase(card, "10", "5411"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MISSING_IDEMPOTENCY_KEY"));
        assertThat(transactionRepository.count()).isZero();
    }

    @Test
    void authorize_withBlankIdempotencyKey_returns400() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000", "500");

        authorize("   ", purchase(card, "10", "5411"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields['Idempotency-Key']").exists());
    }

    @Test
    void authorize_withInvalidPayload_returns400WithFieldErrors() throws Exception {
        Map<String, Object> body = Map.of("cardId", UUID.randomUUID(), "amount", new BigDecimal("0"),
                "merchantName", "", "mcc", "12a4");

        authorize("k-1", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields.amount").exists())
                .andExpect(jsonPath("$.fields.merchantName").exists())
                .andExpect(jsonPath("$.fields.mcc").exists());
    }

    @Test
    void authorize_withAmountWithThreeDecimals_returns400() throws Exception {
        Card card = testData.card(testData.company(CompanyStatus.ACTIVE), "1000", "500");

        authorize("k-1", purchase(card, "10.555", "5411"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.amount").exists());
    }

    @Test
    void authorize_whenCardDoesNotExist_returns404AndPersistsNothing() throws Exception {
        Map<String, Object> body = Map.of("cardId", UUID.randomUUID(), "amount", new BigDecimal("10"),
                "merchantName", "Shop", "mcc", "5411");

        authorize("k-1", body)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"));
        assertThat(transactionRepository.count()).isZero();
    }
}
