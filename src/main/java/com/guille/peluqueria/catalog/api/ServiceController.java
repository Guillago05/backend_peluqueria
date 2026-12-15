package com.guille.peluqueria.catalog.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.guille.peluqueria.catalog.application.ListActiveServices;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/services")
@Tag(name = "Catalog")
class ServiceController {

	private final ListActiveServices listActiveServices;

	ServiceController(ListActiveServices listActiveServices) {
		this.listActiveServices = listActiveServices;
	}

	@GetMapping
	@Operation(summary = "Active services", description = "Public. Empty list when there are none.")
	List<ServiceResponse> list() {
		return listActiveServices.execute().stream().map(ServiceResponse::from).toList();
	}

}
