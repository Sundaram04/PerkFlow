package com.perkflow.customer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.perkflow.customer.entity.Customer;
import com.perkflow.customer.repository.CustomerRepository;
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
class CustomerDeletionIntegrationTest {

    private static final String CUSTOMER_PATH = "/api/v1/customers/";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void deletesExistingCustomerAndReturnsNoContentWithoutBody() throws Exception {
        Customer customer = customerRepository.saveAndFlush(new Customer(
                "Deletion Customer", "deletion-" + UUID.randomUUID() + "@example.com"));
        Long customerId = customer.getId();

        mockMvc.perform(delete(CUSTOMER_PATH + customerId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        customerRepository.flush();
        assertFalse(customerRepository.existsById(customerId));
    }

    @Test
    void returnsNotFoundWhenDeletingNonexistentCustomer() throws Exception {
        long nonexistentId = Long.MAX_VALUE;

        mockMvc.perform(delete(CUSTOMER_PATH + nonexistentId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void returnsNotFoundWhenDeletingTheSameCustomerTwice() throws Exception {
        Customer customer = customerRepository.saveAndFlush(new Customer(
                "Repeated Deletion Customer", "repeated-deletion-" + UUID.randomUUID() + "@example.com"));
        String customerPath = CUSTOMER_PATH + customer.getId();

        mockMvc.perform(delete(customerPath))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        mockMvc.perform(delete(customerPath))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
