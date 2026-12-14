package com.corporate_cards.cards.card;

import static com.corporate_cards.cards.card.CardStatus.ACTIVE;
import static com.corporate_cards.cards.card.CardStatus.CANCELED;
import static com.corporate_cards.cards.card.CardStatus.FROZEN;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class CardStatusTest {

    static Stream<Arguments> everyTransition() {
        return Stream.of(
                Arguments.of(ACTIVE, ACTIVE, false),
                Arguments.of(ACTIVE, FROZEN, true),
                Arguments.of(ACTIVE, CANCELED, true),
                Arguments.of(FROZEN, ACTIVE, true),
                Arguments.of(FROZEN, FROZEN, false),
                Arguments.of(FROZEN, CANCELED, true),
                Arguments.of(CANCELED, ACTIVE, false),
                Arguments.of(CANCELED, FROZEN, false),
                Arguments.of(CANCELED, CANCELED, false));
    }

    @ParameterizedTest(name = "{0} -> {1} allowed={2}")
    @MethodSource("everyTransition")
    void canTransitionTo_followsTheCardLifecycle(CardStatus from, CardStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }
}
