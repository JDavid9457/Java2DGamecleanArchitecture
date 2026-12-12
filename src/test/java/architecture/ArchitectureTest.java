package architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * The dependency rule of the clean architecture (Bancolombia scaffold layout),
 * checked on every build:
 *
 * <pre>
 * applications.app  ->  infrastructure.entrypoints / infrastructure.drivenadapters  ->  domain.usecase  ->  domain.model
 * </pre>
 *
 * Arrows only point inwards: the domain knows nothing about Swing, files or sound.
 */
@AnalyzeClasses(packages = { "domain", "infrastructure", "applications" },
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String MODEL = "Model";
    private static final String USE_CASES = "UseCases";
    private static final String DRIVEN_ADAPTERS = "DrivenAdapters";
    private static final String ENTRY_POINTS = "EntryPoints";
    private static final String APPLICATION = "Application";

    @ArchTest
    static final ArchRule layersOnlyDependInwards = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer(MODEL).definedBy("domain.model..")
            .layer(USE_CASES).definedBy("domain.usecase..")
            .layer(DRIVEN_ADAPTERS).definedBy("infrastructure.drivenadapters..")
            .layer(ENTRY_POINTS).definedBy("infrastructure.entrypoints..")
            .layer(APPLICATION).definedBy("applications..")
            .whereLayer(MODEL).mayOnlyBeAccessedByLayers(USE_CASES, DRIVEN_ADAPTERS, ENTRY_POINTS, APPLICATION)
            .whereLayer(USE_CASES).mayOnlyBeAccessedByLayers(DRIVEN_ADAPTERS, ENTRY_POINTS, APPLICATION)
            .whereLayer(DRIVEN_ADAPTERS).mayOnlyBeAccessedByLayers(APPLICATION)
            .whereLayer(ENTRY_POINTS).mayOnlyBeAccessedByLayers(APPLICATION)
            .whereLayer(APPLICATION).mayNotBeAccessedByAnyLayer();

    @ArchTest
    static final ArchRule modelOnlyUsesJavaAndItself = classes()
            .that().resideInAPackage("domain.model..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "domain.model..")
            .because("the model is pure: values, rules, gateways and exceptions");

    @ArchTest
    static final ArchRule domainHasNoUiFilesOrSound = noClasses()
            .that().resideInAPackage("domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "java.awt..", "javax.swing..", "javax.imageio..", "javax.sound..", "java.nio.file..")
            .because("screens, files and sound are details that live in infrastructure");

    @ArchTest
    static final ArchRule gatewaysAreInterfaces = classes()
            .that().resideInAPackage("domain.model.gateways..")
            .should().beInterfaces()
            .because("a gateway is a contract; its implementation is a driven adapter or an entry point");

    @ArchTest
    static final ArchRule gatewaysAreImplementedInInfrastructure = classes()
            .that().implement(com.tngtech.archunit.base.DescribedPredicate.describe("a gateway",
                    (com.tngtech.archunit.core.domain.JavaClass type) -> type.getPackageName().startsWith("domain.model.gateways")))
            .should().resideInAPackage("infrastructure..");

    @ArchTest
    static final ArchRule exceptionsLiveInTheModel = classes()
            .that().areAssignableTo(RuntimeException.class)
            .and().resideInAnyPackage("domain..", "infrastructure..", "applications..")
            .should().resideInAPackage("domain.model.exceptions..");
}
