package es.test.manager.infraestructure.adapter.in.rest;

import es.test.manager.application.dto.testcase.AddTagRequest;
import es.test.manager.application.dto.testcase.CreateTestCaseRequest;
import es.test.manager.application.dto.testcase.TestCaseDetailResponse;
import es.test.manager.application.dto.testcase.TestCasePageResponse;
import es.test.manager.application.dto.testcase.UpdateTestCaseRequest;
import es.test.manager.application.dto.testcase.UpdateTestCaseStatusRequest;
import es.test.manager.application.dto.testcase.UpsertStepRequest;
import es.test.manager.domain.port.in.AddTestCaseTagUseCase;
import es.test.manager.domain.port.in.CreateTestCaseUseCase;
import es.test.manager.domain.port.in.DeleteTestCaseUseCase;
import es.test.manager.domain.port.in.GetTestCaseUseCase;
import es.test.manager.domain.port.in.ListTestCasesUseCase;
import es.test.manager.domain.port.in.RemoveTestCaseTagUseCase;
import es.test.manager.domain.port.in.UpdateTestCaseStatusUseCase;
import es.test.manager.domain.port.in.UpdateTestCaseUseCase;
import es.test.manager.domain.port.in.UpsertTestCaseStepUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Test case endpoints nested under a project; ownership is resolved by the use cases. */
@RestController
@RequestMapping("/api/projects/{projectId}/test-cases")
@RequiredArgsConstructor
@Tag(name = "Test cases")
public class TestCaseController {

    private final CreateTestCaseUseCase createTestCaseUseCase;
    private final ListTestCasesUseCase listTestCasesUseCase;
    private final GetTestCaseUseCase getTestCaseUseCase;
    private final UpdateTestCaseUseCase updateTestCaseUseCase;
    private final DeleteTestCaseUseCase deleteTestCaseUseCase;
    private final UpdateTestCaseStatusUseCase updateTestCaseStatusUseCase;
    private final UpsertTestCaseStepUseCase upsertTestCaseStepUseCase;
    private final AddTestCaseTagUseCase addTestCaseTagUseCase;
    private final RemoveTestCaseTagUseCase removeTestCaseTagUseCase;

    @PostMapping
    @Operation(
            summary = "Crea un test case",
            description =
                    "El propietario sale del JWT; el estado inicial es IN_PROGRESS y las posiciones las asigna el servidor.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Test case creado"),
        @ApiResponse(responseCode = "400", description = "Cuerpo inválido, etiqueta inválida o JSON mal formado"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Rol no autorizado"),
        @ApiResponse(responseCode = "404", description = "Proyecto inexistente o ajeno"),
        @ApiResponse(responseCode = "405", description = "Método no soportado"),
        @ApiResponse(responseCode = "406", description = "Tipo de contenido no aceptable"),
        @ApiResponse(responseCode = "409", description = "Conflicto al crear la etiqueta"),
        @ApiResponse(responseCode = "415", description = "Content-Type no soportado"),
        @ApiResponse(responseCode = "500", description = "Error interno")
    })
    public ResponseEntity<TestCaseDetailResponse> create(
            @PathVariable Long projectId, @Valid @RequestBody CreateTestCaseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(createTestCaseUseCase.create(projectId, request));
    }

    @GetMapping
    @Operation(
            summary = "Lista los test cases de un proyecto",
            description = "Pagina por createdAt DESC, id DESC; page es base 0 y size admite 1..100.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Página de test cases"),
        @ApiResponse(responseCode = "400", description = "Página o tamaño no válidos"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Rol no autorizado"),
        @ApiResponse(responseCode = "404", description = "Proyecto inexistente o ajeno"),
        @ApiResponse(responseCode = "405", description = "Método no soportado"),
        @ApiResponse(responseCode = "406", description = "Tipo de contenido no aceptable"),
        @ApiResponse(responseCode = "500", description = "Error interno")
    })
    public ResponseEntity<TestCasePageResponse> list(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return ResponseEntity.ok(listTestCasesUseCase.list(projectId, page, size));
    }

    @GetMapping("/{testCaseId}")
    @Operation(summary = "Obtiene el detalle de un test case")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Detalle del test case"),
        @ApiResponse(responseCode = "400", description = "Identificador no válido"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Rol no autorizado"),
        @ApiResponse(responseCode = "404", description = "Proyecto o test case inexistente"),
        @ApiResponse(responseCode = "405", description = "Método no soportado"),
        @ApiResponse(responseCode = "406", description = "Tipo de contenido no aceptable"),
        @ApiResponse(responseCode = "500", description = "Error interno")
    })
    public ResponseEntity<TestCaseDetailResponse> get(@PathVariable Long projectId, @PathVariable Long testCaseId) {
        return ResponseEntity.ok(getTestCaseUseCase.get(projectId, testCaseId));
    }

    @PutMapping("/{testCaseId}")
    @Operation(summary = "Reemplaza un test case", description = "Reemplazo completo; conserva createdAt y projectId.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Test case actualizado"),
        @ApiResponse(responseCode = "400", description = "Cuerpo inválido o COMPLETED sin resultado esperado"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Rol no autorizado"),
        @ApiResponse(responseCode = "404", description = "Proyecto o test case inexistente"),
        @ApiResponse(responseCode = "405", description = "Método no soportado"),
        @ApiResponse(responseCode = "406", description = "Tipo de contenido no aceptable"),
        @ApiResponse(responseCode = "409", description = "Conflicto al crear la etiqueta"),
        @ApiResponse(responseCode = "415", description = "Content-Type no soportado"),
        @ApiResponse(responseCode = "500", description = "Error interno")
    })
    public ResponseEntity<TestCaseDetailResponse> update(
            @PathVariable Long projectId,
            @PathVariable Long testCaseId,
            @Valid @RequestBody UpdateTestCaseRequest request) {
        return ResponseEntity.ok(updateTestCaseUseCase.update(projectId, testCaseId, request));
    }

    @PatchMapping("/{testCaseId}/status")
    @Operation(
            summary = "Cambia el estado de un test case",
            description = "COMPLETED exige un resultado esperado no vacío ya guardado.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estado actualizado"),
        @ApiResponse(responseCode = "400", description = "Estado inválido o COMPLETED sin resultado esperado"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Rol no autorizado"),
        @ApiResponse(responseCode = "404", description = "Proyecto o test case inexistente"),
        @ApiResponse(responseCode = "405", description = "Método no soportado"),
        @ApiResponse(responseCode = "406", description = "Tipo de contenido no aceptable"),
        @ApiResponse(responseCode = "415", description = "Content-Type no soportado"),
        @ApiResponse(responseCode = "500", description = "Error interno")
    })
    public ResponseEntity<TestCaseDetailResponse> updateStatus(
            @PathVariable Long projectId,
            @PathVariable Long testCaseId,
            @Valid @RequestBody UpdateTestCaseStatusRequest request) {
        return ResponseEntity.ok(updateTestCaseStatusUseCase.updateStatus(projectId, testCaseId, request));
    }

    @PutMapping("/{testCaseId}/steps/{position}")
    @Operation(
            summary = "Añade o modifica un paso",
            description =
                    "Una posición existente reemplaza su instrucción; la siguiente posición añade el paso al final.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Paso guardado"),
        @ApiResponse(responseCode = "400", description = "Instrucción o posición inválidas"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Rol no autorizado"),
        @ApiResponse(responseCode = "404", description = "Proyecto o test case inexistente"),
        @ApiResponse(responseCode = "405", description = "Método no soportado"),
        @ApiResponse(responseCode = "406", description = "Tipo de contenido no aceptable"),
        @ApiResponse(responseCode = "415", description = "Content-Type no soportado"),
        @ApiResponse(responseCode = "500", description = "Error interno")
    })
    public ResponseEntity<TestCaseDetailResponse> upsertStep(
            @PathVariable Long projectId,
            @PathVariable Long testCaseId,
            @PathVariable int position,
            @Valid @RequestBody UpsertStepRequest request) {
        return ResponseEntity.ok(upsertTestCaseStepUseCase.upsertStep(projectId, testCaseId, position, request));
    }

    @PostMapping("/{testCaseId}/tags")
    @Operation(
            summary = "Añade una etiqueta a un test case",
            description = "La etiqueta se normaliza y reutiliza; si ya está asociada no se duplica.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Etiqueta asociada"),
        @ApiResponse(responseCode = "400", description = "Nombre inválido o JSON mal formado"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Rol no autorizado"),
        @ApiResponse(responseCode = "404", description = "Proyecto o test case inexistente"),
        @ApiResponse(responseCode = "405", description = "Método no soportado"),
        @ApiResponse(responseCode = "406", description = "Tipo de contenido no aceptable"),
        @ApiResponse(responseCode = "409", description = "Conflicto al crear la etiqueta"),
        @ApiResponse(responseCode = "415", description = "Content-Type no soportado"),
        @ApiResponse(responseCode = "500", description = "Error interno")
    })
    public ResponseEntity<TestCaseDetailResponse> addTag(
            @PathVariable Long projectId, @PathVariable Long testCaseId, @Valid @RequestBody AddTagRequest request) {
        return ResponseEntity.ok(addTestCaseTagUseCase.addTag(projectId, testCaseId, request));
    }

    @DeleteMapping("/{testCaseId}/tags/{tagId}")
    @Operation(
            summary = "Elimina una etiqueta de un test case",
            description = "Solo elimina la asociación; la etiqueta global permanece.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Etiqueta desasociada"),
        @ApiResponse(responseCode = "400", description = "Identificador no válido"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Rol no autorizado"),
        @ApiResponse(responseCode = "404", description = "Proyecto, test case o etiqueta no encontrados"),
        @ApiResponse(responseCode = "405", description = "Método no soportado"),
        @ApiResponse(responseCode = "406", description = "Tipo de contenido no aceptable"),
        @ApiResponse(responseCode = "500", description = "Error interno")
    })
    public ResponseEntity<Void> removeTag(
            @PathVariable Long projectId, @PathVariable Long testCaseId, @PathVariable Long tagId) {
        removeTestCaseTagUseCase.removeTag(projectId, testCaseId, tagId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{testCaseId}")
    @Operation(
            summary = "Elimina un test case",
            description = "La cascada de MySQL elimina pasos y asociaciones; las etiquetas globales permanecen.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Test case eliminado"),
        @ApiResponse(responseCode = "400", description = "Identificador no válido"),
        @ApiResponse(responseCode = "401", description = "No autenticado"),
        @ApiResponse(responseCode = "403", description = "Rol no autorizado"),
        @ApiResponse(responseCode = "404", description = "Proyecto o test case inexistente"),
        @ApiResponse(responseCode = "405", description = "Método no soportado"),
        @ApiResponse(responseCode = "406", description = "Tipo de contenido no aceptable"),
        @ApiResponse(responseCode = "500", description = "Error interno")
    })
    public ResponseEntity<Void> delete(@PathVariable Long projectId, @PathVariable Long testCaseId) {
        deleteTestCaseUseCase.delete(projectId, testCaseId);
        return ResponseEntity.noContent().build();
    }
}
