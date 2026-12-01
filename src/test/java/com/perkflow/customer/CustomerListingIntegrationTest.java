package com.perkflow.customer;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.perkflow.customer.entity.Customer;
import com.perkflow.customer.repository.CustomerRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CustomerListingIntegrationTest {

    private static final String CUSTOMERS_PATH = "/api/v1/customers";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void listsCustomersSuccessfully() throws Exception {
        clearCustomers();
        saveCustomers("Adele", "Boris");

        mockMvc.perform(get(CUSTOMERS_PATH).param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Adele"))
                .andExpect(jsonPath("$.content[0].email").isNotEmpty())
                .andExpect(jsonPath("$.content[0].version").doesNotExist());
    }

    @Test
    void returnsEmptyPageWhenThereAreNoCustomers() throws Exception {
        clearCustomers();

        mockMvc.perform(get(CUSTOMERS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void paginatesAcrossMultiplePagesAndReportsMetadata() throws Exception {
        clearCustomers();
        saveCustomers("One", "Two", "Three", "Four", "Five");

        mockMvc.perform(get(CUSTOMERS_PATH).param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.currentPage").value(0))
                .andExpect(jsonPath("$.pageSize").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get(CUSTOMERS_PATH).param("page", "2").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.currentPage").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void sortsByNameAscending() throws Exception {
        clearCustomers();
        saveCustomers("Charlie", "Alpha", "Bravo");

        mockMvc.perform(get(CUSTOMERS_PATH)
                        .param("sortBy", "name")
                        .param("direction", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Alpha"))
                .andExpect(jsonPath("$.content[1].name").value("Bravo"))
                .andExpect(jsonPath("$.content[2].name").value("Charlie"));
    }

    @Test
    void sortsByNameDescending() throws Exception {
        clearCustomers();
        saveCustomers("Charlie", "Alpha", "Bravo");

        mockMvc.perform(get(CUSTOMERS_PATH)
                        .param("sortBy", "name")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Charlie"))
                .andExpect(jsonPath("$.content[1].name").value("Bravo"))
                .andExpect(jsonPath("$.content[2].name").value("Alpha"));
    }

    @Test
    void usesDefaultQueryParameters() throws Exception {
        clearCustomers();
        Customer first = saveCustomer("Zulu");
        Customer second = saveCustomer("Alpha");

        mockMvc.perform(get(CUSTOMERS_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPage").value(0))
                .andExpect(jsonPath("$.pageSize").value(10))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(first.getId()))
                .andExpect(jsonPath("$.content[1].id").value(second.getId()))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void rejectsNegativePage() throws Exception {
        assertBadRequest("page", "-1");
    }

    @Test
    void rejectsPageSizeOutsideAllowedRange() throws Exception {
        assertBadRequest("size", "0");
        assertBadRequest("size", "101");
    }

    @Test
    void rejectsUnsupportedSortField() throws Exception {
        assertBadRequest("sortBy", "version");
    }

    @Test
    void rejectsUnsupportedSortDirection() throws Exception {
        assertBadRequest("direction", "sideways");
    }

    private void assertBadRequest(String parameter, String value) throws Exception {
        mockMvc.perform(get(CUSTOMERS_PATH).param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    private List<Customer> saveCustomers(String... names) {
        return java.util.Arrays.stream(names)
                .map(this::saveCustomer)
                .toList();
    }

    private Customer saveCustomer(String name) {
        return customerRepository.saveAndFlush(new Customer(name, uniqueEmail()));
    }

    private void clearCustomers() {
        customerRepository.deleteAll();
        customerRepository.flush();
        assertTrue(customerRepository.findAll().isEmpty());
    }

    private String uniqueEmail() {
        return "listing-" + UUID.randomUUID() + "@example.com";
    }
}
