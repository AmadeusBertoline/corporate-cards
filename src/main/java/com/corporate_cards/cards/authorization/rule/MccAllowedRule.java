package com.corporate_cards.cards.authorization.rule;

import java.util.Optional;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.corporate_cards.cards.authorization.AuthorizationContext;
import com.corporate_cards.cards.transaction.DeclineReason;

@Component
@Order(30)
public class MccAllowedRule implements AuthorizationRule {

    @Override
    public Optional<DeclineReason> evaluate(AuthorizationContext context) {
        return context.card().getBlockedMccs().contains(context.mcc())
                ? Optional.of(DeclineReason.BLOCKED_MCC)
                : Optional.empty();
    }
}
