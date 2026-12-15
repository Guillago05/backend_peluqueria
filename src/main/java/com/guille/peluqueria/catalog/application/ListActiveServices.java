package com.guille.peluqueria.catalog.application;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.guille.peluqueria.catalog.domain.HairService;
import com.guille.peluqueria.catalog.domain.HairServiceRepository;

/** UC-001: the catalog shown to customers. Transactions live in this layer only. */
@Service
public class ListActiveServices {

	private final HairServiceRepository services;

	ListActiveServices(HairServiceRepository services) {
		this.services = services;
	}

	@Transactional(readOnly = true)
	public List<HairService> execute() {
		return services.findActiveOrderedByName();
	}

}
