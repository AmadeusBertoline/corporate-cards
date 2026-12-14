package com.corporate_cards.cards.transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.corporate_cards.cards.card.Card;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One authorization attempt, approved or declined. Never deleted: it is the audit trail. */
@Entity
@Table(name = "transactions",
        uniqueConstraints = @UniqueConstraint(name = Transaction.IDEMPOTENCY_KEY_CONSTRAINT,
                columnNames = "idempotency_key"),
        indexes = @Index(name = "idx_tx_card_status_created", columnList = "card_id, status, created_at"))
@Getter
@Setter
@NoArgsConstructor
public class Transaction {

    public static final String IDEMPOTENCY_KEY_CONSTRAINT = "uk_transaction_idempotency_key";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "idempotency_key", nullable = false, length = 255, updatable = false)
    private String idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_id", nullable = false, updatable = false,
            foreignKey = @ForeignKey(name = "fk_transaction_card"))
    private Card card;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal amount;

    @Column(name = "merchant_name", nullable = false, length = 150, updatable = false)
    private String merchantName;

    @Column(name = "mcc", nullable = false, length = 4, updatable = false)
    private String mcc;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TransactionStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "decline_reason", length = 40)
    private DeclineReason declineReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
