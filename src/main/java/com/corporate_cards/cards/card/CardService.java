package com.corporate_cards.cards.card;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.corporate_cards.cards.card.dto.CardResponse;
import com.corporate_cards.cards.card.dto.CardSummaryResponse;
import com.corporate_cards.cards.card.dto.CreateCardRequest;
import com.corporate_cards.cards.card.dto.UpdateCardPoliciesRequest;
import com.corporate_cards.cards.company.Company;
import com.corporate_cards.cards.company.CompanyRepository;
import com.corporate_cards.cards.shared.exception.BusinessRuleException;
import com.corporate_cards.cards.shared.exception.InvalidStateTransitionException;
import com.corporate_cards.cards.shared.exception.ResourceNotFoundException;
import com.corporate_cards.cards.shared.money.Money;
import com.corporate_cards.cards.shared.time.Timestamps;
import com.corporate_cards.cards.transaction.MonthlySpending;

@Service
public class CardService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final CardRepository cardRepository;
    private final CompanyRepository companyRepository;
    private final MonthlySpending monthlySpending;
    private final Clock clock;

    public CardService(CardRepository cardRepository, CompanyRepository companyRepository,
                       MonthlySpending monthlySpending, Clock clock) {
        this.cardRepository = cardRepository;
        this.companyRepository = companyRepository;
        this.monthlySpending = monthlySpending;
        this.clock = clock;
    }

    @Transactional
    public CardResponse issue(CreateCardRequest request) {
        Company company = companyRepository.findById(request.companyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company", request.companyId()));

        Card card = new Card();
        card.setCompany(company);
        card.setHolderName(request.holderName().trim());
        card.setLastFourDigits(String.format("%04d", RANDOM.nextInt(10_000)));
        card.setStatus(CardStatus.ACTIVE);
        card.setMonthlyLimit(Money.of(request.monthlyLimit()));
        card.setPerTransactionLimit(Money.of(request.perTransactionLimit()));
        card.setBlockedMccs(copyOf(request.blockedMccs()));
        card.setCreatedAt(Timestamps.now(clock));
        return CardResponse.from(cardRepository.save(card));
    }

    @Transactional
    public CardResponse changeStatus(UUID cardId, CardStatus target) {
        Card card = findCard(cardId);
        if (!card.getStatus().canTransitionTo(target)) {
            throw new InvalidStateTransitionException(
                    "Card cannot change from " + card.getStatus() + " to " + target);
        }
        card.setStatus(target);
        return CardResponse.from(cardRepository.save(card));
    }

    @Transactional
    public CardResponse updatePolicies(UUID cardId, UpdateCardPoliciesRequest request) {
        Card card = findCard(cardId);
        if (card.getStatus() == CardStatus.CANCELED) {
            throw new BusinessRuleException("CARD_CANCELED", "Policies of a canceled card cannot be changed");
        }
        card.setMonthlyLimit(Money.of(request.monthlyLimit()));
        card.setPerTransactionLimit(Money.of(request.perTransactionLimit()));
        card.getBlockedMccs().clear();
        card.getBlockedMccs().addAll(copyOf(request.blockedMccs()));
        return CardResponse.from(cardRepository.save(card));
    }

    @Transactional(readOnly = true)
    public CardSummaryResponse summary(UUID cardId) {
        Card card = findCard(cardId);
        BigDecimal spent = monthlySpending.approvedInCurrentMonth(cardId);
        // The limit can be lowered below what was already spent: available never goes negative.
        BigDecimal available = card.getMonthlyLimit().subtract(spent).max(Money.zero());
        return new CardSummaryResponse(CardResponse.from(card), card.getMonthlyLimit(), spent, available);
    }

    @Transactional(readOnly = true)
    public Page<CardResponse> list(CardStatus status, Pageable pageable) {
        Page<Card> cards = status == null
                ? cardRepository.findAll(pageable)
                : cardRepository.findByStatus(status, pageable);
        return cards.map(CardResponse::from);
    }

    private Card findCard(UUID cardId) {
        return cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Card", cardId));
    }

    private static Set<String> copyOf(Set<String> mccs) {
        return mccs == null ? new HashSet<>() : new HashSet<>(mccs);
    }
}
