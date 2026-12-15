package com.guille.peluqueria.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.lang.ArchRule;

/** Layer rules of arquitectura.md 5.2: api -> application -> domain <- infrastructure. */
final class ArchitectureRules {

	static final String BASE = "com.guille.peluqueria";
	static final String[] MODULES = { BASE + ".appointment..", BASE + ".catalog..", BASE + ".barber..",
			BASE + ".customer..", BASE + ".notification..", BASE + ".security.." };

	static final ArchRule DOMAIN_DOES_NOT_DEPEND_ON_OTHER_LAYERS = noClasses().that().resideInAPackage("..domain..")
			.should().dependOnClassesThat().resideInAnyPackage("..api..", "..application..", "..infrastructure..");

	static final ArchRule DOMAIN_IS_FRAMEWORK_FREE_OF_WEB = noClasses().that().resideInAPackage("..domain..")
			.should().dependOnClassesThat()
			.resideInAnyPackage("org.springframework.web..", "org.springframework.security..");

	static final ArchRule API_DOES_NOT_ACCESS_INFRASTRUCTURE = noClasses().that().resideInAPackage("..api..")
			.should().dependOnClassesThat().resideInAPackage("..infrastructure..");

	static final ArchRule APPLICATION_DOES_NOT_DEPEND_ON_API = noClasses().that().resideInAPackage("..application..")
			.should().dependOnClassesThat().resideInAPackage("..api..");

	static final ArchRule MODULES_DO_NOT_USE_CONFIG = noClasses().that().resideInAnyPackage(MODULES).should()
			.dependOnClassesThat().resideInAPackage(BASE + ".config..");

	static final ArchRule CONFIG_DOES_NOT_USE_MODULES = noClasses().that().resideInAPackage(BASE + ".config..")
			.should().dependOnClassesThat().resideInAnyPackage(MODULES);

	private ArchitectureRules() {
	}

}
