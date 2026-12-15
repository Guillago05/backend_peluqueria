package com.guille.peluqueria.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Application clock. Modules receive it by type (constructor injection) and never call
 * {@code Instant.now()} directly, so tests can replace it with a fixed clock.
 */
@Configuration(proxyBeanMethods = false)
class ClockConfig {

	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}

}
