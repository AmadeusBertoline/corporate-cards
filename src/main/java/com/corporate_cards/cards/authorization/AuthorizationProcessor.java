package com.corporate_cards.cards.authorization;

import java.time.Clock;
import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.corporate_cards.cards.authorization.dto.AuthorizationRequest;
import com.corporate_cards.cards.card.Card;
import com.corporate_cards.cards.card.CardRepository;
import com.corporate_cards.cards.shared.exception.ResourceNotFoundException;
import com.corporate_cards.cards.shared.money.Money;
import com.corporate_cards.cards.shared.time.Timestamps;
import com.corporate_cards.cards.transaction.DeclineReason;
import com.corporate_cards.cards.transaction.Transaction;
import com.corporate_cards.cards.transaction.TransactionRepository;
import com.corporate_cards.cards.transaction.TransactionStatus;
import com.corporate_cards.cards.transaction.dto.TransactionResponse;

/**
 * The transactional unit of an authorization: idempotency check, card lock, rules and persistence
 * all happen in one database transaction, so the card lock is held until the new transaction commits.
 */
@Component
public class AuthorizationProcessor {

    private final TransactionRepository transactionRepository;
    private final CardRepository cardRepository;
    private final AuthorizationEngine engine;
    private final Clock clock;

    public AuthorizationProcessor(TransactionRepository transactionRepository, CardRepository cardRepository,
                                  AuthorizationEngine engine, Clock clock) {
        this.transactionRepository = transactionRepository;
        this.cardRepository = cardRepository;
        this.engine = engine;
        this.clock = clock;
    }

    @Transactional
    public TransactionResponse process(String idempotencyKey, AuthorizationRequest request) {
        // 1. Idempotency: a known key returns the original result, without re-evaluating anything.
        Optional<TransactionResponse> existing = findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        // 2. SELECT ... FOR UPDATE: concurrent authorizations of this card wait here.
        Card card = cardRepository.findByIdForUpdate(request.cardId())
                .orElseThrow(() -> new ResourceNotFoundException("Card", request.cardId()));

        // A request with the same key may have committed while we waited for the lock.
        existing = findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        // 3-7. Business rules, in order; 8. approve when none declines.
        var amount = Money.of(request.amount());
        Optional<DeclineReason> decline = engine.evaluate(new AuthorizationContext(card, amount, request.mcc()));

        Transaction transaction = new Transaction();
        transaction.setIdempotencyKey(idempotencyKey);
        transaction.setCard(card);
        transaction.setAmount(amount);
        transaction.setMerchantName(request.merchantName().trim());
        transaction.setMcc(request.mcc());
        transaction.setStatus(decline.isPresent() ? TransactionStatus.DECLINED : TransactionStatus.APPROVED);
        transaction.setDeclineReason(decline.orElse(null));
        transaction.setCreatedAt(Timestamps.now(clock));
        return TransactionResponse.from(transactionRepository.saveAndFlush(transaction));
    }

    @Transactional(readOnly = true)
    public Optional<TransactionResponse> findByIdempotencyKey(String idempotencyKey) {
        return transactionRepository.findByIdempotencyKey(idempotencyKey).map(TransactionResponse::from);
    }
}
