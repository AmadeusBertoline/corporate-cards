package com.corporate_cards.cards.authorization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.corporate_cards.cards.authorization.dto.AuthorizationRequest;
import com.corporate_cards.cards.transaction.Transaction;
import com.corporate_cards.cards.transaction.TransactionStatus;
import com.corporate_cards.cards.transaction.dto.TransactionResponse;

@ExtendWith(MockitoExtension.class)
class AuthorizationServiceTest {

    private static final String KEY = "key-123";

    @Mock
    private AuthorizationProcessor processor;

    @InjectMocks
    private AuthorizationService service;

    private final AuthorizationRequest request =
            new AuthorizationRequest(UUID.randomUUID(), BigDecimal.TEN, "Shop", "5411");

    @Test
    void authorize_whenIdempotencyKeyConflicts_returnsTheTransactionThatWon() {
        TransactionResponse winner = new TransactionResponse(UUID.randomUUID(), request.cardId(), BigDecimal.TEN,
                "Shop", "5411", TransactionStatus.APPROVED, null, Instant.now());
        when(processor.process(KEY, request)).thenThrow(violation(Transaction.IDEMPOTENCY_KEY_CONSTRAINT));
        when(processor.findByIdempotencyKey(KEY)).thenReturn(Optional.of(winner));

        assertThat(service.authorize(KEY, request)).isEqualTo(winner);
    }

    @Test
    void authorize_whenAnotherConstraintFails_rethrows() {
        DataIntegrityViolationException other = violation("fk_transaction_card");
        when(processor.process(KEY, request)).thenThrow(other);

        assertThatThrownBy(() -> service.authorize(KEY, request)).isSameAs(other);
        verify(processor, never()).findByIdempotencyKey(KEY);
    }

    private static DataIntegrityViolationException violation(String constraint) {
        return new DataIntegrityViolationException("duplicate",
                new ConstraintViolationException("duplicate", new SQLException(), constraint));
    }
}
