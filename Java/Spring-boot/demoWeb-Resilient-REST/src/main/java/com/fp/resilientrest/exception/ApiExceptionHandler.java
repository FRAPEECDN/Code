package com.fp.resilientrest.exception;

import java.net.URI;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.fp.resilientrest.resilience.CircuitBreakerOpenException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ProductNotFoundException.class)
    ProblemDetail handleNotFound(ProductNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Product not found", exception.getMessage());
    }

    @ExceptionHandler(CircuitBreakerOpenException.class)
    ProblemDetail handleCircuitOpen(CircuitBreakerOpenException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Upstream circuit open", exception.getMessage());
    }

    @ExceptionHandler(UpstreamFailureException.class)
    ProblemDetail handleUpstreamFailure(UpstreamFailureException exception) {
        HttpStatus status = exception.isTimedOut() ? HttpStatus.GATEWAY_TIMEOUT : HttpStatus.BAD_GATEWAY;
        ProblemDetail problem = problem(status, "Upstream request failed", exception.getMessage());
        problem.setProperty("retryable", exception.isRetryable());
        return problem;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail handleInvalidScenario(IllegalArgumentException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid request", exception.getMessage());
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(URI.create("about:blank"));
        return problem;
    }
}
