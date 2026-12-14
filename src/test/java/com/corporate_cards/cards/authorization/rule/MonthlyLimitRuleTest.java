package com.corporate_cards.cards.authorization.rule;

import static com.corporate_cards.cards.authorization.rule.RuleTestSupport.activeCard;
import static com.corporate_cards.cards.authorization.rule.RuleTestSupport.context;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.corporate_cards.cards.card.Card;
import com.corporate_cards.cards.transaction.DeclineReason;
import com.corporate_cards.cards.transaction.MonthlySpending;

@ExtendWith(MockitoExtension.class)
class MonthlyLimitRuleTest {

    @Mock
    private MonthlySpending monthlySpending;

    private MonthlyLimitRule rule;
    private Card card;

    @BeforeEach
    void setUp() {
        rule = new MonthlyLimitRule(monthlySpending);
        card = activeCard(); // monthly limit 1000.00
    }

    @Test
    void evaluate_whenSpentPlusAmountEqualsLimit_passes() {
        when(monthlySpending.approvedInCurrentMonth(card.getId())).thenReturn(new BigDecimal("600.00"));

        assertThat(rule.evaluate(context(card, "400.00", "5411"))).isEmpty();
    }

    @Test
    void evaluate_whenSpentPlusAmountExceedsLimit_declinesWithInsufficientMonthlyLimit() {
        when(monthlySpending.approvedInCurrentMonth(card.getId())).thenReturn(new BigDecimal("600.00"));

        assertThat(rule.evaluate(context(card, "400.01", "5411")))
                .contains(DeclineReason.INSUFFICIENT_MONTHLY_LIMIT);
    }
}
