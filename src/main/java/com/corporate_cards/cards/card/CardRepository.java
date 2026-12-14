package com.corporate_cards.cards.card;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface CardRepository extends JpaRepository<Card, UUID> {

    /**
     * {@code SELECT ... FOR UPDATE} on the card row. Serializes concurrent authorizations
     * of the same card until the surrounding transaction ends. Only the card row is locked:
     * the company is loaded lazily so cards of the same company do not block each other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Card c where c.id = :id")
    Optional<Card> findByIdForUpdate(@Param("id") UUID id);

    Page<Card> findByStatus(CardStatus status, Pageable pageable);
}
