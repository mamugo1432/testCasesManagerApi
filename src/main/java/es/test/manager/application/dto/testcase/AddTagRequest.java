package es.test.manager.application.dto.testcase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Tag name to associate with a test case; the backend normalizes and reuses it (RF-058 a RF-063). */
public record AddTagRequest(
        @NotBlank(message = "El nombre de la etiqueta es obligatorio")
                @Size(max = 50, message = "El nombre de la etiqueta no puede superar los 50 caracteres")
                String name) {}
