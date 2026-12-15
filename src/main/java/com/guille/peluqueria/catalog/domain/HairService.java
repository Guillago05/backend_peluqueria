package com.guille.peluqueria.catalog.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * A service the barbershop offers (cut, beard trim...). Maps the table catalog.services.
 * Named HairService so it is not confused with Spring's {@code @Service} stereotype.
 */
@Entity
@Table(schema = "catalog", name = "services")
public class HairService {

	@Id
	private UUID id;

	@Column(nullable = false)
	private String name;

	@Column(name = "duration_minutes", nullable = false)
	private int durationMinutes;

	/** Optional (RN-027). */
	@Column(precision = 10, scale = 2)
	private BigDecimal price;

	@Column(nullable = false)
	private boolean active;

	/** Optimistic locking: Hibernate increments it on every update and rejects stale writes. */
	@Version
	private Long version;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	/** Required by JPA, which builds entities through reflection. */
	protected HairService() {
	}

	public HairService(UUID id, String name, int durationMinutes, BigDecimal price, boolean active, Instant now) {
		this.id = id;
		this.name = name;
		this.durationMinutes = durationMinutes;
		this.price = price;
		this.active = active;
		this.createdAt = now;
		this.updatedAt = now;
	}

	public UUID getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public int getDurationMinutes() {
		return durationMinutes;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public boolean isActive() {
		return active;
	}

}
