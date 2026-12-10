package com.fp.demo_web_rest.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(ExternalPostNotFoundException.class)
	ProblemDetail handlePostNotFound(ExternalPostNotFoundException exception) {
		return problem(HttpStatus.NOT_FOUND, "External post not found", exception.getMessage());
	}

	@ExceptionHandler(ExternalServiceException.class)
	ProblemDetail handleExternalServiceError(ExternalServiceException exception) {
		return problem(HttpStatus.BAD_GATEWAY, "External service error", exception.getMessage());
	}

	private ProblemDetail problem(HttpStatus status, String title, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		return problem;
	}
}
