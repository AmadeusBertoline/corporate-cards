package com.corporate_cards.cards.transaction.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.corporate_cards.cards.transaction.DeclineReason;
import com.corporate_cards.cards.transaction.Transaction;
import com.corporate_cards.cards.transaction.TransactionStatus;

public record TransactionResponse(
        UUID transactionId,
        UUID cardId,
        BigDecimal amount,
        String merchantName,
        String mcc,
        TransactionStatus status,
        DeclineReason declineReason,
        Instant createdAt) {

    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(transaction.getId(), transaction.getCard().getId(),
                transaction.getAmount(), transaction.getMerchantName(), transaction.getMcc(),
                transaction.getStatus(), transaction.getDeclineReason(), transaction.getCreatedAt());
    }
}
