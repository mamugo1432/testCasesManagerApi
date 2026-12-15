package es.test.manager.application.dto.testcase;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Bean validation rules of the test case update payload (RF-032 a RF-036, RF-067 a RF-072). */
class UpdateTestCaseRequestValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    private static Set<String> invalidFields(UpdateTestCaseRequest request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .map(path -> path.replace(".<list element>", ""))
                .collect(Collectors.toSet());
    }

    private static UpdateTestCaseRequest withStatus(String status) {
        return new UpdateTestCaseRequest("Título", null, null, "HIGH", List.of(new StepRequest("Paso")), null, status);
    }

    private static UpdateTestCaseRequest withTitle(String title) {
        return new UpdateTestCaseRequest(
                title, null, null, "HIGH", List.of(new StepRequest("Paso")), null, "IN_PROGRESS");
    }

    private static UpdateTestCaseRequest withPriority(String priority) {
        return new UpdateTestCaseRequest(
                "Título", null, null, priority, List.of(new StepRequest("Paso")), null, "IN_PROGRESS");
    }

    private static UpdateTestCaseRequest withSteps(List<StepRequest> steps) {
        return new UpdateTestCaseRequest("Título", null, null, "HIGH", steps, null, "IN_PROGRESS");
    }

    private static UpdateTestCaseRequest withTags(List<String> tags) {
        return new UpdateTestCaseRequest(
                "Título", null, null, "HIGH", List.of(new StepRequest("Paso")), tags, "IN_PROGRESS");
    }

    @Test
    void acceptsAValidRequest() {
        assertThat(invalidFields(new UpdateTestCaseRequest(
                        "Login válido",
                        "Descripción",
                        null,
                        "HIGH",
                        List.of(new StepRequest("Abrir login")),
                        List.of("funcional"),
                        "IN_PROGRESS")))
                .isEmpty();
    }

    @Test
    void rejectsAMissingOrInvalidStatus() {
        assertThat(invalidFields(withStatus(null))).contains("status");
        assertThat(invalidFields(withStatus(""))).contains("status");
        assertThat(invalidFields(withStatus("in_progress"))).contains("status");
        assertThat(invalidFields(withStatus("Completed"))).contains("status");
        assertThat(invalidFields(withStatus("UNKNOWN"))).contains("status");
    }

    @Test
    void acceptsEveryValidStatus() {
        assertThat(invalidFields(withStatus("IN_PROGRESS"))).isEmpty();
        assertThat(invalidFields(new UpdateTestCaseRequest(
                        "Título", null, "Resultado", "HIGH", List.of(new StepRequest("Paso")), null, "COMPLETED")))
                .isEmpty();
    }

    @Test
    void keepsTheCreationFieldRules() {
        assertThat(invalidFields(withTitle(null))).contains("title");
        assertThat(invalidFields(withTitle("a".repeat(256)))).contains("title");
        assertThat(invalidFields(withPriority("high"))).contains("priority");
        assertThat(invalidFields(withSteps(null))).isEmpty();
        assertThat(invalidFields(withSteps(List.of()))).isEmpty();
        assertThat(invalidFields(withSteps(Collections.singletonList(null)))).contains("steps[0]");
        assertThat(invalidFields(withTags(List.of("a".repeat(51))))).contains("tags[0]");
    }
}
