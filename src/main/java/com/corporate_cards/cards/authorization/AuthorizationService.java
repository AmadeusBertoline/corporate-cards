package com.corporate_cards.cards.authorization;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.corporate_cards.cards.authorization.dto.AuthorizationRequest;
import com.corporate_cards.cards.transaction.Transaction;
import com.corporate_cards.cards.transaction.dto.TransactionResponse;

/**
 * Entry point of the authorization flow. Not transactional on purpose: when two requests with the same
 * {@code Idempotency-Key} race past every check (e.g. targeting different cards, so the card lock does not
 * serialize them), the UNIQUE constraint rejects the loser. Its transaction is rolled back, and the original
 * result is read again in a fresh transaction.
 */
@Service
public class AuthorizationService {

    private final AuthorizationProcessor processor;

    public AuthorizationService(AuthorizationProcessor processor) {
        this.processor = processor;
    }

    public TransactionResponse authorize(String idempotencyKey, AuthorizationRequest request) {
        try {
            return processor.process(idempotencyKey, request);
        } catch (DataIntegrityViolationException ex) {
            if (!isIdempotencyKeyConflict(ex)) {
                throw ex;
            }
            return processor.findByIdempotencyKey(idempotencyKey).orElseThrow(() -> ex);
        }
    }

    private static boolean isIdempotencyKeyConflict(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && Transaction.IDEMPOTENCY_KEY_CONSTRAINT.equalsIgnoreCase(violation.getConstraintName())) {
                return true;
            }
        }
        return false;
    }
}
