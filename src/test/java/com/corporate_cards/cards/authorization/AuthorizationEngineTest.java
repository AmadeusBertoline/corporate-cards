package com.corporate_cards.cards.authorization;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.corporate_cards.cards.authorization.rule.AuthorizationRule;
import com.corporate_cards.cards.transaction.DeclineReason;

class AuthorizationEngineTest {

    private final AuthorizationContext context = new AuthorizationContext(null, BigDecimal.ONE, "5411");

    @Test
    void evaluate_whenEveryRulePasses_approves() {
        AuthorizationEngine engine = new AuthorizationEngine(List.of(ctx -> Optional.empty(), ctx -> Optional.empty()));

        assertThat(engine.evaluate(context)).isEmpty();
    }

    @Test
    void evaluate_returnsFirstDeclineAndSkipsLaterRules() {
        List<String> executed = new ArrayList<>();
        AuthorizationRule passes = ctx -> {
            executed.add("first");
            return Optional.empty();
        };
        AuthorizationRule declines = ctx -> {
            executed.add("second");
            return Optional.of(DeclineReason.BLOCKED_MCC);
        };
        AuthorizationRule neverRuns = ctx -> {
            executed.add("third");
            return Optional.of(DeclineReason.INSUFFICIENT_MONTHLY_LIMIT);
        };

        AuthorizationEngine engine = new AuthorizationEngine(List.of(passes, declines, neverRuns));

        assertThat(engine.evaluate(context)).contains(DeclineReason.BLOCKED_MCC);
        assertThat(executed).containsExactly("first", "second");
    }
}
