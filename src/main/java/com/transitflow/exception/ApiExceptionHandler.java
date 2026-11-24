package com.transitflow.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

/**
 * Handles exceptions thrown by REST API Controllers and formats them as RFC 9457 ProblemDetail JSON.
 */
@RestControllerAdvice(basePackages = "com.transitflow.api")
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        log.warn("API Not Found: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        pd.setTitle("Resource Not Found");
        pd.setType(URI.create("https://transitflow.dev/errors/not-found"));
        return pd;
    }

    @ExceptionHandler(AccessDeniedToResourceException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedToResourceException ex) {
        log.warn("API Forbidden: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        pd.setTitle("Access Denied");
        pd.setType(URI.create("https://transitflow.dev/errors/forbidden"));
        return pd;
    }

    @ExceptionHandler({ValidationException.class, BusinessRuleException.class})
    public ProblemDetail handleValidationAndBusinessRule(TransitFlowException ex) {
        log.warn("API Bad Request: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        pd.setTitle("Bad Request / Rule Violation");
        pd.setType(URI.create("https://transitflow.dev/errors/bad-request"));
        return pd;
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException ex) {
        log.warn("API Conflict: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        pd.setTitle("Conflict");
        pd.setType(URI.create("https://transitflow.dev/errors/conflict"));
        return pd;
    }

    @ExceptionHandler(PaymentException.class)
    public ProblemDetail handlePaymentException(PaymentException ex) {
        log.error("API Payment Error: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
        pd.setTitle("Payment Error");
        pd.setType(URI.create("https://transitflow.dev/errors/payment-error"));
        return pd;
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ProblemDetail handleSpringSecurityAccessDenied(org.springframework.security.access.AccessDeniedException ex) {
        log.warn("API Access Denied: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        pd.setTitle("Forbidden");
        pd.setType(URI.create("https://transitflow.dev/errors/forbidden"));
        return pd;
    }

    @ExceptionHandler({org.springframework.web.bind.MethodArgumentNotValidException.class, IllegalArgumentException.class})
    public ProblemDetail handleValidationAndIllegalArgument(Exception ex) {
        log.warn("API Validation Error: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        pd.setTitle("Validation Failed");
        pd.setType(URI.create("https://transitflow.dev/errors/bad-request"));
        return pd;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGenericException(Exception ex) {
        log.error("API Unhandled Error: ", ex);
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
        pd.setTitle("Internal Server Error");
        pd.setType(URI.create("https://transitflow.dev/errors/internal-error"));
        return pd;
    }
}
