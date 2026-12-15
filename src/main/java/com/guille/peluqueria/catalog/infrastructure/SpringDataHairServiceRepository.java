package com.guille.peluqueria.catalog.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.guille.peluqueria.catalog.domain.HairService;

/**
 * Spring Data generates the implementation at startup: the method name is parsed into the query
 * "where active = true order by name asc".
 */
interface SpringDataHairServiceRepository extends JpaRepository<HairService, UUID> {

	List<HairService> findByActiveTrueOrderByNameAsc();

}
