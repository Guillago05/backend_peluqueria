package com.guille.peluqueria.catalog.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import com.guille.peluqueria.catalog.domain.HairService;
import com.guille.peluqueria.catalog.domain.HairServiceRepository;
import com.guille.peluqueria.support.AbstractIntegrationTest;

class HairServiceRepositoryIT extends AbstractIntegrationTest {

	private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

	@Autowired
	HairServiceRepository repository;

	@Autowired
	JdbcTemplate jdbc;

	@BeforeEach
	void emptyTable() {
		jdbc.update("delete from catalog.services");
	}

	private HairService service(String name, int minutes, String price, boolean active) {
		return new HairService(UUID.randomUUID(), name, minutes, price == null ? null : new BigDecimal(price), active,
				NOW);
	}

	@Test
	@DisplayName("UC-001: only active services, sorted by name")
	void returnsOnlyActiveServicesSortedByName() {
		repository.save(service("Tinte", 60, "30.00", false));
		repository.save(service("Corte", 30, "15.00", true));
		repository.save(service("Barba", 15, null, true));

		assertThat(repository.findActiveOrderedByName()).extracting(HairService::getName).containsExactly("Barba",
				"Corte");
	}

	@Test
	@DisplayName("RN-027: the price is optional and keeps its two decimals")
	void priceIsOptional() {
		repository.save(service("Sin precio", 15, null, true));
		repository.save(service("Con precio", 30, "22.50", true));

		var found = repository.findActiveOrderedByName();
		assertThat(found).extracting(HairService::getPrice).containsExactly(new BigDecimal("22.50"), null);
	}

	@Test
	@DisplayName("modelo-de-datos 2.2: the database rejects a zero duration")
	void rejectsZeroDuration() {
		assertThatThrownBy(() -> repository.save(service("Mal", 0, null, true)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@DisplayName("The database rejects a negative price")
	void rejectsNegativePrice() {
		assertThatThrownBy(() -> repository.save(service("Mal", 30, "-1.00", true)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@DisplayName("The database rejects a blank name")
	void rejectsBlankName() {
		assertThatThrownBy(() -> repository.save(service("   ", 30, null, true)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

}
