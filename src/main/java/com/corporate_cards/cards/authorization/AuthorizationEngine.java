package com.corporate_cards.cards.authorization;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.corporate_cards.cards.authorization.rule.AuthorizationRule;
import com.corporate_cards.cards.transaction.DeclineReason;

/** Runs the rules in {@code @Order} and stops at the first decline. */
@Component
public class AuthorizationEngine {

    private final List<AuthorizationRule> rules;

    /** Spring injects the rule beans already sorted by {@code @Order}. */
    public AuthorizationEngine(List<AuthorizationRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public Optional<DeclineReason> evaluate(AuthorizationContext context) {
        for (AuthorizationRule rule : rules) {
            Optional<DeclineReason> decline = rule.evaluate(context);
            if (decline.isPresent()) {
                return decline;
            }
        }
        return Optional.empty();
    }
}
