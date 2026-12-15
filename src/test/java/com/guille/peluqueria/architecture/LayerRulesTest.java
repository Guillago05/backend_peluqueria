package com.guille.peluqueria.architecture;

import com.guille.peluqueria.PeluqueriaApplication;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packagesOf = PeluqueriaApplication.class, importOptions = ImportOption.DoNotIncludeTests.class)
class LayerRulesTest {

	@ArchTest
	static final ArchRule domainDoesNotDependOnOtherLayers = ArchitectureRules.DOMAIN_DOES_NOT_DEPEND_ON_OTHER_LAYERS;

	@ArchTest
	static final ArchRule domainDoesNotUseSpringWebOrSecurity = ArchitectureRules.DOMAIN_IS_FRAMEWORK_FREE_OF_WEB;

	@ArchTest
	static final ArchRule apiDoesNotAccessInfrastructure = ArchitectureRules.API_DOES_NOT_ACCESS_INFRASTRUCTURE;

	@ArchTest
	static final ArchRule applicationDoesNotDependOnApi = ArchitectureRules.APPLICATION_DOES_NOT_DEPEND_ON_API;

	@ArchTest
	static final ArchRule modulesDoNotUseConfig = ArchitectureRules.MODULES_DO_NOT_USE_CONFIG;

	@ArchTest
	static final ArchRule configDoesNotUseModules = ArchitectureRules.CONFIG_DOES_NOT_USE_MODULES;

}
