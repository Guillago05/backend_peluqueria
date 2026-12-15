package com.guille.peluqueria.security.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/** Opens the OpenAPI document and Swagger UI, only with the "dev" profile (RNF-096). */
@Configuration(proxyBeanMethods = false)
@Profile("dev")
class DevDocsSecurityConfig {

	// Order(1) makes this chain be tried before the main one, which denies everything else.
	@Bean
	@Order(1)
	SecurityFilterChain documentationFilterChain(HttpSecurity http) {
		http
				.securityMatcher("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**")
				.csrf(csrf -> csrf.disable())
				.authorizeHttpRequests(requests -> requests.anyRequest().permitAll());
		return http.build();
	}

}
