package es.test.manager.application.validation;

import es.test.manager.application.dto.testcase.UpdateTestCaseRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validates that a COMPLETED update carries a non-blank expected result, adding the violation only
 * on {@code expectedResult}. An invalid status is left to its own field rule so the error is not
 * duplicated (RF-036, RF-070, RF-075).
 */
public class CompletedRequiresExpectedResultValidator
        implements ConstraintValidator<CompletedRequiresExpectedResult, UpdateTestCaseRequest> {

    private static final String COMPLETED = "COMPLETED";

    @Override
    public boolean isValid(UpdateTestCaseRequest request, ConstraintValidatorContext context) {
        if (request == null || !COMPLETED.equals(request.status())) {
            return true;
        }
        String expectedResult = request.expectedResult();
        if (expectedResult != null && !expectedResult.trim().isEmpty()) {
            return true;
        }

        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("expectedResult")
                .addConstraintViolation();
        return false;
    }
}
