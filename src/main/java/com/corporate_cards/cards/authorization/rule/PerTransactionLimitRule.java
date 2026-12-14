package com.corporate_cards.cards.authorization.rule;

import java.util.Optional;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.corporate_cards.cards.authorization.AuthorizationContext;
import com.corporate_cards.cards.transaction.DeclineReason;

@Component
@Order(40)
public class PerTransactionLimitRule implements AuthorizationRule {

    @Override
    public Optional<DeclineReason> evaluate(AuthorizationContext context) {
        return context.amount().compareTo(context.card().getPerTransactionLimit()) > 0
                ? Optional.of(DeclineReason.EXCEEDS_TRANSACTION_LIMIT)
                : Optional.empty();
    }
}
