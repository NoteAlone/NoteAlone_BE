package com.notealone.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.alwaysTrue;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackages;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static java.util.function.Predicate.not;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/**
 * docs/architecture.md의 의존 규칙을 검사한다.
 *
 * <p>규칙을 통과시키려고 테스트를 지우거나 예외를 추가하지 않는다.
 *
 * <p>아직 없는 패키지가 있어도 통과하도록 모든 규칙에 allowEmptyShould(true)를 쓴다.
 */
class ArchitectureTest {

    private static final String ROOT = "com.notealone";
    private static final String CONTROLLER = ROOT + ".*.controller..";
    private static final String SERVICE = ROOT + ".*.service..";
    private static final String REPOSITORY = ROOT + ".*.repository..";
    private static final String DOMAIN = ROOT + ".*.domain..";
    private static final String DTO = ROOT + ".*.dto..";

    private static final JavaClasses CLASSES =
            new ClassFileImporter()
                    .withImportOption(new ImportOption.DoNotIncludeTests())
                    .importPackages(ROOT);

    @Test
    void controller는_repository를_직접_쓰지_않는다() {
        check(
                noClasses()
                        .that()
                        .resideInAPackage(CONTROLLER)
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage(REPOSITORY)
                        .because("controller → service → repository 순서로만 호출한다"));
    }

    @Test
    void service는_controller를_쓰지_않는다() {
        check(
                noClasses()
                        .that()
                        .resideInAPackage(SERVICE)
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage(CONTROLLER)
                        .because("controller → service → repository 순서로만 호출한다"));
    }

    @Test
    void repository는_controller와_service를_쓰지_않는다() {
        check(
                noClasses()
                        .that()
                        .resideInAPackage(REPOSITORY)
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage(CONTROLLER, SERVICE)
                        .because("controller → service → repository 순서로만 호출한다"));
    }

    @Test
    void domain은_바깥_계층과_dto를_쓰지_않는다() {
        check(
                noClasses()
                        .that()
                        .resideInAPackage(DOMAIN)
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage(CONTROLLER, SERVICE, REPOSITORY, DTO)
                        .because("Entity와 Enum은 바깥 계층과 응답 형식을 모른다"));
    }

    @Test
    void domain은_Spring_웹_타입을_쓰지_않는다() {
        check(
                noClasses()
                        .that()
                        .resideInAPackage(DOMAIN)
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage(
                                "org.springframework.http..", "org.springframework.web..")
                        .because("Entity와 Enum은 HTTP를 모른다"));
    }

    @Test
    void 다른_도메인의_repository를_직접_쓰지_않는다() {
        check(
                classes()
                        .should(notDependOnOtherDomain("repository", resideInAPackage(REPOSITORY)))
                        .because("다른 도메인의 데이터는 그 도메인의 service로 가져온다"));
    }

    // global과 ai는 도메인이 아니므로 뺀다
    @Test
    void 다른_도메인의_Entity를_직접_쓰지_않는다() {
        check(
                classes()
                        .that()
                        .resideOutsideOfPackages(ROOT + ".global..", ROOT + ".ai..")
                        .should(
                                notDependOnOtherDomain(
                                        "Entity",
                                        resideInAPackage(DOMAIN)
                                                .and(resideOutsideOfPackage(ROOT + ".global.."))
                                                .and(not(JavaClass::isEnum))))
                        .because(
                                "다른 도메인의 domain 패키지에서는 Enum만 쓰고, Entity 대신 service가 넘기는 DTO나 ID를 쓴다"));
    }

    // global의 설정 코드는 도메인을 참조할 수 있어 순환 검사에서 뺀다
    @Test
    void 도메인끼리_서로_호출하지_않는다() {
        check(
                slices().matching(ROOT + ".(*)..")
                        .should()
                        .beFreeOfCycles()
                        .ignoreDependency(resideInAPackage(ROOT + ".global.."), alwaysTrue()));
    }

    // 순환 검사는 반대 방향 호출이 이미 있을 때만 실패하므로 diary는 따로 막는다. ai/infra는 아래 규칙이 막는다
    @Test
    void diary는_다른_도메인을_쓰지_않는다() {
        check(
                noClasses()
                        .that()
                        .resideInAPackage(ROOT + ".diary..")
                        .should()
                        .dependOnClassesThat(
                                resideInAPackage(ROOT + ".*..")
                                        .and(
                                                resideOutsideOfPackages(
                                                        ROOT + ".diary..",
                                                        ROOT + ".global..",
                                                        ROOT + ".ai..")))
                        .because("diary는 다른 도메인을 모른다"));
    }

    @Test
    void ai_infra는_ai_밖에서_쓰지_않는다() {
        check(
                noClasses()
                        .that()
                        .resideOutsideOfPackage(ROOT + ".ai..")
                        .should()
                        .dependOnClassesThat()
                        .resideInAPackage(ROOT + ".ai.infra..")
                        .because("외부 AI는 ai/port 인터페이스로만 호출한다"));
    }

    private static void check(ArchRule rule) {
        rule.allowEmptyShould(true).check(CLASSES);
    }

    private static ArchCondition<JavaClass> notDependOnOtherDomain(
            String name, Predicate<JavaClass> target) {
        return new ArchCondition<>("다른 도메인의 " + name + "를 쓰지 않는다") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                origin.getDirectDependenciesFromSelf().stream()
                        // 배열은 원소 타입으로 검사한다
                        .filter(dependency ->
                                target.test(dependency.getTargetClass().getBaseComponentType()))
                        .filter(dependency ->
                                !domainOf(origin).equals(domainOf(dependency.getTargetClass())))
                        .forEach(dependency ->
                                events.add(
                                        SimpleConditionEvent.violated(
                                                dependency, dependency.getDescription())));
            }
        };
    }

    // com.notealone.diary.service → diary. 루트 패키지의 클래스는 빈 문자열
    private static String domainOf(JavaClass javaClass) {
        String[] names = javaClass.getPackageName().split("\\.");
        return names.length > 2 ? names[2] : "";
    }
}
