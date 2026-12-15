package com.guille.peluqueria.architecture;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;

/**
 * While the application has no layer classes yet, the real rules pass trivially. This test runs
 * them against deliberately wrong fixture classes to prove each one really fails.
 */
class RulesHaveTeethTest {

	private static JavaClasses fixtures;

	@BeforeAll
	static void importFixtures() {
		fixtures = new ClassFileImporter().importPackages("fixtures.layers");
	}

	private static void assertViolated(ArchRule rule) {
		assertThatThrownBy(() -> rule.check(fixtures)).isInstanceOf(AssertionError.class);
	}

	@Test
	@DisplayName("domain -> other layers is detected")
	void domainToOtherLayers() {
		assertViolated(ArchitectureRules.DOMAIN_DOES_NOT_DEPEND_ON_OTHER_LAYERS);
	}

	@Test
	@DisplayName("domain -> Spring Web is detected")
	void domainToSpringWeb() {
		assertViolated(ArchitectureRules.DOMAIN_IS_FRAMEWORK_FREE_OF_WEB);
	}

	@Test
	@DisplayName("api -> infrastructure is detected")
	void apiToInfrastructure() {
		assertViolated(ArchitectureRules.API_DOES_NOT_ACCESS_INFRASTRUCTURE);
	}

	@Test
	@DisplayName("application -> api is detected")
	void applicationToApi() {
		assertViolated(ArchitectureRules.APPLICATION_DOES_NOT_DEPEND_ON_API);
	}

}
