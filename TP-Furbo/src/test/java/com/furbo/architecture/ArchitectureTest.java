package com.furbo.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

@AnalyzeClasses(packages = "com.furbo", importOptions = ImportOption.DoNotIncludeTests.class)
public class ArchitectureTest {

    /*
     * @ArchTest
     * public static final ArchRule controllers_should_not_depend_on_repositories =
     *         noClasses().that().resideInAPackage("..controller..")
     *                 .should().dependOnClassesThat().resideInAPackage("..repository..");
     */

    @ArchTest
    public static final ArchRule repositories_should_not_depend_on_services_or_controllers =
            noClasses().that().resideInAPackage("..repository..")
                    .should().dependOnClassesThat().resideInAPackage("..service..")
                    .orShould().dependOnClassesThat().resideInAPackage("..controller..");

    @ArchTest
    public static final ArchRule services_should_not_depend_on_controllers =
            noClasses().that().resideInAPackage("..service..")
                    .should().dependOnClassesThat().resideInAPackage("..controller..");

    @ArchTest
    public static final ArchRule model_should_not_depend_on_controller_service_repository =
            noClasses().that().resideInAPackage("..model..")
                    .and().resideOutsideOfPackage("..model.quoteStrategy..")
                    .should().dependOnClassesThat().resideInAPackage("..controller..")
                    .orShould().dependOnClassesThat().resideInAPackage("..service..")
                    .orShould().dependOnClassesThat().resideInAPackage("..repository..");

    @ArchTest
    public static final ArchRule controller_naming_convention =
            classes()
                    .that().resideInAPackage("..controller..")
                    .and().haveSimpleNameNotEndingWith("Test")
                    .and().haveSimpleNameNotContaining("$")
                    .and().haveSimpleNameNotEndingWith("Handler")
                    .and().haveSimpleNameNotEndingWith("Advice")
                    .and().haveSimpleNameNotEndingWith("Request")
                    .and().haveSimpleNameNotEndingWith("DTO")
                    .and().haveSimpleNameNotEndingWith("ResponseDTO")
                    .should().haveSimpleNameEndingWith("Controller");

    @ArchTest
    public static final ArchRule repository_naming_convention =
            classes()
                    .that().resideInAPackage("..repository..")
                    .and().haveSimpleNameNotEndingWith("Specs")
                    .and().areNotInterfaces()
                    .should().haveSimpleNameEndingWith("Repository")
                    .allowEmptyShould(true);

    @ArchTest
    public static final ArchRule service_annotation_convention =
            classes()
                    .that().resideInAPackage("..service..")
                    .and().haveSimpleNameEndingWith("Service")
                    .and().areNotInterfaces()
                    .should().beAnnotatedWith(org.springframework.stereotype.Service.class)
                    .orShould().beAnnotatedWith(org.springframework.stereotype.Component.class);

    @ArchTest
    public static final ArchRule layered_architecture_rule =
            layeredArchitecture()
                    .consideringAllDependencies()
                    .layer("Controller").definedBy("..controller..")
                    .layer("Service").definedBy("..service..")
                    .layer("Repository").definedBy("..repository..")
                    .layer("Config").definedBy("..config..")
                    .layer("Security").definedBy("..security..")
                    .layer("Adapter").definedBy("..adapter..")
                    .layer("Model").definedBy("..model..")
                    .layer("Exceptions").definedBy("..exceptions..")

                    .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
                    .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller", "Config", "Security", "Model")
                    .whereLayer("Repository").mayOnlyBeAccessedByLayers("Controller", "Service", "Config", "Security");
}
