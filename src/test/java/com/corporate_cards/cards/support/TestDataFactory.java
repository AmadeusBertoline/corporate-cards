package com.corporate_cards.cards.support;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.boot.test.context.TestComponent;

import com.corporate_cards.cards.card.Card;
import com.corporate_cards.cards.card.CardRepository;
import com.corporate_cards.cards.card.CardStatus;
import com.corporate_cards.cards.company.Company;
import com.corporate_cards.cards.company.CompanyRepository;
import com.corporate_cards.cards.company.CompanyStatus;
import com.corporate_cards.cards.transaction.Transaction;
import com.corporate_cards.cards.transaction.TransactionRepository;
import com.corporate_cards.cards.transaction.TransactionStatus;

/** Persists entities straight through the repositories, so tests can set up any state. */
@TestComponent
public class TestDataFactory {

    private final CompanyRepository companyRepository;
    private final CardRepository cardRepository;
    private final TransactionRepository transactionRepository;

    public TestDataFactory(CompanyRepository companyRepository, CardRepository cardRepository,
                           TransactionRepository transactionRepository) {
        this.companyRepository = companyRepository;
        this.cardRepository = cardRepository;
        this.transactionRepository = transactionRepository;
    }

    public Company company(CompanyStatus status) {
        return companyRepository.save(TestEntities.company(status, randomCnpj()));
    }

    public Card card(Company company, String monthlyLimit, String perTransactionLimit, String... blockedMccs) {
        return card(company, CardStatus.ACTIVE, monthlyLimit, perTransactionLimit, blockedMccs);
    }

    public Card card(Company company, CardStatus status, String monthlyLimit, String perTransactionLimit,
                     String... blockedMccs) {
        Card card = TestEntities.card(company, status, monthlyLimit, perTransactionLimit);
        card.setBlockedMccs(new HashSet<>(Set.of(blockedMccs)));
        return cardRepository.save(card);
    }

    public Transaction approvedTransaction(Card card, String amount, Instant createdAt) {
        Transaction tx = new Transaction();
        tx.setIdempotencyKey("seed-" + ThreadLocalRandom.current().nextLong());
        tx.setCard(card);
        tx.setAmount(new BigDecimal(amount));
        tx.setMerchantName("Seeded merchant");
        tx.setMcc("5411");
        tx.setStatus(TransactionStatus.APPROVED);
        tx.setCreatedAt(createdAt);
        return transactionRepository.save(tx);
    }

    private static String randomCnpj() {
        return String.format("%014d", ThreadLocalRandom.current().nextLong(1L, 99_999_999_999_999L));
    }
}
