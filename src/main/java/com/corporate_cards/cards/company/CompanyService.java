package com.corporate_cards.cards.company;

import java.time.Clock;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.corporate_cards.cards.company.dto.CompanyResponse;
import com.corporate_cards.cards.company.dto.CreateCompanyRequest;
import com.corporate_cards.cards.shared.exception.DuplicateResourceException;
import com.corporate_cards.cards.shared.time.Timestamps;

@Service
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final Clock clock;

    public CompanyService(CompanyRepository companyRepository, Clock clock) {
        this.companyRepository = companyRepository;
        this.clock = clock;
    }

    @Transactional
    public CompanyResponse create(CreateCompanyRequest request) {
        if (companyRepository.existsByCnpj(request.cnpj())) {
            throw duplicateCnpj(request.cnpj());
        }
        Company company = new Company();
        company.setName(request.name().trim());
        company.setCnpj(request.cnpj());
        company.setStatus(CompanyStatus.ACTIVE);
        company.setCreatedAt(Timestamps.now(clock));
        try {
            return CompanyResponse.from(companyRepository.saveAndFlush(company));
        } catch (DataIntegrityViolationException ex) {
            // Two concurrent requests with the same CNPJ: the UNIQUE constraint is the final guard.
            throw duplicateCnpj(request.cnpj());
        }
    }

    private DuplicateResourceException duplicateCnpj(String cnpj) {
        return new DuplicateResourceException("A company with CNPJ " + cnpj + " already exists");
    }
}
