package com.perkflow.customer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.perkflow.customer.entity.Customer;
import com.perkflow.customer.repository.CustomerRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CustomerProfileUpdateIntegrationTest {

    private static final String CUSTOMER_PATH = "/api/v1/customers/";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void updatesNameAndPreservesCustomerIdAndEmail() throws Exception {
        String originalEmail = "profile-update-" + UUID.randomUUID() + "@example.com";
        Customer customer = customerRepository.saveAndFlush(new Customer("Original Name", originalEmail));
        Long customerId = customer.getId();
        String updatedName = "Rahul Sharma Updated";

        mockMvc.perform(put(CUSTOMER_PATH + customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + updatedName + "\"}"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(customerId))
                .andExpect(jsonPath("$.name").value(updatedName))
                .andExpect(jsonPath("$.email").value(originalEmail))
                .andExpect(jsonPath("$.version").doesNotExist());

        entityManager.flush();
        entityManager.clear();
        Customer persisted = customerRepository.findById(customerId).orElseThrow();
        assertEquals(updatedName, persisted.getName());
        assertEquals(originalEmail, persisted.getEmail());
        assertEquals(customerId, persisted.getId());
    }

    @Test
    void returnsNotFoundWhenUpdatingNonexistentCustomer() throws Exception {
        long nonexistentId = Long.MAX_VALUE;

        mockMvc.perform(put(CUSTOMER_PATH + nonexistentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated Name\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void rejectsBlankName() throws Exception {
        assertBadRequest("{\"name\":\"   \"}");
    }

    @Test
    void rejectsNameLongerThanEntityColumnLimit() throws Exception {
        assertBadRequest("{\"name\":\"" + "n".repeat(101) + "\"}");
    }

    @Test
    void rejectsMissingRequestBody() throws Exception {
        mockMvc.perform(put(CUSTOMER_PATH + "1").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        assertBadRequest("{\"name\":");
    }

    private void assertBadRequest(String body) throws Exception {
        mockMvc.perform(put(CUSTOMER_PATH + "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }
}
