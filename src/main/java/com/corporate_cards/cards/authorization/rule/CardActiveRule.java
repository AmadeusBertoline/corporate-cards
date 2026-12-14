package com.corporate_cards.cards.authorization.rule;

import java.util.Optional;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.corporate_cards.cards.authorization.AuthorizationContext;
import com.corporate_cards.cards.card.CardStatus;
import com.corporate_cards.cards.transaction.DeclineReason;

@Component
@Order(20)
public class CardActiveRule implements AuthorizationRule {

    @Override
    public Optional<DeclineReason> evaluate(AuthorizationContext context) {
        return context.card().getStatus() == CardStatus.ACTIVE
                ? Optional.empty()
                : Optional.of(DeclineReason.CARD_NOT_ACTIVE);
    }
}
