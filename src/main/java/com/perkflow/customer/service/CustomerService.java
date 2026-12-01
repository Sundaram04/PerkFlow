
package com.perkflow.customer.service;

import com.perkflow.customer.dto.CustomerPageResponse;
import com.perkflow.customer.dto.CustomerProfileUpdateRequest;
import com.perkflow.customer.dto.CustomerRegistrationRequest;
import com.perkflow.customer.dto.CustomerResponse;
import com.perkflow.customer.entity.Customer;
import com.perkflow.customer.repository.CustomerRepository;
import com.perkflow.exception.BadRequestException;
import com.perkflow.exception.ConflictException;
import com.perkflow.exception.ResourceNotFoundException;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> SORTABLE_FIELDS = Set.of("id", "name", "email");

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

            return toResponse(customer);
        } catch (DataIntegrityViolationException exception) {
            if (hasUniqueViolationSqlState(exception)) {
                throw new ConflictException("A customer with this email already exists.");
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer with id " + customerId + " was not found"));

        return toResponse(customer);
    }

    @Transactional(readOnly = true)
    public CustomerPageResponse listCustomers(int page, int size, String sortBy, String direction) {
        if (page < 0) {
            throw new BadRequestException("page must be zero or greater.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("size must be between 1 and " + MAX_PAGE_SIZE + ".");
        }
        if (!SORTABLE_FIELDS.contains(sortBy)) {
            throw new BadRequestException("sortBy must be one of: id, name, email.");
        }

        Sort.Direction sortDirection = switch (direction.toLowerCase(Locale.ROOT)) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw new BadRequestException("direction must be 'asc' or 'desc'.");
        };

        Page<Customer> customerPage = customerRepository.findAll(
                PageRequest.of(page, size, Sort.by(sortDirection, sortBy)));

        return new CustomerPageResponse(
                customerPage.getContent().stream()
                        .map(this::toResponse)
                        .toList(),
                customerPage.getNumber(),
                customerPage.getSize(),
                customerPage.getTotalElements(),
                customerPage.getTotalPages(),
                customerPage.isFirst(),
                customerPage.isLast());
    }

    @Transactional
    public CustomerResponse renameCustomer(Long customerId, String newName) {
        return renameCustomerInTransaction(customerId, newName);
    }

    @Transactional
    public CustomerResponse updateCustomerProfile(
            Long customerId,
            CustomerProfileUpdateRequest request) {
        return renameCustomerInTransaction(customerId, request.name());
    }

    @Transactional
    public void deleteCustomer(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer with id " + customerId + " was not found"));

        customerRepository.delete(customer);
    }

    private CustomerResponse renameCustomerInTransaction(Long customerId, String newName) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer with id " + customerId + " was not found"));

        customer.renameTo(newName);
        return toResponse(customer);
    }

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getName(), customer.getEmail());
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