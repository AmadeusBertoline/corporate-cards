package com.corporate_cards.cards.authorization.rule;

import java.util.Optional;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.corporate_cards.cards.authorization.AuthorizationContext;
import com.corporate_cards.cards.company.CompanyStatus;
import com.corporate_cards.cards.transaction.DeclineReason;

@Component
@Order(10)
public class CompanyActiveRule implements AuthorizationRule {

    @Override
    public Optional<DeclineReason> evaluate(AuthorizationContext context) {
        return context.card().getCompany().getStatus() == CompanyStatus.ACTIVE
                ? Optional.empty()
                : Optional.of(DeclineReason.COMPANY_INACTIVE);
    }
}
