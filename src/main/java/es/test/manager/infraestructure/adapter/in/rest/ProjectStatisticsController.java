package es.test.manager.infraestructure.adapter.in.rest;

import es.test.manager.application.dto.statistics.ProjectStatisticsResponse;
import es.test.manager.domain.port.in.GetProjectStatisticsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only statistics endpoint. Role-based authorization lives in {@code SecurityConfig}; ownership
 * and the formulas live in the application and domain layers (RF-001, RF-006, RF-034, RF-036).
 */
@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@Tag(name = "Estadísticas")
public class ProjectStatisticsController {

    private final GetProjectStatisticsUseCase getProjectStatisticsUseCase;

    @GetMapping("/{projectId}/statistics")
    @Operation(
            summary = "Obtiene las estadísticas de un proyecto",
            description =
                    "Devuelve el progreso, la distribución por prioridad y la distribución de etiquetas calculados al vuelo.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estadísticas del proyecto"),
        @ApiResponse(responseCode = "400", description = "Identificador no válido"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Rol no autorizado"),
        @ApiResponse(responseCode = "404", description = "Proyecto inexistente"),
        @ApiResponse(responseCode = "405", description = "Método no soportado"),
        @ApiResponse(responseCode = "406", description = "Tipo de contenido no aceptable"),
        @ApiResponse(responseCode = "500", description = "Error interno")
    })
    public ResponseEntity<ProjectStatisticsResponse> get(@PathVariable Long projectId) {
        return ResponseEntity.ok(getProjectStatisticsUseCase.get(projectId));
    }
}
