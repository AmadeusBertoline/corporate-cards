package com.corporate_cards.cards.transaction;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.corporate_cards.cards.card.CardRepository;
import com.corporate_cards.cards.shared.exception.ResourceNotFoundException;
import com.corporate_cards.cards.transaction.dto.TransactionResponse;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final CardRepository cardRepository;

    public TransactionService(TransactionRepository transactionRepository, CardRepository cardRepository) {
        this.transactionRepository = transactionRepository;
        this.cardRepository = cardRepository;
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> listByCard(UUID cardId, Pageable pageable) {
        if (!cardRepository.existsById(cardId)) {
            throw new ResourceNotFoundException("Card", cardId);
        }
        return transactionRepository.findByCardId(cardId, pageable).map(TransactionResponse::from);
    }
}
