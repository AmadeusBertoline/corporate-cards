package com.corporate_cards.cards.company;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.corporate_cards.cards.support.IntegrationTest;

class CompanyControllerIT extends IntegrationTest {

    @Test
    void create_withValidPayload_returns201ActiveCompany() throws Exception {
        mockMvc.perform(post("/api/v1/companies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Acme Ltda", "cnpj", "12345678000195"))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/v1/companies/")))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.cnpj").value("12345678000195"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    void create_withInvalidCnpj_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/companies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "", "cnpj", "12.345.678/0001-95"))))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", "application/problem+json"))
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields.cnpj").exists())
                .andExpect(jsonPath("$.fields.name").exists())
                .andExpect(jsonPath("$.instance").value("/api/v1/companies"));
    }

    @Test
    void create_withDuplicateCnpj_returns409() throws Exception {
        String body = json(Map.of("name", "Acme Ltda", "cnpj", "12345678000195"));
        mockMvc.perform(post("/api/v1/companies").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/companies").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("DUPLICATE_RESOURCE"));
    }

    @Test
    void create_withMalformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/companies").contentType(MediaType.APPLICATION_JSON).content("{\"name\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"));
    }
}
