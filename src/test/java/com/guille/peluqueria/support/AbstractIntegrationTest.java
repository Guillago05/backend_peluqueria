package com.guille.peluqueria.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;

/** Base class of the integration tests (*IT): full application against the PostgreSQL container. */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractIntegrationTest {

	@DynamicPropertySource
	static void databaseProperties(DynamicPropertyRegistry registry) {
		TestDatabase.register(registry);
	}

}
