package com.corporate_cards.cards.transaction;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.corporate_cards.cards.shared.money.Money;

/**
 * Amount already spent by a card in the current calendar month (UTC).
 * Runs inside the caller's transaction; the authorization flow calls it while holding the card lock.
 */
@Component
public class MonthlySpending {

    private final TransactionRepository transactionRepository;
    private final Clock clock;

    public MonthlySpending(TransactionRepository transactionRepository, Clock clock) {
        this.transactionRepository = transactionRepository;
        this.clock = clock;
    }

    public BigDecimal approvedInCurrentMonth(UUID cardId) {
        YearMonth month = YearMonth.now(clock.withZone(ZoneOffset.UTC));
        Instant from = month.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant to = month.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        return Money.of(transactionRepository.sumApprovedAmount(cardId, from, to));
    }
}
