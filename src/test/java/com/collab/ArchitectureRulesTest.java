package com.collab;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Automated Architecture Governance Tests (ArchUnit).
 * Enforces Modular Monolith boundaries and Clean / Hexagonal Architecture rules
 * so the 3 team members cannot accidentally couple their modules.
 */
class ArchitectureRulesTest {

    private static JavaClasses importedClasses;

    @BeforeAll
    static void setup() {
        importedClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.collab");
    }

    @Test
    @DisplayName("Clean Architecture: Domain layer must NOT depend on Spring, JPA, API, or Infrastructure")
    void domainShouldBeFrameworkFree() {
        noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..",
                        "jakarta.persistence..",
                        "..infrastructure..",
                        "..api.."
                )
                .check(importedClasses);
    }

    @Test
    @DisplayName("Modular Monolith: Workspace (M1) must not touch internal packages of Messaging (M2) or Engagement (M3)")
    void workspaceShouldOnlyUsePublicPortsOfOtherModules() {
        noClasses()
                .that().resideInAPackage("com.collab.workspace..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.collab.messaging.domain..",
                        "com.collab.messaging.infrastructure..",
                        "com.collab.messaging.api..",
                        "com.collab.engagement.domain..",
                        "com.collab.engagement.infrastructure..",
                        "com.collab.engagement.api.."
                )
                .check(importedClasses);
    }

    @Test
    @DisplayName("Modular Monolith: Messaging (M2) must not touch internal packages of Workspace (M1) or Engagement (M3)")
    void messagingShouldOnlyUsePublicPortsOfOtherModules() {
        noClasses()
                .that().resideInAPackage("com.collab.messaging..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.collab.workspace.domain..",
                        "com.collab.workspace.infrastructure..",
                        "com.collab.workspace.api..",
                        "com.collab.engagement.domain..",
                        "com.collab.engagement.infrastructure..",
                        "com.collab.engagement.api.."
                )
                .check(importedClasses);
    }

    @Test
    @DisplayName("Modular Monolith: Engagement (M3) must not touch internal packages of Workspace (M1) or Messaging (M2)")
    void engagementShouldOnlyUsePublicPortsOfOtherModules() {
        noClasses()
                .that().resideInAPackage("com.collab.engagement..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.collab.workspace.domain..",
                        "com.collab.workspace.infrastructure..",
                        "com.collab.workspace.api..",
                        "com.collab.messaging.domain..",
                        "com.collab.messaging.infrastructure..",
                        "com.collab.messaging.api.."
                )
                .check(importedClasses);
    }
}
