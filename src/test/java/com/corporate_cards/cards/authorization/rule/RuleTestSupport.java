package com.corporate_cards.cards.authorization.rule;

import java.math.BigDecimal;
import java.util.UUID;

import com.corporate_cards.cards.authorization.AuthorizationContext;
import com.corporate_cards.cards.card.Card;
import com.corporate_cards.cards.card.CardStatus;
import com.corporate_cards.cards.company.CompanyStatus;
import com.corporate_cards.cards.support.TestEntities;

final class RuleTestSupport {

    private RuleTestSupport() {
    }

    /** Active card of an active company: monthly limit 1000.00, per-transaction limit 500.00. */
    static Card activeCard() {
        Card card = TestEntities.card(TestEntities.company(CompanyStatus.ACTIVE), CardStatus.ACTIVE, "1000.00", "500.00");
        card.setId(UUID.randomUUID());
        return card;
    }

    static AuthorizationContext context(Card card, String amount, String mcc) {
        return new AuthorizationContext(card, new BigDecimal(amount), mcc);
    }
}
