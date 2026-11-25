package es.test.manager.application.dto.testcase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Instruction of a test step received in create and update requests. It is mandatory, must not be
 * blank and is limited to 255 UTF-16 units; it is stored exactly as received (RF-013, RF-049).
 */
public record StepRequest(
        @NotBlank(message = "La instrucción es obligatoria")
                @Size(max = 255, message = "La instrucción no puede superar los 255 caracteres")
                String instruction) {}
