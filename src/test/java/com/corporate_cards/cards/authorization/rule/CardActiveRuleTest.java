package com.corporate_cards.cards.authorization.rule;

import static com.corporate_cards.cards.authorization.rule.RuleTestSupport.activeCard;
import static com.corporate_cards.cards.authorization.rule.RuleTestSupport.context;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.corporate_cards.cards.card.Card;
import com.corporate_cards.cards.card.CardStatus;
import com.corporate_cards.cards.transaction.DeclineReason;

class CardActiveRuleTest {

    private final CardActiveRule rule = new CardActiveRule();

    @Test
    void evaluate_whenCardActive_passes() {
        assertThat(rule.evaluate(context(activeCard(), "10.00", "5411"))).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(value = CardStatus.class, names = {"FROZEN", "CANCELED"})
    void evaluate_whenCardNotActive_declinesWithCardNotActive(CardStatus status) {
        Card card = activeCard();
        card.setStatus(status);

        assertThat(rule.evaluate(context(card, "10.00", "5411"))).contains(DeclineReason.CARD_NOT_ACTIVE);
    }
}
