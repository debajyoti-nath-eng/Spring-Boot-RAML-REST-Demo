package com.example.employee.exception;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every error into an RFC 9457 {@link ProblemDetail} ({@code application/problem+json}), the RAML
 * type {@code Problem}. Spring MVC's own exceptions (bad JSON, wrong method, unsupported media type...) are
 * already handled by {@link ResponseEntityExceptionHandler}; this class adds the application exceptions and a
 * field-to-message {@code errors} map for validation failures.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String TYPE_BASE = "https://example.com/problems/";

    @ExceptionHandler(EmployeeNotFoundException.class)
    ProblemDetail handleNotFound(EmployeeNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Employee not found", ex.getMessage(), "not-found");
    }

    @ExceptionHandler(DuplicateEmailException.class)
    ProblemDetail handleDuplicate(DuplicateEmailException ex) {
        return problem(HttpStatus.CONFLICT, "Duplicate e-mail", ex.getMessage(), "duplicate-email");
    }

    @ExceptionHandler(PreconditionFailedException.class)
    ProblemDetail handlePrecondition(PreconditionFailedException ex) {
        return problem(HttpStatus.PRECONDITION_FAILED, "Precondition failed", ex.getMessage(), "precondition");
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail handleOptimisticLock(ObjectOptimisticLockingFailureException ex) {
        return problem(HttpStatus.CONFLICT, "Concurrent update",
                "The employee was changed by another request; read it again and retry", "concurrent-update");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleIntegrity(DataIntegrityViolationException ex) {
        return problem(HttpStatus.CONFLICT, "Data conflict", "The request conflicts with existing data",
                "data-conflict");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail handleIllegalArgument(IllegalArgumentException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Bad request", ex.getMessage(), "bad-request");
    }

    /** Invalid request body (@Valid @RequestBody): 400 with one message per field. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(fe -> errors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "Validation failed",
                "The request body has invalid fields", "validation");
        body.setProperty("errors", errors);
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    /**
     * Invalid path variable, query parameter, header or body when the method uses Spring MVC method
     * validation: 400 with one message per parameter or body field.
     */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(r -> {
            if (r instanceof ParameterErrors body) {
                // @Valid @RequestBody on a method that also has constrained parameters: report its fields
                body.getFieldErrors().forEach(fe -> errors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
            } else {
                errors.putIfAbsent(r.getMethodParameter().getParameterName(),
                        r.getResolvableErrors().get(0).getDefaultMessage());
            }
        });
        ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "Validation failed",
                "The request has invalid parameters", "validation");
        body.setProperty("errors", errors);
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    private static ProblemDetail problem(HttpStatus status, String title, @Nullable String detail, String type) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(title);
        pd.setType(URI.create(TYPE_BASE + type));
        return pd;
    }
}
