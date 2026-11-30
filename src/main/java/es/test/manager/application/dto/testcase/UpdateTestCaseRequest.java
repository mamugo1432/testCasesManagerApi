package es.test.manager.application.dto.testcase;

import es.test.manager.application.validation.CompletedRequiresExpectedResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of the full-replacement test case update request. It adds the required status to the
 * creation fields (RF-032 a RF-044).
 */
@CompletedRequiresExpectedResult
public record UpdateTestCaseRequest(
        @NotBlank(message = "El título es obligatorio")
                @Size(max = 255, message = "El título no puede superar los 255 caracteres")
                String title,
        @Size(max = 255, message = "La descripción no puede superar los 255 caracteres") String description,
        @Size(max = 255, message = "El resultado esperado no puede superar los 255 caracteres") String expectedResult,
        @NotBlank(message = "La prioridad es obligatoria")
                @Pattern(regexp = "HIGH|MEDIUM|LOW", message = "La prioridad no es válida")
                String priority,
        @NotEmpty(message = "Debe haber al menos un paso")
                List<@NotNull(message = "El paso es obligatorio") @Valid StepRequest> steps,
        List<
                        @NotBlank(message = "El nombre de la etiqueta es obligatorio")
                        @Size(max = 50, message = "El nombre de la etiqueta no puede superar los 50 caracteres") String>
                tags,
        @NotBlank(message = "El estado es obligatorio")
                @Pattern(regexp = "IN_PROGRESS|COMPLETED", message = "El estado no es válido")
                String status) {}
