package architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import domain.model.game.gateway.AudioPort;
import domain.model.game.gateway.ConfigRepository;
import domain.model.game.gateway.DisplayPort;
import domain.model.game.gateway.GameEvents;
import domain.model.game.gateway.InputPort;
import domain.model.map.gateway.MapLoader;
import domain.model.save.gateway.SaveGameRepository;
import domain.model.save.gateway.SaveThumbnails;
import domain.model.text.gateway.TextRepository;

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
            .that().resideInAPackage("domain..gateway..").and().areTopLevelClasses()
            .should().beInterfaces()
            .because("a gateway is a contract; its code is somewhere else");

    @ArchTest
    static final ArchRule outsideWorldIsImplementedInInfrastructure = classes()
            .that().implement(AudioPort.class).or().implement(ConfigRepository.class)
            .or().implement(DisplayPort.class).or().implement(GameEvents.class).or().implement(InputPort.class)
            .or().implement(MapLoader.class).or().implement(SaveGameRepository.class)
            .or().implement(SaveThumbnails.class).or().implement(TextRepository.class)
            .should().resideInAPackage("infrastructure..");

    @ArchTest
    static final ArchRule contractsThatOnlyNeedTheModelLiveInIt = classes()
            .that().resideInAPackage("domain.usecase..gateway..").and().areTopLevelClasses()
            .should(new ArchCondition<JavaClass>("need something of the use cases") {
                @Override
                public void check(JavaClass contract, ConditionEvents events) {
                    boolean needed = contract.getDirectDependenciesFromSelf().stream()
                            .map(dependency -> dependency.getTargetClass())
                            .anyMatch(other -> !other.equals(contract)
                                    && other.getPackageName().startsWith("domain.usecase"));
                    events.add(new SimpleConditionEvent(contract, needed,
                            contract.getName() + " only needs the model: it belongs there"));
                }
            })
            .because("a contract stays out of the model only if it talks about players, monsters, items...");

    @ArchTest
    static final ArchRule interfacesLiveInTheGatewayOfTheirPackage = noClasses()
            .that().resideInAPackage("domain..").and().resideOutsideOfPackage("domain..gateway..")
            .and().areTopLevelClasses()
            .should().beInterfaces()
            .because("each package keeps its interfaces in its own gateway folder");

    @ArchTest
    static final ArchRule useCasesSayWhatTheyAre = classes()
            .that().resideInAPackage("domain.usecase..").and().resideOutsideOfPackage("domain..gateway..")
            .and().areTopLevelClasses()
            .should().haveSimpleNameEndingWith("UseCase");

    @ArchTest
    static final ArchRule exceptionsLiveInTheModel = classes()
            .that().areAssignableTo(RuntimeException.class)
            .and().resideInAnyPackage("domain..", "infrastructure..", "applications..")
            .should().resideInAPackage("domain.model.exceptions..");
}
