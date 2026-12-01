package com.perkflow.exception;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestExceptionController {

    static final String NOT_FOUND_PATH = "/_test/exceptions/not-found";
    static final String BAD_REQUEST_PATH = "/_test/exceptions/bad-request";
    static final String CONFLICT_PATH = "/_test/exceptions/conflict";
    static final String UNEXPECTED_ERROR_PATH = "/_test/exceptions/unexpected";
    static final String INVALID_PARAMETER_PATH = "/_test/exceptions/invalid-parameter";

    @GetMapping(NOT_FOUND_PATH)
    public void notFound() {
        throw new ResourceNotFoundException("Reward with id 42 was not found");
    }

    @GetMapping(BAD_REQUEST_PATH)
    public void badRequest() {
        throw new BadRequestException("The amount must be greater than zero");
    }

    @GetMapping(CONFLICT_PATH)
    public void conflict() {
        throw new ConflictException("A customer with this email already exists.");
    }

    @GetMapping(INVALID_PARAMETER_PATH)
    public void invalidParameter(@RequestParam int page) {
        // Spring rejects non-numeric values before invoking this method.
    }

    @GetMapping(UNEXPECTED_ERROR_PATH)
    public void unexpected() {
        throw new IllegalStateException("Database password must never appear in a response");
    }
}
