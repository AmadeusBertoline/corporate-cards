package com.corporate_cards.cards.authorization.rule;

import static com.corporate_cards.cards.authorization.rule.RuleTestSupport.activeCard;
import static com.corporate_cards.cards.authorization.rule.RuleTestSupport.context;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.corporate_cards.cards.card.Card;
import com.corporate_cards.cards.transaction.DeclineReason;

class PerTransactionLimitRuleTest {

    private final PerTransactionLimitRule rule = new PerTransactionLimitRule();

    @Test
    void evaluate_whenAmountEqualsLimit_passes() {
        assertThat(rule.evaluate(context(activeCard(), "500", "5411"))).isEmpty();
    }

    @Test
    void evaluate_whenAmountOneCentAboveLimit_declinesWithExceedsTransactionLimit() {
        assertThat(rule.evaluate(context(activeCard(), "500.01", "5411")))
                .contains(DeclineReason.EXCEEDS_TRANSACTION_LIMIT);
    }

    @Test
    void evaluate_whenLimitIsZero_declinesAnyAmount() {
        Card card = activeCard();
        card.setPerTransactionLimit(new java.math.BigDecimal("0.00"));

        assertThat(rule.evaluate(context(card, "0.01", "5411"))).contains(DeclineReason.EXCEEDS_TRANSACTION_LIMIT);
    }
}
