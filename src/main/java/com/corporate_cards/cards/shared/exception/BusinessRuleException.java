package com.corporate_cards.cards.shared.exception;

/**
 * A request that is well formed but violates a state or business rule (HTTP 422).
 * The {@code code} is exposed to clients as the {@code error} property of the problem.
 */
public class BusinessRuleException extends RuntimeException {

    private final String code;

    public BusinessRuleException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
