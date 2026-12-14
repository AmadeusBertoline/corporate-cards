package com.corporate_cards.cards.shared.config;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.corporate_cards.cards.authorization.AuthorizationService;
import com.corporate_cards.cards.authorization.dto.AuthorizationRequest;
import com.corporate_cards.cards.card.CardService;
import com.corporate_cards.cards.card.CardStatus;
import com.corporate_cards.cards.card.dto.CardResponse;
import com.corporate_cards.cards.card.dto.CreateCardRequest;
import com.corporate_cards.cards.company.CompanyRepository;
import com.corporate_cards.cards.company.CompanyService;
import com.corporate_cards.cards.company.CompanyStatus;
import com.corporate_cards.cards.company.dto.CompanyResponse;
import com.corporate_cards.cards.company.dto.CreateCompanyRequest;

/**
 * Makes the app demoable on first run. Only runs on an empty database and when {@code app.seed.enabled=true}
 * (disabled in tests). Everything goes through the real services, so seeded transactions obey every rule.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final CompanyRepository companyRepository;
    private final CompanyService companyService;
    private final CardService cardService;
    private final AuthorizationService authorizationService;

    public DemoDataSeeder(CompanyRepository companyRepository, CompanyService companyService,
                          CardService cardService, AuthorizationService authorizationService) {
        this.companyRepository = companyRepository;
        this.companyService = companyService;
        this.cardService = cardService;
        this.authorizationService = authorizationService;
    }

    @Override
    public void run(String... args) {
        if (companyRepository.count() > 0) {
            return;
        }

        CompanyResponse acme = companyService.create(new CreateCompanyRequest("Acme Tecnologia Ltda", "11222333000181"));
        CompanyResponse blocked = companyService.create(new CreateCompanyRequest("Exemplo Comércio S.A.", "44555666000199"));
        companyRepository.findById(blocked.id()).ifPresent(company -> {
            company.setStatus(CompanyStatus.BLOCKED);
            companyRepository.save(company);
        });

        CardResponse maria = issue(acme.id(), "Maria Souza", "5000.00", "1500.00", Set.of("7995", "5813"));
        CardResponse joao = issue(acme.id(), "João Lima", "1000.00", "800.00", Set.of());
        CardResponse ana = issue(acme.id(), "Ana Pereira", "3000.00", "1000.00", Set.of("7995"));
        CardResponse carlos = issue(blocked.id(), "Carlos Mendes", "2000.00", "500.00", Set.of());

        authorize(maria.id(), "89.90", "Uber Trip", "4121");                // approved
        authorize(maria.id(), "1249.00", "Hotel Central", "7011");          // approved
        authorize(maria.id(), "350.00", "Bet Online", "7995");              // BLOCKED_MCC
        authorize(maria.id(), "2000.00", "Notebook Store", "5732");         // EXCEEDS_TRANSACTION_LIMIT
        authorize(joao.id(), "700.00", "Companhia Aérea", "4511");          // approved
        authorize(joao.id(), "450.00", "Restaurante Sabor", "5812");        // INSUFFICIENT_MONTHLY_LIMIT
        authorize(carlos.id(), "120.00", "Papelaria", "5943");              // COMPANY_INACTIVE

        cardService.changeStatus(ana.id(), CardStatus.FROZEN);
        authorize(ana.id(), "60.00", "Café da Esquina", "5814");            // CARD_NOT_ACTIVE

        log.info("Demo data loaded: 2 companies, 4 cards, 8 transactions");
    }

    private CardResponse issue(UUID companyId, String holder, String monthly, String perTransaction,
                               Set<String> blockedMccs) {
        return cardService.issue(new CreateCardRequest(companyId, holder, new BigDecimal(monthly),
                new BigDecimal(perTransaction), blockedMccs));
    }

    private void authorize(UUID cardId, String amount, String merchant, String mcc) {
        authorizationService.authorize("seed-" + UUID.randomUUID(),
                new AuthorizationRequest(cardId, new BigDecimal(amount), merchant, mcc));
    }
}
