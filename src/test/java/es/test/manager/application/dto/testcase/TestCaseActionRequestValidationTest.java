package es.test.manager.application.dto.testcase;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Bean validation rules of the status, step-upsert and single-tag payloads (RF-035, RF-049, RF-058). */
class TestCaseActionRequestValidationTest {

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

    private static Set<String> invalidFields(Object request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    @Test
    void acceptsValidActionPayloads() {
        assertThat(invalidFields(new UpdateTestCaseStatusRequest("COMPLETED"))).isEmpty();
        assertThat(invalidFields(new UpsertStepRequest("Abrir login"))).isEmpty();
        assertThat(invalidFields(new AddTagRequest("Regresión"))).isEmpty();
    }

    @Test
    void rejectsAMissingOrUnknownStatus() {
        assertThat(invalidFields(new UpdateTestCaseStatusRequest(null))).contains("status");
        assertThat(invalidFields(new UpdateTestCaseStatusRequest("completed"))).contains("status");
    }

    @Test
    void rejectsABlankOrTooLongInstruction() {
        assertThat(invalidFields(new UpsertStepRequest(" "))).contains("instruction");
        assertThat(invalidFields(new UpsertStepRequest("a".repeat(256)))).contains("instruction");
    }

    @Test
    void rejectsABlankOrTooLongTagName() {
        assertThat(invalidFields(new AddTagRequest(" "))).contains("name");
        assertThat(invalidFields(new AddTagRequest("a".repeat(51)))).contains("name");
    }
}
