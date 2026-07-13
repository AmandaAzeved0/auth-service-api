package com.amanda.authservice;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Fronteiras da arquitetura hexagonal (fonte: openspec/config.yaml).
 * Fronteira pragmática: o domínio não depende de infra pesada (web, JPA, Spring Data,
 * persistência, adapters, application), mas tolera anotações de DI (@Service/@Value).
 */
@AnalyzeClasses(
        packages = "com.amanda.authservice",
        importOptions = ImportOption.DoNotIncludeTests.class
)
class ArchitectureTest {

    // --- Fronteiras de dependência ---

    @ArchTest
    static final ArchRule dominioNaoDependeDeInfraPesada = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..adapter..",
                    "..application..",
                    "jakarta.persistence..",
                    "org.hibernate..",
                    "org.springframework.web..",
                    "org.springframework.data..",
                    "org.springframework.http.."
            )
            .because("o domínio deve ser livre de infra pesada; anotações de DI do Spring são toleradas");

    @ArchTest
    static final ArchRule applicationNaoDependeDeAdapter = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAPackage("..adapter..");

    // --- Nomenclatura: sufixos de papel (task 2.3) ---

    // Aplicam-se apenas a tipos top-level; tipos aninhados (ex.: AuthResult dentro de
    // AuthenticateUserUseCase) são DTOs de resultado e não seguem o sufixo do pacote.

    @ArchTest
    static final ArchRule useCasesTerminamEmUseCase = classes()
            .that().resideInAPackage("..domain.port.in..").and().areTopLevelClasses()
            .should().haveSimpleNameEndingWith("UseCase");

    @ArchTest
    static final ArchRule portsOutTerminamEmPort = classes()
            .that().resideInAPackage("..domain.port.out..").and().areTopLevelClasses()
            .should().haveSimpleNameEndingWith("Port");

    @ArchTest
    static final ArchRule servicosDeDominioTerminamEmService = classes()
            .that().resideInAPackage("..domain.service..").and().areTopLevelClasses()
            .should().haveSimpleNameEndingWith("Service");

    @ArchTest
    static final ArchRule entitiesTerminamEmEntity = classes()
            .that().resideInAPackage("..adapter.out.persistence.entity..").and().areTopLevelClasses()
            .should().haveSimpleNameEndingWith("Entity");

    @ArchTest
    static final ArchRule requestsTerminamEmRequest = classes()
            .that().resideInAPackage("..application.dto.request..").and().areTopLevelClasses()
            .should().haveSimpleNameEndingWith("Request");

    @ArchTest
    static final ArchRule responsesTerminamEmResponse = classes()
            .that().resideInAPackage("..application.dto.response..").and().areTopLevelClasses()
            .should().haveSimpleNameEndingWith("Response");
}
