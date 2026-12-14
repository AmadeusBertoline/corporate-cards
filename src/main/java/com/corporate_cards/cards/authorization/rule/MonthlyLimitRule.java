package com.corporate_cards.cards.authorization.rule;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.corporate_cards.cards.authorization.AuthorizationContext;
import com.corporate_cards.cards.transaction.DeclineReason;
import com.corporate_cards.cards.transaction.MonthlySpending;

/**
 * Spent this month (APPROVED only, UTC calendar month) plus this purchase must fit the monthly limit.
 * Correct under concurrency only because the card row is locked before this rule runs.
 */
@Component
@Order(50)
public class MonthlyLimitRule implements AuthorizationRule {

    private final MonthlySpending monthlySpending;

    public MonthlyLimitRule(MonthlySpending monthlySpending) {
        this.monthlySpending = monthlySpending;
    }

    @Override
    public Optional<DeclineReason> evaluate(AuthorizationContext context) {
        BigDecimal spent = monthlySpending.approvedInCurrentMonth(context.card().getId());
        return spent.add(context.amount()).compareTo(context.card().getMonthlyLimit()) > 0
                ? Optional.of(DeclineReason.INSUFFICIENT_MONTHLY_LIMIT)
                : Optional.empty();
    }
}
