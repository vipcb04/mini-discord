package com.collab;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.Locale;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

@AnalyzeClasses(packages = "com.collab", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {
    @ArchTest
    static final ArchRule moduleBoundaries = classes()
            .that().resideInAnyPackage("com.collab.workspace..", "com.collab.messaging..", "com.collab.engagement..")
            .should(respectModuleBoundaries())
            .because("modules must communicate through application ports or shared kernel contracts")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule noWorkspaceInfrastructureAccess = noClasses()
            .that().resideInAnyPackage("com.collab.messaging..", "com.collab.engagement..")
            .should().dependOnClassesThat().resideInAPackage("com.collab.workspace.infrastructure..")
            .because("workspace repositories and entities are private infrastructure details")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule domainHasNoFrameworkDependencies = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta.persistence..", "com.fasterxml.jackson..",
                    "org.springframework.data.redis..", "redis.clients..", "io.lettuce.core.."
            )
            .because("domain behavior must remain framework-independent and testable without infrastructure")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule workspaceLayers = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("API").definedBy("com.collab.workspace.api..")
            .layer("Application").definedBy("com.collab.workspace.application..")
            .layer("Domain").definedBy("com.collab.workspace.domain..")
            .layer("Infrastructure").definedBy("com.collab.workspace.infrastructure..")
            .whereLayer("API").mayOnlyAccessLayers("Application", "Domain")
            .whereLayer("Application").mayOnlyAccessLayers("Domain")
            .whereLayer("Domain").mayNotAccessAnyLayer()
            .whereLayer("Infrastructure").mayOnlyAccessLayers("Application", "Domain")
            .because("workspace dependencies point inward; API mapping currently uses domain value types")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule messagingLayers = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("API").definedBy("com.collab.messaging.api..")
            .layer("Application").definedBy("com.collab.messaging.application..")
            .layer("Domain").definedBy("com.collab.messaging.domain..")
            .layer("Infrastructure").definedBy("com.collab.messaging.infrastructure..")
            .whereLayer("API").mayOnlyAccessLayers("Application", "Domain")
            .whereLayer("Application").mayOnlyAccessLayers("Domain")
            .whereLayer("Domain").mayNotAccessAnyLayer()
            .whereLayer("Infrastructure").mayOnlyAccessLayers("Application", "Domain")
            .because("messaging follows Hexagonal Architecture: dependencies point inward toward Domain")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule paginationAndPresenceRules = classes()
            .should(avoidOffsetAndPresencePersistence())
            .because("message history uses cursors and online presence must not be stored in SQL")
            .allowEmptyShould(true);

    private static ArchCondition<JavaClass> respectModuleBoundaries() {
        return new ArchCondition<>("depend across modules only through application ports or shared kernel") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                String sourceModule = moduleOf(origin.getPackageName());
                for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
                    JavaClass target = dependency.getTargetClass();
                    String targetModule = moduleOf(target.getPackageName());
                    if (targetModule != null && !targetModule.equals(sourceModule)
                            && !isApplicationPort(target)
                            && !isInOrBelowPackage(target.getPackageName(), "com.collab.shared")) {
                        events.add(SimpleConditionEvent.violated(origin, dependency.getDescription()));
                    }
                }
            }
        };
    }

    private static ArchCondition<JavaClass> avoidOffsetAndPresencePersistence() {
        return new ArchCondition<>("avoid offset pagination in message repositories and SQL persistence for presence") {
            @Override
            public void check(JavaClass type, ConditionEvents events) {
                String packageName = type.getPackageName();
                boolean messageRepository = packageName.startsWith("com.collab.messaging.")
                        && (packageName.contains(".repository")
                        || type.getSimpleName().endsWith("Repository")
                        || type.getSimpleName().endsWith("RepositoryPort"));
                boolean presenceType = packageName.endsWith(".presence") || packageName.contains(".presence.")
                        || type.getSimpleName().toLowerCase(Locale.ROOT).contains("presence");

                if (messageRepository && hasOffsetQuery(type)) {
                    events.add(SimpleConditionEvent.violated(type, type.getName() + " declares an OFFSET query"));
                }
                for (Dependency dependency : type.getDirectDependenciesFromSelf()) {
                    JavaClass target = dependency.getTargetClass();
                    String targetPackage = target.getPackageName();
                    if (messageRepository && isInOrBelowPackage(targetPackage, "org.springframework.data.domain")) {
                        events.add(SimpleConditionEvent.violated(type, dependency.getDescription()));
                    }
                    if (presenceType && (isInOrBelowPackage(targetPackage, "jakarta.persistence")
                            || isInOrBelowPackage(targetPackage, "javax.persistence")
                            || isInOrBelowPackage(targetPackage, "org.springframework.data.jpa")
                            || isInOrBelowPackage(targetPackage, "org.springframework.data.jdbc")
                            || isInOrBelowPackage(targetPackage, "org.springframework.jdbc")
                            || isInOrBelowPackage(targetPackage, "org.springframework.orm.jpa")
                            || targetPackage.equals("javax.sql")
                            || isInOrBelowPackage(targetPackage, "org.hibernate")
                            || targetPackage.equals("java.sql")
                            || targetPackage.contains(".persistence")
                            || targetPackage.contains(".repository"))) {
                        events.add(SimpleConditionEvent.violated(type, dependency.getDescription()));
                    }
                }
            }
        };
    }

    private static boolean hasOffsetQuery(JavaClass type) {
        return type.getMethods().stream()
                .flatMap(method -> method.getAnnotations().stream())
                .flatMap(annotation -> annotation.getProperties().values().stream())
                .anyMatch(value -> value.toString().toUpperCase(Locale.ROOT).contains("OFFSET"));
    }

    private static boolean isApplicationPort(JavaClass type) {
        String packageName = type.getPackageName();
        String module = moduleOf(packageName);
        String applicationPackage = module == null ? "" : "com.collab." + module + ".application";
        boolean inApplication = packageName.equals(applicationPackage)
                || packageName.startsWith(applicationPackage + ".");
        int nestedType = type.getName().indexOf('$');
        String topLevelName = nestedType < 0 ? type.getSimpleName() : type.getName().substring(0, nestedType);
        int packageSeparator = topLevelName.lastIndexOf('.');
        if (packageSeparator >= 0) {
            topLevelName = topLevelName.substring(packageSeparator + 1);
        }
        return inApplication && topLevelName.endsWith("Port");
    }

    private static boolean isInOrBelowPackage(String packageName, String targetPackage) {
        return packageName.equals(targetPackage) || packageName.startsWith(targetPackage + ".");
    }

    private static String moduleOf(String packageName) {
        for (String module : new String[]{"workspace", "messaging", "engagement"}) {
            if (packageName.equals("com.collab." + module) || packageName.startsWith("com.collab." + module + ".")) {
                return module;
            }
        }
        return null;
    }
}
