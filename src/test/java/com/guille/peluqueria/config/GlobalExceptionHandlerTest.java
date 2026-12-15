package com.guille.peluqueria.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

class GlobalExceptionHandlerTest {

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

	@Test
	@DisplayName("RNF-025/054: an unexpected error is a 500 Problem Detail that leaks nothing")
	void unexpectedErrorHidesDetails() {
		var response = handler.handleUnexpected(new IllegalStateException("secret internal detail"));

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
		ProblemDetail body = response.getBody();
		assertThat(body).isNotNull();
		assertThat(body.getType()).isEqualTo(GlobalExceptionHandler.INTERNAL_ERROR);
		assertThat(body.getDetail()).doesNotContain("secret").doesNotContain("IllegalStateException");
		assertThat(body.getTitle()).doesNotContain("secret");
	}

}
