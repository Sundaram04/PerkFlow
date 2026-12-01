
package com.perkflow.customer.service;

import com.perkflow.customer.dto.CustomerRegistrationRequest;
import com.perkflow.customer.dto.CustomerResponse;
import com.perkflow.customer.entity.Customer;
import com.perkflow.customer.repository.CustomerRepository;
import com.perkflow.exception.ConflictException;
import com.perkflow.exception.ResourceNotFoundException;
import java.sql.SQLException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public CustomerResponse registerCustomer(CustomerRegistrationRequest request) {
        if (customerRepository.existsByEmail(request.email())) {
            throw new ConflictException("A customer with this email already exists.");
        }

        try {
            Customer customer = customerRepository.saveAndFlush(
                    new Customer(request.name(), request.email()));

            return new CustomerResponse(
                    customer.getId(),
                    customer.getName(),
                    customer.getEmail()
            );
        } catch (DataIntegrityViolationException exception) {
            if (hasUniqueViolationSqlState(exception)) {
                throw new ConflictException("A customer with this email already exists.");
            }
            throw exception;
        }
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void renameCustomer(Long customerId, String newName) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer with id " + customerId + " was not found"));

        customer.renameTo(newName);
    }

    private boolean hasUniqueViolationSqlState(Throwable throwable) {
        Throwable cause = throwable;

        while (cause != null) {
            if (cause instanceof SQLException sqlException
                    && "23505".equals(sqlException.getSQLState())) {
                return true;
            }

            cause = cause.getCause();
        }

        return false;
    }
}
