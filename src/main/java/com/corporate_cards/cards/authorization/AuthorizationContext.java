package com.corporate_cards.cards.authorization;

import java.math.BigDecimal;

import com.corporate_cards.cards.card.Card;

/** Everything a rule may look at. The card is locked (PESSIMISTIC_WRITE) while rules run. */
public record AuthorizationContext(Card card, BigDecimal amount, String mcc) {
}
