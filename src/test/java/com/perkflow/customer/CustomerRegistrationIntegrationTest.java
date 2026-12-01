package com.perkflow.customer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perkflow.customer.dto.CustomerResponse;
import com.perkflow.customer.entity.Customer;
import com.perkflow.customer.repository.CustomerRepository;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CustomerRegistrationIntegrationTest {

    private static final String REGISTRATION_PATH = "/api/v1/customers";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void registersCustomerAndReturnsCreatedResponse() throws Exception {
        String email = uniqueEmail();

        MvcResult result = mockMvc.perform(post(REGISTRATION_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ada Lovelace\",\"email\":\"" + email + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Ada Lovelace"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.version").doesNotExist())
                .andReturn();

        CustomerResponse response = objectMapper.readValue(
                result.getResponse().getContentAsString(), CustomerResponse.class);
        entityManager.clear();
        Customer persisted = customerRepository.findByEmail(email).orElseThrow();

        assertEquals(response.id(), persisted.getId());
        assertEquals("Ada Lovelace", persisted.getName());
        assertEquals(email, persisted.getEmail());
        assertTrue(customerRepository.existsByEmail(email));
    }

    @Test
    void rejectsBlankNameWithStandardBadRequestResponse() throws Exception {
        assertBadRequest("{\"name\":\"   \",\"email\":\"valid@example.com\"}");
    }

    @Test
    void rejectsMalformedEmailWithStandardBadRequestResponse() throws Exception {
        assertBadRequest("{\"name\":\"Ada Lovelace\",\"email\":\"not-an-email\"}");
    }

    @Test
    void rejectsNameLongerThanConfiguredMaximum() throws Exception {
        assertBadRequest("{\"name\":\"" + "n".repeat(101)
                + "\",\"email\":\"valid@example.com\"}");
    }

    @Test
    void rejectsEmailLongerThanConfiguredMaximum() throws Exception {
        String email = "a".repeat(63) + "@"
                + "b".repeat(63) + "."
                + "c".repeat(63) + "."
                + "d".repeat(63);

        assertEquals(255, email.length());
        assertBadRequest("{\"name\":\"Ada Lovelace\",\"email\":\"" + email + "\"}");
    }

    @Test
    void rejectsMissingRequiredFieldsWithStandardBadRequestResponse() throws Exception {
        assertBadRequest("{}");
    }

    @Test
    void rejectsMalformedJsonWithStandardBadRequestResponse() throws Exception {
        assertBadRequest("{\"name\":");
    }

    @Test
    void rejectsDuplicateEmailWithConflictResponse() throws Exception {
        String email = uniqueEmail();
        customerRepository.saveAndFlush(new Customer("Existing Customer", email));

        mockMvc.perform(post(REGISTRATION_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Another Customer\",\"email\":\"" + email + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("A customer with this email already exists."))
                .andExpect(jsonPath("$.path").value(REGISTRATION_PATH));
    }

    private void assertBadRequest(String requestBody) throws Exception {
        mockMvc.perform(post(REGISTRATION_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Request validation failed."))
                .andExpect(jsonPath("$.path").value(REGISTRATION_PATH));
    }

    private String uniqueEmail() {
        return "registration-" + UUID.randomUUID() + "@example.com";
    }
}
