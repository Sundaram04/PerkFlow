package com.perkflow.exception;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = TestExceptionController.class)
@Import(GlobalExceptionHandler.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void resourceNotFoundReturnsConsistent404Response() throws Exception {
        assertErrorResponse(
                TestExceptionController.NOT_FOUND_PATH,
                HttpStatus.NOT_FOUND,
                "Not Found",
                "Reward with id 42 was not found");
    }

    @Test
    void badRequestReturnsConsistent400Response() throws Exception {
        assertErrorResponse(
                TestExceptionController.BAD_REQUEST_PATH,
                HttpStatus.BAD_REQUEST,
                "Bad Request",
                "The amount must be greater than zero");
    }

    @Test
    void conflictReturnsConsistent409Response() throws Exception {
        assertErrorResponse(
                TestExceptionController.CONFLICT_PATH,
                HttpStatus.CONFLICT,
                "Conflict",
                "A customer with this email already exists.");
    }

    @Test
    void invalidNumericParameterReturnsConsistent400Response() throws Exception {
        mockMvc.perform(get(TestExceptionController.INVALID_PARAMETER_PATH).param("page", "not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Request validation failed."))
                .andExpect(jsonPath("$.path").value(TestExceptionController.INVALID_PARAMETER_PATH));
    }

    @Test
    void unexpectedExceptionReturnsSafe500Response() throws Exception {
        MvcResult result = mockMvc.perform(get(TestExceptionController.UNEXPECTED_ERROR_PATH))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred."))
                .andExpect(jsonPath("$.path").value(TestExceptionController.UNEXPECTED_ERROR_PATH))
                .andReturn();

        assertFalse(result.getResponse().getContentAsString().contains("Database password"));
    }

    private void assertErrorResponse(
            String path,
            HttpStatus expectedStatus,
            String expectedError,
            String expectedMessage) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().is(expectedStatus.value()))
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(expectedStatus.value()))
                .andExpect(jsonPath("$.error").value(expectedError))
                .andExpect(jsonPath("$.message").value(expectedMessage))
                .andExpect(jsonPath("$.path").value(path));
    }
}
