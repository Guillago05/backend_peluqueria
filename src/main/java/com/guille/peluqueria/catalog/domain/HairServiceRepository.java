package com.guille.peluqueria.catalog.domain;

import java.util.List;

/** What the application layer needs from storage; the implementation lives in infrastructure. */
public interface HairServiceRepository {

	/** Active services sorted by name (UC-001). */
	List<HairService> findActiveOrderedByName();

	HairService save(HairService service);

}
