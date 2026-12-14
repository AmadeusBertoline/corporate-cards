package com.corporate_cards.cards.authorization.rule;

import java.util.Optional;

import com.corporate_cards.cards.authorization.AuthorizationContext;
import com.corporate_cards.cards.transaction.DeclineReason;

/**
 * One business check of the authorization engine. Rules are Spring beans ordered with {@code @Order};
 * adding a rule means adding a bean, never changing the engine.
 */
public interface AuthorizationRule {

    /** @return the decline reason when the purchase breaks this rule, empty when it passes. */
    Optional<DeclineReason> evaluate(AuthorizationContext context);
}
