package es.test.manager.application.dto.testcase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of the test case creation request. It declares only contract fields; the server resolves id,
 * project, status and creation date (RF-007 a RF-020). Title and instructions are stored as
 * received; description and expected result are blank-normalized by the service.
 */
public record CreateTestCaseRequest(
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
                tags) {}
