package com.guille.peluqueria.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

import com.guille.peluqueria.PeluqueriaApplication;
import com.tngtech.archunit.core.domain.JavaClass;

/** RNF-041: module boundaries and allowed dependencies are checked by Spring Modulith. */
class ModularityTest {

	// "config" is a shared technical package, not a module (arquitectura.md), so it is ignored here.
	private static final ApplicationModules MODULES = ApplicationModules.of(PeluqueriaApplication.class,
			JavaClass.Predicates.resideInAPackage("..peluqueria.config.."));

	@Test
	@DisplayName("The six business modules are detected and config is not one of them")
	void detectsTheSixModules() {
		List<String> names = MODULES.stream().map(ApplicationModule::getIdentifier).map(Object::toString).toList();
		assertThat(names).containsExactlyInAnyOrder("appointment", "catalog", "barber", "customer", "notification",
				"security");
	}

	@Test
	@DisplayName("No forbidden dependencies, no cycles, no use of internal packages")
	void modulesRespectTheirBoundaries() {
		MODULES.verify();
	}

}
