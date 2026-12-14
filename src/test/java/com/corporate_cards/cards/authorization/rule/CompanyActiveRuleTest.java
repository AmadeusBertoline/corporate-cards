package com.corporate_cards.cards.authorization.rule;

import static com.corporate_cards.cards.authorization.rule.RuleTestSupport.activeCard;
import static com.corporate_cards.cards.authorization.rule.RuleTestSupport.context;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.corporate_cards.cards.card.Card;
import com.corporate_cards.cards.company.CompanyStatus;
import com.corporate_cards.cards.transaction.DeclineReason;

class CompanyActiveRuleTest {

    private final CompanyActiveRule rule = new CompanyActiveRule();

    @Test
    void evaluate_whenCompanyActive_passes() {
        assertThat(rule.evaluate(context(activeCard(), "10.00", "5411"))).isEmpty();
    }

    @Test
    void evaluate_whenCompanyBlocked_declinesWithCompanyInactive() {
        Card card = activeCard();
        card.getCompany().setStatus(CompanyStatus.BLOCKED);

        assertThat(rule.evaluate(context(card, "10.00", "5411"))).contains(DeclineReason.COMPANY_INACTIVE);
    }
}
