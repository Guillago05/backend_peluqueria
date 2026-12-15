package com.guille.peluqueria.config;

import java.net.URI;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Generic error translation (RFC 7807 Problem Details). Each module translates its own
 * domain exceptions in its {@code api} layer; this class only covers what is not specific
 * to any module: framework errors (404, 405...) and unexpected failures.
 */
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	static final URI INTERNAL_ERROR = URI.create("urn:peluqueria:problem:internal-error");

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(Exception.class)
	ResponseEntity<ProblemDetail> handleUnexpected(Exception exception) {
		// The message is NOT logged: it could contain personal data (RNF-065). Class name and stack trace only.
		log.error("Unexpected error: {}", exception.getClass().getName(), exception);
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
				"Se ha producido un error inesperado. Inténtalo de nuevo más tarde.");
		problem.setType(INTERNAL_ERROR);
		problem.setTitle("Error interno");
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem);
	}

}
