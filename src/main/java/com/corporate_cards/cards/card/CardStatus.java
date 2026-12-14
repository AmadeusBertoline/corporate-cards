package com.corporate_cards.cards.card;

import java.util.Map;
import java.util.Set;

/**
 * Card lifecycle. The allowed transitions live here and only here:
 * {@code ACTIVE ⇄ FROZEN} and {@code ACTIVE | FROZEN → CANCELED} (final).
 */
public enum CardStatus {
    ACTIVE,
    FROZEN,
    CANCELED;

    private static final Map<CardStatus, Set<CardStatus>> ALLOWED = Map.of(
            ACTIVE, Set.of(FROZEN, CANCELED),
            FROZEN, Set.of(ACTIVE, CANCELED),
            CANCELED, Set.of());

    public boolean canTransitionTo(CardStatus target) {
        return ALLOWED.get(this).contains(target);
    }
}
