package com.shopstack;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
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
	static final ArchRule domain_to_one_associations_must_declare_lazy_fetch = fields().that()
		.areDeclaredInClassesThat()
		.resideInAnyPackage("..internal.domain..")
		.and()
		.areAnnotatedWith(ManyToOne.class)
		.or()
		.areAnnotatedWith(OneToOne.class)
		.should(declareLazyFetch())
		.because("JPA to-one associations default to EAGER; use fetch = FetchType.LAZY to avoid accidental N+1/loads");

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

}
