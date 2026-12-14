package com.corporate_cards.cards.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.corporate_cards.cards.card.dto.CardSummaryResponse;
import com.corporate_cards.cards.card.dto.CreateCardRequest;
import com.corporate_cards.cards.card.dto.UpdateCardPoliciesRequest;
import com.corporate_cards.cards.company.CompanyRepository;
import com.corporate_cards.cards.company.CompanyStatus;
import com.corporate_cards.cards.shared.exception.BusinessRuleException;
import com.corporate_cards.cards.shared.exception.InvalidStateTransitionException;
import com.corporate_cards.cards.shared.exception.ResourceNotFoundException;
import com.corporate_cards.cards.support.TestEntities;
import com.corporate_cards.cards.transaction.MonthlySpending;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;
    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private MonthlySpending monthlySpending;

    private CardService cardService;
    private Card card;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC);
        cardService = new CardService(cardRepository, companyRepository, monthlySpending, clock);
        card = TestEntities.card(TestEntities.company(CompanyStatus.ACTIVE), CardStatus.ACTIVE, "1000.00", "500.00");
        card.setId(UUID.randomUUID());
    }

    @Test
    void issue_whenCompanyDoesNotExist_throwsNotFound() {
        UUID companyId = UUID.randomUUID();
        when(companyRepository.findById(companyId)).thenReturn(Optional.empty());

        CreateCardRequest request = new CreateCardRequest(companyId, "Maria", BigDecimal.TEN, BigDecimal.ONE, null);

        assertThatThrownBy(() -> cardService.issue(request)).isInstanceOf(ResourceNotFoundException.class);
        verify(cardRepository, never()).save(any());
    }

    @Test
    void changeStatus_whenCanceled_throwsInvalidStateTransition() {
        card.setStatus(CardStatus.CANCELED);
        when(cardRepository.findById(card.getId())).thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.changeStatus(card.getId(), CardStatus.ACTIVE))
                .isInstanceOf(InvalidStateTransitionException.class)
                .hasMessageContaining("CANCELED");
        verify(cardRepository, never()).save(any());
    }

    @Test
    void changeStatus_whenAllowed_savesNewStatus() {
        when(cardRepository.findById(card.getId())).thenReturn(Optional.of(card));
        when(cardRepository.save(card)).thenReturn(card);

        assertThat(cardService.changeStatus(card.getId(), CardStatus.FROZEN).status()).isEqualTo(CardStatus.FROZEN);
        verify(cardRepository).save(card);
    }

    @Test
    void updatePolicies_whenCardCanceled_throwsBusinessRule() {
        card.setStatus(CardStatus.CANCELED);
        when(cardRepository.findById(card.getId())).thenReturn(Optional.of(card));

        UpdateCardPoliciesRequest request = new UpdateCardPoliciesRequest(BigDecimal.TEN, BigDecimal.ONE, Set.of());

        assertThatThrownBy(() -> cardService.updatePolicies(card.getId(), request))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code").isEqualTo("CARD_CANCELED");
    }

    @Test
    void updatePolicies_replacesLimitsAndBlockedMccs() {
        card.getBlockedMccs().add("7995");
        when(cardRepository.findById(card.getId())).thenReturn(Optional.of(card));
        when(cardRepository.save(card)).thenReturn(card);

        var response = cardService.updatePolicies(card.getId(),
                new UpdateCardPoliciesRequest(new BigDecimal("2000"), new BigDecimal("300.5"), Set.of("5813")));

        assertThat(response.monthlyLimit()).isEqualByComparingTo("2000.00");
        assertThat(response.perTransactionLimit()).isEqualTo(new BigDecimal("300.50"));
        assertThat(response.blockedMccs()).containsExactly("5813");
    }

    @Test
    void summary_whenSpentExceedsLoweredLimit_availableIsZero() {
        card.setMonthlyLimit(new BigDecimal("100.00"));
        when(cardRepository.findById(card.getId())).thenReturn(Optional.of(card));
        when(monthlySpending.approvedInCurrentMonth(card.getId())).thenReturn(new BigDecimal("400.00"));

        CardSummaryResponse summary = cardService.summary(card.getId());

        assertThat(summary.spentThisMonth()).isEqualByComparingTo("400.00");
        assertThat(summary.availableLimit()).isEqualByComparingTo("0.00");
    }

    @Test
    void summary_availableIsLimitMinusSpent() {
        when(cardRepository.findById(card.getId())).thenReturn(Optional.of(card));
        when(monthlySpending.approvedInCurrentMonth(card.getId())).thenReturn(new BigDecimal("250.25"));

        assertThat(cardService.summary(card.getId()).availableLimit()).isEqualByComparingTo("749.75");
    }
}
