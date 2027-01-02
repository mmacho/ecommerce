package com.shopstack;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;

/**
 * ArchUnit rules for the internal layering: domain must not access web, and web must not
 * access domain (controllers go through services; repositories are reached via services).
 */
@AnalyzeClasses(packages = "com.shopstack")
@Order(1)
@DisplayName("Arch Unit Tests")
class ArchUnitTests {

	@ArchTest
	static final ArchRule domainMustNotAccessWeb = noClasses().that()
		.resideInAnyPackage("..internal.domain..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("..internal.web..")
		.because("domain must stay independent from web transport concerns");

	@ArchTest
	static final ArchRule webMustNotAccessDomain = noClasses().that()
		.resideInAnyPackage("..internal.web..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("..internal.domain..")
		.because("web adapters must go through application handlers/use cases, not domain internals directly");

	@ArchTest
	static final ArchRule controllers_should_not_be_public = classes().that()
		.resideInAnyPackage("..internal.web..")
		.and()
		.haveSimpleNameEndingWith("Controller")
		.should()
		.notBePublic()
		.because(
				"web controllers are internal adapters; package-private keeps minimum visibility (Spring discovers them)");

	@ArchTest
	static final ArchRule lombok_forbidden_annotations_are_not_used = noClasses().should()
		.beAnnotatedWith("lombok.Data")
		.orShould()
		.beAnnotatedWith("lombok.Value")
		.orShould()
		.beAnnotatedWith("lombok.Builder")
		.orShould()
		.beAnnotatedWith("lombok.AllArgsConstructor")
		.orShould()
		.beAnnotatedWith("lombok.EqualsAndHashCode")
		.orShould()
		.beAnnotatedWith("lombok.ToString")
		.because("Lombok is limited to @Slf4j/@RequiredArgsConstructor/getters-setters; "
				+ "forbidden annotations hide design and break JPA entities");

	@ArchTest
	static final ArchRule no_field_injection = fields().that()
		.areDeclaredInClassesThat()
		.haveSimpleNameNotEndingWith("Test")
		.and()
		.areDeclaredInClassesThat()
		.haveSimpleNameNotEndingWith("Tests")
		.and()
		.areDeclaredInClassesThat()
		.haveSimpleNameNotEndingWith("IT")
		.and()
		.areDeclaredInClassesThat()
		.haveSimpleNameNotEndingWith("ITCase")
		.and()
		.areDeclaredInClassesThat()
		.doNotHaveSimpleName("BaseIT")
		.should()
		.notBeAnnotatedWith("org.springframework.beans.factory.annotation.Autowired")
		.andShould()
		.notBeAnnotatedWith("jakarta.inject.Inject")
		.because(
				"use constructor injection only in production code; field injection hides dependencies and breaks immutability/testing");

	@ArchTest
	static final ArchRule no_method_injection = methods().that()
		.areDeclaredInClassesThat()
		.haveSimpleNameNotEndingWith("Test")
		.and()
		.areDeclaredInClassesThat()
		.haveSimpleNameNotEndingWith("Tests")
		.and()
		.areDeclaredInClassesThat()
		.haveSimpleNameNotEndingWith("IT")
		.and()
		.areDeclaredInClassesThat()
		.haveSimpleNameNotEndingWith("ITCase")
		.and()
		.areDeclaredInClassesThat()
		.doNotHaveSimpleName("BaseIT")
		.should()
		.notBeAnnotatedWith("org.springframework.beans.factory.annotation.Autowired")
		.andShould()
		.notBeAnnotatedWith("jakarta.inject.Inject")
		.because(
				"use constructor injection only in production code; setter/method injection hides required dependencies");

	@ArchTest
	static final ArchRule no_value_annotation_in_production_code = noClasses().that()
		.resideInAnyPackage("com.shopstack..")
		.and()
		.haveSimpleNameNotEndingWith("Test")
		.and()
		.haveSimpleNameNotEndingWith("Tests")
		.and()
		.haveSimpleNameNotEndingWith("IT")
		.and()
		.haveSimpleNameNotEndingWith("ITCase")
		.and()
		.doNotHaveSimpleName("BaseIT")
		.should()
		.dependOnClassesThat()
		.haveFullyQualifiedName("org.springframework.beans.factory.annotation.Value")
		.because("use typed @ConfigurationProperties records instead of ad-hoc @Value; bind via properties classes");

	@ArchTest
	static final ArchRule domain_to_one_associations_must_declare_lazy_fetch = fields().that()
		.areDeclaredInClassesThat()
		.resideInAnyPackage("..internal.domain..")
		.and()
		.areAnnotatedWith(ManyToOne.class)
		.or()
		.areAnnotatedWith(OneToOne.class)
		.should(declareLazyFetch())
		.because("JPA to-one associations default to EAGER; use fetch = FetchType.LAZY to avoid accidental N+1/loads");

	@ArchTest
	static final ArchRule jpa_entities_must_reside_in_domain = classes().that()
		.areAnnotatedWith("jakarta.persistence.Entity")
		.should()
		.resideInAnyPackage("..internal.domain..")
		.because(
				"JPA entities are domain internals and must stay in internal.domain (no entity leaks across modules/layers)");

	@ArchTest
	static final ArchRule jpa_tables_must_reside_in_domain = classes().that()
		.areAnnotatedWith("jakarta.persistence.Table")
		.should()
		.resideInAnyPackage("..internal.domain..")
		.because("JPA table mappings belong to domain entities in internal.domain");

	@ArchTest
	static final ArchRule controllers_must_not_be_transactional = noClasses().that()
		.resideInAnyPackage("..web..")
		.and()
		.haveSimpleNameEndingWith("Controller")
		.should()
		.beAnnotatedWith("org.springframework.transaction.annotation.Transactional")
		.orShould()
		.beAnnotatedWith("jakarta.transaction.Transactional")
		.because("controllers are inbound adapters; transaction boundaries belong in use cases");

	private static ArchCondition<JavaField> declareLazyFetch() {
		return new ArchCondition<>("declare fetch = FetchType.LAZY") {
			@Override
			public void check(JavaField field, ConditionEvents events) {
				Optional<FetchType> fetch = fetchType(field);
				if (fetch.isEmpty() || fetch.get() != FetchType.LAZY) {
					String message = "%s declares %s (to-one must be LAZY)".formatted(field.getDescription(),
							fetch.map(Enum::name).orElse("default EAGER"));
					events.add(SimpleConditionEvent.violated(field, message));
				}
			}

			private Optional<FetchType> fetchType(JavaField field) {
				if (field.isAnnotatedWith(ManyToOne.class)) {
					return Optional.of(field.getAnnotationOfType(ManyToOne.class).fetch());
				}
				if (field.isAnnotatedWith(OneToOne.class)) {
					return Optional.of(field.getAnnotationOfType(OneToOne.class).fetch());
				}
				return Optional.empty();
			}
		};
	}

	@ArchTest
	static final ArchRule handlers_must_not_be_transactional = noClasses().that()
		.haveSimpleNameEndingWith("Handler")
		.and()
		.resideInAnyPackage("..application..")
		.should()
		.beAnnotatedWith("org.springframework.transaction.annotation.Transactional")
		.orShould()
		.beAnnotatedWith("jakarta.transaction.Transactional")
		.because("handlers orchestrate and validate; transaction boundary belongs in the domain-named use case");

	@ArchTest
	static final ArchRule command_and_query_handlers_must_be_application_components = classes().that()
		.haveSimpleNameEndingWith("CommandHandler")
		.or()
		.haveSimpleNameEndingWith("QueryHandler")
		.should()
		.resideInAnyPackage("..internal..application..")
		.andShould()
		.beAnnotatedWith("org.springframework.stereotype.Component")
		.andShould()
		.beAnnotatedWith("org.springframework.validation.annotation.Validated")
		.because(
				"command/query handlers are application orchestrators: keep them in internal.application, validated, and Spring-managed");

	@ArchTest
	static final ArchRule module_listener_methods_must_follow_convention = methods().that()
		.areAnnotatedWith("org.springframework.modulith.events.ApplicationModuleListener")
		.should()
		.beDeclaredInClassesThat()
		.resideInAnyPackage("..internal.listener..")
		.andShould()
		.notBeAnnotatedWith("org.springframework.transaction.annotation.Transactional")
		.andShould()
		.notBeAnnotatedWith("jakarta.transaction.Transactional")
		.because(
				"module listeners are inbound adapters: keep them in internal.listener and let the use case own transactions");

	@ArchTest
	static final ArchRule module_listener_classes_must_be_components = classes().that()
		.resideInAnyPackage("..internal.listener..")
		.and()
		.haveSimpleNameEndingWith("Listener")
		.should()
		.beAnnotatedWith("org.springframework.stereotype.Component")
		.because("module listeners are inbound adapters in internal.listener and must be Spring-managed");

	@ArchTest
	static final ArchRule spring_data_repositories_must_reside_in_domain = classes().that()
		.areAssignableTo("org.springframework.data.repository.Repository")
		.and()
		.areNotAnnotations()
		.should()
		.resideInAnyPackage("..internal.domain..")
		.andShould()
		.haveSimpleNameEndingWith("Repository")
		.because("persistence ports belong to the domain package; keep Spring Data repositories in internal.domain");

	@ArchTest
	static final ArchRule rest_controllers_must_reside_in_web = classes().that()
		.areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
		.should()
		.resideInAnyPackage("..internal.web..")
		.andShould()
		.haveSimpleNameEndingWith("Controller")
		.because("REST controllers are inbound web adapters; keep them in internal.web and name them *Controller");

}
