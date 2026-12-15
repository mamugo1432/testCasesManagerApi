package es.test.manager.application.dto.testcase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Instruction of the step created or modified by the upsert endpoint (RF-049, RF-053). */
public record UpsertStepRequest(
        @NotBlank(message = "La instrucción es obligatoria")
                @Size(max = 255, message = "La instrucción no puede superar los 255 caracteres")
                String instruction) {}
