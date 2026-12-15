package com.guille.peluqueria.catalog.api;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.guille.peluqueria.catalog.domain.HairService;

/** Public view of a service. The price is left out when there is none (RN-027). */
public record ServiceResponse(UUID id, String name, int durationMinutes,
		@JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal price) {

	static ServiceResponse from(HairService service) {
		return new ServiceResponse(service.getId(), service.getName(), service.getDurationMinutes(),
				service.getPrice());
	}

}
