package com.guille.peluqueria.security.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Phase 1 HTTP security: everything is private except the health check. Phase 3 replaces
 * this with JWT authentication and the public endpoints of docs/04-api/diseno-api.md.
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) {
		http
				// No CSRF protection: the API uses "Authorization: Bearer" and a SameSite=Strict cookie (seguridad.md).
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(requests -> requests
						.requestMatchers("/actuator/health").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/services").permitAll()
						.anyRequest().denyAll());
		return http.build();
	}

	/**
	 * There are no accounts yet. Declaring this bean stops Spring Boot from creating a default
	 * user with a random password printed in the log.
	 */
	@Bean
	UserDetailsService userDetailsService() {
		return username -> {
			throw new UsernameNotFoundException("No accounts exist yet");
		};
	}

}
