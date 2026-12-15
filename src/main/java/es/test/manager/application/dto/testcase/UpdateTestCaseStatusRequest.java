package es.test.manager.application.dto.testcase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Body of the status change request (RF-035, RF-068, RF-070). */
public record UpdateTestCaseStatusRequest(
        @NotBlank(message = "El estado es obligatorio")
                @Pattern(regexp = "IN_PROGRESS|COMPLETED", message = "El estado no es válido")
                String status) {}
