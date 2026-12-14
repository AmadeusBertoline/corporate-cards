package com.corporate_cards.cards.authorization.rule;

import static com.corporate_cards.cards.authorization.rule.RuleTestSupport.activeCard;
import static com.corporate_cards.cards.authorization.rule.RuleTestSupport.context;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.corporate_cards.cards.card.Card;
import com.corporate_cards.cards.transaction.DeclineReason;

class MccAllowedRuleTest {

    private final MccAllowedRule rule = new MccAllowedRule();

    @Test
    void evaluate_whenMccNotBlocked_passes() {
        Card card = activeCard();
        card.getBlockedMccs().add("7995");

        assertThat(rule.evaluate(context(card, "10.00", "5411"))).isEmpty();
    }

    @Test
    void evaluate_whenMccBlocked_declinesWithBlockedMcc() {
        Card card = activeCard();
        card.getBlockedMccs().add("7995");

        assertThat(rule.evaluate(context(card, "10.00", "7995"))).contains(DeclineReason.BLOCKED_MCC);
    }
}
