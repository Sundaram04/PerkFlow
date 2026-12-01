package com.perkflow.customer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class CustomerRetrievalIntegrationTest {

    private static final String CUSTOMER_PATH = "/api/v1/customers/";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void retrievesExistingCustomerById() throws Exception {
        String name = "Retrieval Customer";
        String email = "retrieval-" + UUID.randomUUID() + "@example.com";
        Customer customer = customerRepository.saveAndFlush(new Customer(name, email));

        mockMvc.perform(get(CUSTOMER_PATH + customer.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(customer.getId()))
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.version").doesNotExist());
    }

    @Test
    void returnsNotFoundForNonexistentCustomerId() throws Exception {
        long nonexistentId = Long.MAX_VALUE;

        mockMvc.perform(get(CUSTOMER_PATH + nonexistentId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value(
                        "Customer with id " + nonexistentId + " was not found"))
                .andExpect(jsonPath("$.path").value(CUSTOMER_PATH + nonexistentId));
    }
}
