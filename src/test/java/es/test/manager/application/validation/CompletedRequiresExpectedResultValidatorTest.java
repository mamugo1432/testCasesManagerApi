package es.test.manager.application.validation;

import static org.assertj.core.api.Assertions.assertThat;

import es.test.manager.application.dto.testcase.StepRequest;
import es.test.manager.application.dto.testcase.UpdateTestCaseRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** COMPLETED requires a non-blank expectedResult in the same PUT (RF-036, RF-041, RF-070, RF-076). */
class CompletedRequiresExpectedResultValidatorTest {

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

    private static UpdateTestCaseRequest request(String status, String expectedResult) {
        return new UpdateTestCaseRequest(
                "Título", null, expectedResult, "HIGH", List.of(new StepRequest("Paso")), null, status);
    }

    private static Set<String> invalidFields(UpdateTestCaseRequest request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    @Test
    void rejectsCompletedWithoutExpectedResult() {
        assertThat(invalidFields(request("COMPLETED", null))).containsExactly("expectedResult");
        assertThat(invalidFields(request("COMPLETED", ""))).containsExactly("expectedResult");
        assertThat(invalidFields(request("COMPLETED", "   \t\n"))).containsExactly("expectedResult");
    }

    @Test
    void acceptsInProgressWithoutExpectedResult() {
        assertThat(invalidFields(request("IN_PROGRESS", null))).isEmpty();
    }

    @Test
    void acceptsCompletedWithNbspBecauseJavaTrimDoesNotStripIt() {
        assertThat(invalidFields(request("COMPLETED", "\u00A0"))).isEmpty();
    }

    @Test
    void acceptsCompletedWithANonBlankExpectedResult() {
        assertThat(invalidFields(request("COMPLETED", "El usuario accede"))).isEmpty();
    }

    @Test
    void doesNotAddTheExpectedResultErrorWhenTheStatusIsInvalid() {
        Set<String> fields = invalidFields(request("in_progress", null));

        assertThat(fields).contains("status");
        assertThat(fields).doesNotContain("expectedResult");
    }
}
