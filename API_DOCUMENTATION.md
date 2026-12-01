# API Documentation

## Current API status

## Customer registration (Group 2 Task 5; integration cases verified)

`POST /api/v1/customers` accepts JSON with `name` (required, up to 100 characters) and `email` (required, valid email, up to 254 characters). It returns HTTP 201 with a `CustomerResponse` containing `id`, `name`, and `email`; the persistence `version` field is not exposed. Invalid JSON or validation failures map to HTTP 400 using the shared `ApiErrorResponse`; an existing email maps to HTTP 409. The latest full suite passed all eight registration integration tests, including stored-record reload and maximum-length checks. The two `CustomerServiceTest` cases passed for SQLSTATE `23505` mapping and propagation of unrelated `23502` violations.

Customer profile retrieval and update endpoints are not implemented. No request/response contracts for rewards, accounts, transactions, or promotions have been implemented.

## Error responses

Spring MVC exceptions are handled centrally by `GlobalExceptionHandler`:

| Exception | HTTP status | Client message |
| --- | ---: | --- |
| `ResourceNotFoundException` | 404 | The exception's message |
| `BadRequestException` | 400 | The exception's message |
| Validation or malformed JSON | 400 | `Request validation failed.` |
| `ConflictException` | 409 | The exception's message |
| Other `Exception` | 500 | `An unexpected error occurred.` |

The error body uses `ApiErrorResponse`:

```json
{
  "timestamp": "2026-01-01T12:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Reward with id 42 was not found",
  "path": "/api/example"
}
```

The timestamp is an `Instant`; status is numeric, error is the HTTP reason phrase, and path comes from the request URI. The sample message above illustrates the tested error shape, not an implemented production endpoint. Unexpected exception messages and stack traces are not returned to clients.

## Test-only routes

`TestExceptionController` defines `/_test/exceptions/not-found`, `/_test/exceptions/bad-request`, and `/_test/exceptions/unexpected` only in test source. MockMvc uses them to verify handler behavior. They are not production API routes and are not part of the packaged application.
