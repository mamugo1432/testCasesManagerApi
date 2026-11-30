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

/** Bean validation rules of the test case creation payload (RF-007 a RF-016, RF-049, RF-058 a RF-061). */
class CreateTestCaseRequestValidationTest {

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

    private static Set<String> invalidFields(CreateTestCaseRequest request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .map(path -> path.replace(".<list element>", ""))
                .collect(Collectors.toSet());
    }

    private static CreateTestCaseRequest withTitle(String title) {
        return new CreateTestCaseRequest(title, null, null, "HIGH", steps("Paso"), null);
    }

    private static CreateTestCaseRequest withDescription(String description) {
        return new CreateTestCaseRequest("Título", description, null, "HIGH", steps("Paso"), null);
    }

    private static CreateTestCaseRequest withExpectedResult(String expectedResult) {
        return new CreateTestCaseRequest("Título", null, expectedResult, "HIGH", steps("Paso"), null);
    }

    private static CreateTestCaseRequest withPriority(String priority) {
        return new CreateTestCaseRequest("Título", null, null, priority, steps("Paso"), null);
    }

    private static CreateTestCaseRequest withSteps(List<StepRequest> steps) {
        return new CreateTestCaseRequest("Título", null, null, "HIGH", steps, null);
    }

    private static CreateTestCaseRequest withTags(List<String> tags) {
        return new CreateTestCaseRequest("Título", null, null, "HIGH", steps("Paso"), tags);
    }

    private static List<StepRequest> steps(String instruction) {
        return List.of(new StepRequest(instruction));
    }

    @Test
    void acceptsAValidRequest() {
        assertThat(invalidFields(new CreateTestCaseRequest(
                        "Login válido", "Descripción", "Accede", "HIGH", steps("Abrir login"), List.of("funcional"))))
                .isEmpty();
    }

    @Test
    void rejectsANullTitle() {
        assertThat(invalidFields(withTitle(null))).contains("title");
    }

    @Test
    void rejectsAnEmptyOrBlankTitle() {
        assertThat(invalidFields(withTitle(""))).contains("title");
        assertThat(invalidFields(withTitle("   "))).contains("title");
        assertThat(invalidFields(withTitle("\t\n"))).contains("title");
    }

    @Test
    void acceptsNbspAsTitleContentBecauseJavaTrimDoesNotStripIt() {
        assertThat(invalidFields(withTitle("\u00A0"))).isEmpty();
    }

    @Test
    void acceptsATitleOf255Utf16UnitsAndRejects256() {
        assertThat(invalidFields(withTitle("a".repeat(255)))).isEmpty();
        assertThat(invalidFields(withTitle("a".repeat(256)))).contains("title");
    }

    @Test
    void measuresTheTitleInUtf16Units() {
        assertThat(invalidFields(withTitle("\uD83D\uDE00".repeat(127)))).isEmpty();
        assertThat(invalidFields(withTitle("\uD83D\uDE00".repeat(128)))).contains("title");
    }

    @Test
    void acceptsANullDescription() {
        assertThat(invalidFields(withDescription(null))).isEmpty();
    }

    @Test
    void acceptsADescriptionOf255Utf16UnitsAndRejects256() {
        assertThat(invalidFields(withDescription("a".repeat(255)))).isEmpty();
        assertThat(invalidFields(withDescription("a".repeat(256)))).contains("description");
    }

    @Test
    void acceptsANullExpectedResult() {
        assertThat(invalidFields(withExpectedResult(null))).isEmpty();
    }

    @Test
    void acceptsAnExpectedResultOf255Utf16UnitsAndRejects256() {
        assertThat(invalidFields(withExpectedResult("a".repeat(255)))).isEmpty();
        assertThat(invalidFields(withExpectedResult("a".repeat(256)))).contains("expectedResult");
    }

    @Test
    void rejectsAMissingOrInvalidPriority() {
        assertThat(invalidFields(withPriority(null))).contains("priority");
        assertThat(invalidFields(withPriority(""))).contains("priority");
        assertThat(invalidFields(withPriority("high"))).contains("priority");
        assertThat(invalidFields(withPriority("Medium"))).contains("priority");
        assertThat(invalidFields(withPriority("UNKNOWN"))).contains("priority");
    }

    @Test
    void acceptsEveryValidPriority() {
        assertThat(invalidFields(withPriority("HIGH"))).isEmpty();
        assertThat(invalidFields(withPriority("MEDIUM"))).isEmpty();
        assertThat(invalidFields(withPriority("LOW"))).isEmpty();
    }

    @Test
    void rejectsMissingOrEmptySteps() {
        assertThat(invalidFields(withSteps(null))).contains("steps");
        assertThat(invalidFields(withSteps(List.of()))).contains("steps");
    }

    @Test
    void rejectsANullStep() {
        assertThat(invalidFields(withSteps(Collections.singletonList(null)))).contains("steps[0]");
    }

    @Test
    void rejectsAMissingOrBlankInstruction() {
        assertThat(invalidFields(withSteps(List.of(new StepRequest(null))))).contains("steps[0].instruction");
        assertThat(invalidFields(withSteps(List.of(new StepRequest(""))))).contains("steps[0].instruction");
        assertThat(invalidFields(withSteps(List.of(new StepRequest("   "))))).contains("steps[0].instruction");
    }

    @Test
    void acceptsAnInstructionOf255Utf16UnitsAndRejects256() {
        assertThat(invalidFields(withSteps(steps("a".repeat(255))))).isEmpty();
        assertThat(invalidFields(withSteps(steps("a".repeat(256))))).contains("steps[0].instruction");
    }

    @Test
    void acceptsNullAndEmptyTags() {
        assertThat(invalidFields(withTags(null))).isEmpty();
        assertThat(invalidFields(withTags(List.of()))).isEmpty();
    }

    @Test
    void rejectsAnEmptyTagName() {
        assertThat(invalidFields(withTags(List.of("")))).contains("tags[0]");
        assertThat(invalidFields(withTags(List.of("funcional", " ")))).contains("tags[1]");
    }

    @Test
    void acceptsATagOf50Utf16UnitsAndRejects51() {
        assertThat(invalidFields(withTags(List.of("a".repeat(50))))).isEmpty();
        assertThat(invalidFields(withTags(List.of("a".repeat(51))))).contains("tags[0]");
    }
}
