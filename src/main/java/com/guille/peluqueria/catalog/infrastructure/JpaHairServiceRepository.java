package com.guille.peluqueria.catalog.infrastructure;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.guille.peluqueria.catalog.domain.HairService;
import com.guille.peluqueria.catalog.domain.HairServiceRepository;

/** Adapter: the domain interface implemented with Spring Data JPA. */
@Repository
class JpaHairServiceRepository implements HairServiceRepository {

	private final SpringDataHairServiceRepository repository;

	JpaHairServiceRepository(SpringDataHairServiceRepository repository) {
		this.repository = repository;
	}

	@Override
	public List<HairService> findActiveOrderedByName() {
		return repository.findByActiveTrueOrderByNameAsc();
	}

	@Override
	public HairService save(HairService service) {
		return repository.save(service);
	}

}
