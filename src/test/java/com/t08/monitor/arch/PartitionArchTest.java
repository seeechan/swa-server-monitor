package com.t08.monitor.arch;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * ARCH (Restrict communication paths). 파티션 = 패키지. 허용 경로 ①~⑤ 밖 의존, 다른 파티션 엔티티 참조,
 * judge의 CollectSpec·CollectMode 참조를 빌드마다 막는다(중간보고서 "구현 환경" ArchUnit).
 */
class PartitionArchTest {

    private static JavaClasses classes;

    private static final String CONTRACT = "com.t08.monitor.contract";
    private static final String TARGET = "com.t08.monitor.target";
    private static final String CHECK = "com.t08.monitor.check";
    private static final String JUDGE = "com.t08.monitor.judge";
    private static final String INCIDENT = "com.t08.monitor.incident";
    private static final String QUERY = "com.t08.monitor.query";
    private static final String UI = "com.t08.monitor.ui";
    private static final String ANALYSIS = "com.t08.monitor.analysis";

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.t08.monitor");
    }

    private static String pkg(String base) {
        return base + "..";
    }

    @Test
    void contract는_다른_파티션에_의존하지_않는다() {
        ArchRule rule = noClasses().that().resideInAPackage(pkg(CONTRACT))
                .should().dependOnClassesThat()
                .resideInAnyPackage(pkg(TARGET), pkg(CHECK), pkg(JUDGE), pkg(INCIDENT), pkg(QUERY), pkg(UI));
        rule.check(classes);
    }

    @Test
    void judge는_CollectSpec과_CollectMode를_참조하지_않는다() {
        ArchRule rule = noClasses().that().resideInAPackage(pkg(JUDGE))
                .should().dependOnClassesThat()
                .haveFullyQualifiedName(CONTRACT + ".CollectSpec")
                .orShould().dependOnClassesThat()
                .haveFullyQualifiedName(CONTRACT + ".CollectMode");
        rule.check(classes);
    }

    @Test
    void 장애이력_파티션은_contract_외_다른_파티션에_의존하지_않는다() {
        ArchRule rule = noClasses().that().resideInAPackage(pkg(INCIDENT))
                .should().dependOnClassesThat()
                .resideInAnyPackage(pkg(TARGET), pkg(CHECK), pkg(JUDGE), pkg(QUERY), pkg(UI));
        rule.check(classes);
    }

    @Test
    void 상태판정은_check_query_ui에_의존하지_않는다() {  // judge→target(①)·incident(②)만 허용
        ArchRule rule = noClasses().that().resideInAPackage(pkg(JUDGE))
                .should().dependOnClassesThat().resideInAnyPackage(pkg(CHECK), pkg(QUERY), pkg(UI));
        rule.check(classes);
    }

    @Test
    void 검사수집은_incident_query_ui에_의존하지_않는다() { // check→target·judge만 허용
        ArchRule rule = noClasses().that().resideInAPackage(pkg(CHECK))
                .should().dependOnClassesThat().resideInAnyPackage(pkg(INCIDENT), pkg(QUERY), pkg(UI));
        rule.check(classes);
    }

    @Test
    void 대상설정은_check_query_ui에_의존하지_않는다() { // target→judge(③)·incident(②), check는 이벤트(contract)로만
        ArchRule rule = noClasses().that().resideInAPackage(pkg(TARGET))
                .should().dependOnClassesThat().resideInAnyPackage(pkg(CHECK), pkg(QUERY), pkg(UI));
        rule.check(classes);
    }

    @Test
    void ui는_어느_파티션도_의존하지_않는다() { // ui는 입구(ServerAdminController, QueryController)만 호출, 아무도 ui에 의존 안 함
        ArchRule rule = noClasses().that()
                .resideInAnyPackage(pkg(CONTRACT), pkg(TARGET), pkg(CHECK), pkg(JUDGE), pkg(INCIDENT), pkg(QUERY))
                .should().dependOnClassesThat().resideInAPackage(pkg(UI));
        rule.check(classes);
    }

    @Test
    void 분석은_check_query_ui에_의존하지_않는다() { // analysis→judge·incident·target(⑥·④) 읽기만 허용
        ArchRule rule = noClasses().that().resideInAPackage(pkg(ANALYSIS))
                .should().dependOnClassesThat().resideInAnyPackage(pkg(CHECK), pkg(QUERY), pkg(UI));
        rule.check(classes);
    }

    @Test
    void 핵심_파티션은_analysis에_의존하지_않는다() { // analysis는 읽기 전용 리프(ui만 호출)
        ArchRule rule = noClasses().that()
                .resideInAnyPackage(pkg(CONTRACT), pkg(TARGET), pkg(CHECK), pkg(JUDGE), pkg(INCIDENT), pkg(QUERY))
                .should().dependOnClassesThat().resideInAPackage(pkg(ANALYSIS));
        rule.check(classes);
    }

    @Test
    void 다른_파티션은_target_엔티티를_참조하지_않는다() {
        ArchRule rule = noClasses().that().resideOutsideOfPackage(pkg(TARGET))
                .should().dependOnClassesThat()
                .haveFullyQualifiedName(TARGET + ".Server")
                .orShould().dependOnClassesThat()
                .haveFullyQualifiedName(TARGET + ".AlertCriterion");
        rule.check(classes);
    }

    @Test
    void 다른_파티션은_judge_엔티티를_참조하지_않는다() {
        ArchRule rule = noClasses().that().resideOutsideOfPackage(pkg(JUDGE))
                .should().dependOnClassesThat().haveFullyQualifiedName(JUDGE + ".ServerStatus")
                .orShould().dependOnClassesThat().haveFullyQualifiedName(JUDGE + ".MetricStatus")
                .orShould().dependOnClassesThat().haveFullyQualifiedName(JUDGE + ".CheckResultEntity")
                .orShould().dependOnClassesThat().haveFullyQualifiedName(JUDGE + ".MeasurementEntity");
        rule.check(classes);
    }

    @Test
    void 다른_파티션은_incident_엔티티를_참조하지_않는다() {
        ArchRule rule = noClasses().that().resideOutsideOfPackage(pkg(INCIDENT))
                .should().dependOnClassesThat().haveFullyQualifiedName(INCIDENT + ".Incident");
        rule.check(classes);
    }
}
