# API Documentation

## Current API status

The production customer API supports registration, retrieval by ID, profile name updates, deletion, and paginated listing. All routes use `/api/v1/customers`. The controller returns DTOs; the JPA entity and its optimistic-lock `version` field are not exposed.

## Customer registration (Group 2, Task 5)

`POST /api/v1/customers` accepts a `CustomerRegistrationRequest`:

```json
{
  "name": "Ada Lovelace",
  "email": "ada@example.com"
}
```

`name` is required, nonblank, and at most 100 characters. `email` is required, nonblank, a valid email address, and at most 254 characters. Success returns HTTP 201 with `CustomerResponse`:

```json
{
  "id": 10,
  "name": "Ada Lovelace",
  "email": "ada@example.com"
}
```

An existing email returns HTTP 409. Bean Validation failures and malformed JSON return HTTP 400.

## Retrieve customer

`GET /api/v1/customers/{customerId}` returns HTTP 200 and a `CustomerResponse` with `id`, `name`, and `email`. A missing customer returns HTTP 404.

## Update customer profile

`PUT /api/v1/customers/{customerId}` updates the name only. The `CustomerProfileUpdateRequest` body is:

```json
{
  "name": "Ada Lovelace Updated"
}
```

The name must be nonblank and at most 100 characters. Success returns HTTP 200 with the updated `CustomerResponse`; the customer ID and email are preserved. A missing customer returns HTTP 404; invalid or malformed request bodies return HTTP 400.

## Delete customer

`DELETE /api/v1/customers/{customerId}` returns HTTP 204 with no response body when deletion succeeds. A missing customer, including a repeated deletion, returns HTTP 404.

## List customers

`GET /api/v1/customers` returns a `CustomerPageResponse`. Query parameters are:

| Parameter | Default | Validation |
| --- | --- | --- |
| `page` | `0` | Zero-based page index; must be zero or greater |
| `size` | `10` | Must be from 1 through 100 |
| `sortBy` | `id` | One of `id`, `name`, or `email` |
| `direction` | `asc` | `asc` or `desc` (case-insensitive) |

Example: `GET /api/v1/customers?page=0&size=10&sortBy=name&direction=asc`.

The response contains customer DTOs and page metadata:

```json
{
  "content": [
    { "id": 10, "name": "Ada Lovelace", "email": "ada@example.com" }
  ],
  "currentPage": 0,
  "pageSize": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

Unsupported sort fields, invalid directions, negative pages, and sizes outside the allowed range return HTTP 400.

## Error responses

Spring MVC exceptions are handled centrally by `GlobalExceptionHandler`:

| Exception | HTTP status | Client message |
| --- | ---: | --- |
| `ResourceNotFoundException` | 404 | The exception's message |
| `BadRequestException` | 400 | The exception's message |
| Validation, malformed JSON, or invalid parameter type | 400 | `Request validation failed.` |
| `ConflictException` | 409 | The exception's message |
| Other `Exception` | 500 | `An unexpected error occurred.` |

The error body uses `ApiErrorResponse`:

```json
{
  "timestamp": "2026-01-01T12:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Customer with id 42 was not found",
  "path": "/api/v1/customers/42"
}
```

The timestamp is an `Instant`; status is numeric, error is the HTTP reason phrase, and path comes from the request URI. Unexpected exception messages and stack traces are not returned to clients.

## Test-only routes

`TestExceptionController` defines routes for not-found, bad-request, conflict, invalid numeric parameter, and unexpected-error cases only in test source. MockMvc uses them to verify handler behavior. They are not production API routes and are not part of the packaged application.
