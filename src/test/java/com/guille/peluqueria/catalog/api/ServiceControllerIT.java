package com.guille.peluqueria.catalog.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.guille.peluqueria.catalog.domain.HairService;
import com.guille.peluqueria.catalog.domain.HairServiceRepository;
import com.guille.peluqueria.support.AbstractIntegrationTest;

class ServiceControllerIT extends AbstractIntegrationTest {

	private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

	@Autowired
	MockMvc mockMvc;

	@Autowired
	HairServiceRepository repository;

	@Autowired
	JdbcTemplate jdbc;

	@BeforeEach
	void emptyTable() {
		jdbc.update("delete from catalog.services");
	}

	@Test
	@DisplayName("UC-001 alternative: no active services gives an empty list")
	void emptyCatalogIsAnEmptyList() throws Exception {
		mockMvc.perform(get("/api/v1/services"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(content().json("[]", true));
	}

	@Test
	@DisplayName("UC-001: public, active services only, price shown only when it exists, no internal fields")
	void listsActiveServicesWithoutAuthentication() throws Exception {
		UUID cutId = UUID.randomUUID();
		repository.save(new HairService(cutId, "Corte", 30, new BigDecimal("15.00"), true, NOW));
		repository.save(new HairService(UUID.randomUUID(), "Barba", 15, null, true, NOW));
		repository.save(new HairService(UUID.randomUUID(), "Tinte", 60, new BigDecimal("30.00"), false, NOW));

		mockMvc.perform(get("/api/v1/services"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].name").value("Barba"))
				.andExpect(jsonPath("$[0].durationMinutes").value(15))
				.andExpect(jsonPath("$[0].price").doesNotExist())
				.andExpect(jsonPath("$[1].id").value(cutId.toString()))
				.andExpect(jsonPath("$[1].name").value("Corte"))
				.andExpect(jsonPath("$[1].price").value(15.00))
				.andExpect(jsonPath("$[1].version").doesNotExist())
				.andExpect(jsonPath("$[1].active").doesNotExist());
	}

	@Test
	@DisplayName("Writing to the public catalog is not allowed")
	void publicCatalogIsReadOnly() throws Exception {
		mockMvc.perform(post("/api/v1/services")).andExpect(status().isForbidden());
	}

}
