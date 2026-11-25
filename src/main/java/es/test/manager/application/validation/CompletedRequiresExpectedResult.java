package es.test.manager.application.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Class-level rule: when the status is COMPLETED, the expected result must not be blank according
 * to Java {@code trim()} (RF-036, RF-041, RF-070, RF-076).
 */
@Documented
@Constraint(validatedBy = CompletedRequiresExpectedResultValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface CompletedRequiresExpectedResult {

    String message() default "El resultado esperado es obligatorio cuando el estado es COMPLETED";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
