package com.perkflow.customer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.perkflow.customer.dto.CustomerRegistrationRequest;
import com.perkflow.customer.entity.Customer;
import com.perkflow.customer.repository.CustomerRepository;
import com.perkflow.customer.service.CustomerService;
import com.perkflow.exception.ConflictException;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    private static final String EMAIL = "race@example.com";

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void mapsPostgresUniqueViolationToConflict() {
        when(customerRepository.existsByEmail(EMAIL)).thenReturn(false);
        DataIntegrityViolationException uniqueViolation = integrityViolation("23505");
        when(customerRepository.saveAndFlush(any(Customer.class))).thenThrow(uniqueViolation);

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> customerService.registerCustomer(new CustomerRegistrationRequest("Race Customer", EMAIL)));

        assertEquals("A customer with this email already exists.", exception.getMessage());
        verify(customerRepository).existsByEmail(EMAIL);
        verify(customerRepository).saveAndFlush(any(Customer.class));
    }

    @Test
    void propagatesUnrelatedDatabaseIntegrityViolation() {
        when(customerRepository.existsByEmail(EMAIL)).thenReturn(false);
        DataIntegrityViolationException unrelatedViolation = integrityViolation("23502");
        when(customerRepository.saveAndFlush(any(Customer.class))).thenThrow(unrelatedViolation);

        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> customerService.registerCustomer(new CustomerRegistrationRequest("Race Customer", EMAIL)));

        assertSame(unrelatedViolation, exception);
    }

    private DataIntegrityViolationException integrityViolation(String sqlState) {
        return new DataIntegrityViolationException(
                "Simulated PostgreSQL integrity violation",
                new SQLException("Simulated database error", sqlState));
    }
}
