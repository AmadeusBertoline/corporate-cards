package com.corporate_cards.cards.authorization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.corporate_cards.cards.authorization.dto.AuthorizationRequest;
import com.corporate_cards.cards.authorization.rule.CardActiveRule;
import com.corporate_cards.cards.authorization.rule.CompanyActiveRule;
import com.corporate_cards.cards.authorization.rule.MccAllowedRule;
import com.corporate_cards.cards.authorization.rule.MonthlyLimitRule;
import com.corporate_cards.cards.authorization.rule.PerTransactionLimitRule;
import com.corporate_cards.cards.card.Card;
import com.corporate_cards.cards.card.CardRepository;
import com.corporate_cards.cards.card.CardStatus;
import com.corporate_cards.cards.company.CompanyStatus;
import com.corporate_cards.cards.shared.exception.ResourceNotFoundException;
import com.corporate_cards.cards.support.TestEntities;
import com.corporate_cards.cards.transaction.DeclineReason;
import com.corporate_cards.cards.transaction.MonthlySpending;
import com.corporate_cards.cards.transaction.Transaction;
import com.corporate_cards.cards.transaction.TransactionRepository;
import com.corporate_cards.cards.transaction.TransactionStatus;
import com.corporate_cards.cards.transaction.dto.TransactionResponse;

/** Full authorization flow with the real rules in production order; only persistence is mocked. */
@ExtendWith(MockitoExtension.class)
class AuthorizationProcessorTest {

    private static final String KEY = "key-123";
    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private CardRepository cardRepository;
    @Mock
    private MonthlySpending monthlySpending;

    private AuthorizationProcessor processor;
    private Card card;

    @BeforeEach
    void setUp() {
        AuthorizationEngine engine = new AuthorizationEngine(List.of(
                new CompanyActiveRule(), new CardActiveRule(), new MccAllowedRule(),
                new PerTransactionLimitRule(), new MonthlyLimitRule(monthlySpending)));
        processor = new AuthorizationProcessor(transactionRepository, cardRepository, engine,
                Clock.fixed(NOW, ZoneOffset.UTC));

        card = TestEntities.card(TestEntities.company(CompanyStatus.ACTIVE), CardStatus.ACTIVE, "1000.00", "500.00");
        card.setId(UUID.randomUUID());
        card.getBlockedMccs().add("7995");

        lenient().when(transactionRepository.findByIdempotencyKey(KEY)).thenReturn(Optional.empty());
        lenient().when(cardRepository.findByIdForUpdate(card.getId())).thenReturn(Optional.of(card));
        lenient().when(monthlySpending.approvedInCurrentMonth(card.getId())).thenReturn(new BigDecimal("0.00"));
        lenient().when(transactionRepository.saveAndFlush(any())).thenAnswer(inv -> {
            Transaction tx = inv.getArgument(0);
            tx.setId(UUID.randomUUID());
            return tx;
        });
    }

    private AuthorizationRequest purchase(String amount, String mcc) {
        return new AuthorizationRequest(card.getId(), new BigDecimal(amount), " Padaria Central ", mcc);
    }

    @Test
    void authorize_whenEveryRulePasses_approvesAndPersists() {
        TransactionResponse response = processor.process(KEY, purchase("150", "5411"));

        assertThat(response.status()).isEqualTo(TransactionStatus.APPROVED);
        assertThat(response.declineReason()).isNull();
        assertThat(response.amount()).isEqualTo(new BigDecimal("150.00"));

        ArgumentCaptor<Transaction> saved = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getIdempotencyKey()).isEqualTo(KEY);
        assertThat(saved.getValue().getMerchantName()).isEqualTo("Padaria Central");
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void authorize_whenCompanyBlocked_declinesWithCompanyInactive() {
        card.getCompany().setStatus(CompanyStatus.BLOCKED);

        assertDeclined(processor.process(KEY, purchase("10", "5411")), DeclineReason.COMPANY_INACTIVE);
    }

    @Test
    void authorize_whenCardFrozen_declinesWithCardNotActive() {
        card.setStatus(CardStatus.FROZEN);

        assertDeclined(processor.process(KEY, purchase("10", "5411")), DeclineReason.CARD_NOT_ACTIVE);
    }

    @Test
    void authorize_whenMccBlocked_declinesWithBlockedMcc() {
        assertDeclined(processor.process(KEY, purchase("10", "7995")), DeclineReason.BLOCKED_MCC);
    }

    @Test
    void authorize_whenAmountAbovePerTransactionLimit_declinesWithExceedsTransactionLimit() {
        assertDeclined(processor.process(KEY, purchase("500.01", "5411")), DeclineReason.EXCEEDS_TRANSACTION_LIMIT);
    }

    @Test
    void authorize_whenMonthlyLimitExceeded_declinesWithInsufficientMonthlyLimit() {
        when(monthlySpending.approvedInCurrentMonth(card.getId())).thenReturn(new BigDecimal("900.00"));

        assertDeclined(processor.process(KEY, purchase("100.01", "5411")), DeclineReason.INSUFFICIENT_MONTHLY_LIMIT);
    }

    @Test
    void authorize_whenSeveralRulesFail_reportsTheFirstInOrder() {
        card.getCompany().setStatus(CompanyStatus.BLOCKED);
        card.setStatus(CardStatus.FROZEN);

        assertDeclined(processor.process(KEY, purchase("9999", "7995")), DeclineReason.COMPANY_INACTIVE);
    }

    @Test
    void authorize_whenKeyAlreadyUsed_returnsOriginalWithoutLockingOrSaving() {
        Transaction original = existingTransaction();
        when(transactionRepository.findByIdempotencyKey(KEY)).thenReturn(Optional.of(original));

        TransactionResponse response = processor.process(KEY, purchase("10", "5411"));

        assertThat(response.transactionId()).isEqualTo(original.getId());
        verifyNoInteractions(cardRepository, monthlySpending);
        verify(transactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void authorize_whenSameKeyCommittedWhileWaitingForLock_returnsThatTransaction() {
        Transaction committedMeanwhile = existingTransaction();
        when(transactionRepository.findByIdempotencyKey(KEY))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(committedMeanwhile));

        TransactionResponse response = processor.process(KEY, purchase("10", "5411"));

        assertThat(response.transactionId()).isEqualTo(committedMeanwhile.getId());
        verify(transactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void authorize_whenCardDoesNotExist_throwsNotFoundAndPersistsNothing() {
        UUID unknown = UUID.randomUUID();
        when(cardRepository.findByIdForUpdate(unknown)).thenReturn(Optional.empty());

        AuthorizationRequest request = new AuthorizationRequest(unknown, BigDecimal.TEN, "Shop", "5411");

        assertThatThrownBy(() -> processor.process(KEY, request)).isInstanceOf(ResourceNotFoundException.class);
        verify(transactionRepository, never()).saveAndFlush(any());
    }

    private void assertDeclined(TransactionResponse response, DeclineReason reason) {
        assertThat(response.status()).isEqualTo(TransactionStatus.DECLINED);
        assertThat(response.declineReason()).isEqualTo(reason);
        verify(transactionRepository).saveAndFlush(any());
    }

    private Transaction existingTransaction() {
        Transaction tx = new Transaction();
        tx.setId(UUID.randomUUID());
        tx.setIdempotencyKey(KEY);
        tx.setCard(card);
        tx.setAmount(new BigDecimal("10.00"));
        tx.setMerchantName("Shop");
        tx.setMcc("5411");
        tx.setStatus(TransactionStatus.APPROVED);
        tx.setCreatedAt(NOW);
        return tx;
    }
}
