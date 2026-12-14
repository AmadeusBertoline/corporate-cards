package com.corporate_cards.cards.transaction;

public enum DeclineReason {
    COMPANY_INACTIVE,
    CARD_NOT_ACTIVE,
    BLOCKED_MCC,
    EXCEEDS_TRANSACTION_LIMIT,
    INSUFFICIENT_MONTHLY_LIMIT
}
