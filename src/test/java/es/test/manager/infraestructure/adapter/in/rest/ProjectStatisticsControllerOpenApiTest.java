package es.test.manager.infraestructure.adapter.in.rest;

import static org.assertj.core.api.Assertions.assertThat;

import es.test.manager.infraestructure.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** springdoc metadata of the statistics endpoint (RF-006 support, RF-039). */
class ProjectStatisticsControllerOpenApiTest {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Test
    void tagsTheControllerAsStatistics() {
        assertThat(ProjectStatisticsController.class.getAnnotation(Tag.class).name())
                .isEqualTo("Estadísticas");
    }

    @Test
    void documentsTheEndpointWithBearerSecuritySummaryAndItsResponseCodes() {
        Method method = Arrays.stream(ProjectStatisticsController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals("get"))
                .findFirst()
                .orElseThrow();

        Operation operation = method.getAnnotation(Operation.class);
        assertThat(operation).isNotNull();
        assertThat(operation.summary()).isNotBlank();
        assertThat(method.getAnnotation(SecurityRequirement.class).name()).isEqualTo(BEARER_SCHEME);

        Set<String> documentedCodes = Arrays.stream(
                        method.getAnnotation(ApiResponses.class).value())
                .map(ApiResponse::responseCode)
                .collect(Collectors.toSet());
        assertThat(documentedCodes).contains("200", "400", "401", "403", "404", "405", "406", "500");
    }

    @Test
    void registersTheBearerSchemeInOpenApi() {
        assertThat(new OpenApiConfig().testCaseManagerOpenApi().getComponents().getSecuritySchemes())
                .containsKey(BEARER_SCHEME);
    }
}
