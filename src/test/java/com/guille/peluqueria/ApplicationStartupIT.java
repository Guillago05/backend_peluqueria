package com.guille.peluqueria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import com.guille.peluqueria.support.AbstractIntegrationTest;

class ApplicationStartupIT extends AbstractIntegrationTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	Clock clock;

	@Test
	@DisplayName("RNF-067: the health endpoint is public and reports UP")
	void healthEndpointIsPublicAndUp() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));
	}

	@Test
	@DisplayName("Everything except the health endpoint is private by default")
	void everythingElseIsDeniedWithoutAuthentication() throws Exception {
		mockMvc.perform(get("/api/v1/services")).andExpect(status().isForbidden());
		mockMvc.perform(get("/actuator/env")).andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("RNF-034: the injected clock works in UTC")
	void clockIsInUtc() {
		assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
	}

}
