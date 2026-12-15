package com.example.assignment.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.URI;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    public ProblemDetail onUserNotFound(UserNotFoundException ex, HttpServletRequest request) {
        String requestUri = StringUtils.defaultIfBlank(request.getRequestURI(), "/");
        log.warn("event=user_not_found status={} userId={} uri={}",
                HttpStatus.NOT_FOUND.value(), ex.getUserId(), requestUri);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                StringUtils.defaultIfBlank(ex.getMessage(), "User not found")
        );
        problem.setTitle("Resource Not Found");
        problem.setType(URI.create("urn:problem:assignment:user-not-found"));
        problem.setInstance(URI.create(requestUri));
        problem.setProperty("timestamp", Instant.now());
        problem.setProperty("userId", ex.getUserId());
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail onValidationFailure(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String requestUri = StringUtils.defaultIfBlank(request.getRequestURI(), "/");
        Map<String, String> validationErrors = new LinkedHashMap<>();
        List<FieldError> sortedErrors = ex.getBindingResult().getFieldErrors().stream()
                .sorted(Comparator.comparingInt(err -> "NotBlank".equals(err.getCode()) ? 0 : 1))
                .toList();
        for (FieldError err : sortedErrors) {
            validationErrors.putIfAbsent(
                    err.getField(),
                    StringUtils.defaultIfBlank(err.getDefaultMessage(), "Invalid value")
            );
        }
        log.warn("event=validation_failed status={} uri={} invalidFields={}",
                HttpStatus.BAD_REQUEST.value(), requestUri, validationErrors.keySet());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "One or more request fields failed validation"
        );
        problem.setTitle("Validation Failed");
        problem.setType(URI.create("urn:problem:assignment:validation-error"));
        problem.setInstance(URI.create(requestUri));
        problem.setProperty("timestamp", Instant.now());
        problem.setProperty("validationErrors", validationErrors);
        return problem;
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
    public ProblemDetail onMalformedRequest(Exception ex, HttpServletRequest request) {
        String requestUri = StringUtils.defaultIfBlank(request.getRequestURI(), "/");
        log.warn("event=malformed_request status={} uri={} reason={}",
                HttpStatus.BAD_REQUEST.value(), requestUri, ex.getClass().getSimpleName());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Request payload or path parameter is malformed"
        );
        problem.setTitle("Bad Request");
        problem.setType(URI.create("urn:problem:assignment:bad-request"));
        problem.setInstance(URI.create(requestUri));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ProblemDetail onNoResourceFound(NoResourceFoundException ex, HttpServletRequest request) {
        String requestUri = StringUtils.defaultIfBlank(request.getRequestURI(), "/");
        log.warn("event=resource_not_found status={} uri={}",
                HttpStatus.NOT_FOUND.value(), requestUri);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                "The requested resource was not found"
        );
        problem.setTitle("Not Found");
        problem.setType(URI.create("urn:problem:assignment:not-found"));
        problem.setInstance(URI.create(requestUri));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    @ExceptionHandler(UserStoreCapacityExceededException.class)
    public ProblemDetail onCapacityExceeded(UserStoreCapacityExceededException ex, HttpServletRequest request) {
        String requestUri = StringUtils.defaultIfBlank(request.getRequestURI(), "/");
        log.warn("event=user_store_capacity_exceeded status={} maxCapacity={} uri={}",
                HttpStatus.INSUFFICIENT_STORAGE.value(), ex.getMaxCapacity(), requestUri);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INSUFFICIENT_STORAGE,
                StringUtils.defaultIfBlank(ex.getMessage(), "User store capacity exceeded")
        );
        problem.setTitle("Insufficient Storage");
        problem.setType(URI.create("urn:problem:assignment:capacity-exceeded"));
        problem.setInstance(URI.create(requestUri));
        problem.setProperty("timestamp", Instant.now());
        problem.setProperty("maxCapacity", ex.getMaxCapacity());
        return problem;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail onUnhandledException(Exception ex, HttpServletRequest request) {
        String requestUri = StringUtils.defaultIfBlank(request.getRequestURI(), "/");
        log.error("event=unhandled_exception status={} method={} uri={}",
                HttpStatus.INTERNAL_SERVER_ERROR.value(), request.getMethod(), requestUri, ex);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected internal error occurred"
        );
        problem.setTitle("Internal Server Error");
        problem.setType(URI.create("urn:problem:assignment:internal-error"));
        problem.setInstance(URI.create(requestUri));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }
}
