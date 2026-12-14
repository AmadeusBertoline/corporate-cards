package com.corporate_cards.cards.transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);

    /** Sum of APPROVED amounts of a card in {@code [from, to)}; zero when there are none. */
    @Query("""
            select coalesce(sum(t.amount), 0)
            from Transaction t
            where t.card.id = :cardId
              and t.status = com.corporate_cards.cards.transaction.TransactionStatus.APPROVED
              and t.createdAt >= :from
              and t.createdAt < :to
            """)
    BigDecimal sumApprovedAmount(@Param("cardId") UUID cardId,
                                 @Param("from") Instant from,
                                 @Param("to") Instant to);

    Page<Transaction> findByCardId(UUID cardId, Pageable pageable);

    long countByCardId(UUID cardId);
}
