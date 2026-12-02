package es.test.manager.infraestructure.adapter.in.rest;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.test.manager.application.dto.statistics.PriorityDistributionResponse;
import es.test.manager.application.dto.statistics.ProjectStatisticsResponse;
import es.test.manager.application.dto.statistics.TagDistributionResponse;
import es.test.manager.domain.exception.ProjectNotFoundException;
import es.test.manager.domain.model.AuthenticatedUser;
import es.test.manager.domain.model.Role;
import es.test.manager.domain.port.in.GetProjectStatisticsUseCase;
import es.test.manager.infraestructure.exception.GlobalExceptionHandler;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.filter.OncePerRequestFilter;

/** HTTP contract of the project statistics endpoint (RF-005, RF-006, RF-033, RF-034). */
@ExtendWith(MockitoExtension.class)
class ProjectStatisticsControllerTest {

    private static final AuthenticatedUser USER = new AuthenticatedUser(7L, "ana", "ana@example.com", Role.USER);

    @Mock
    private GetProjectStatisticsUseCase getProjectStatisticsUseCase;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ProjectStatisticsController controller = new ProjectStatisticsController(getProjectStatisticsUseCase);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(requireAuthentication())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static void authenticate() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(USER, null, List.of()));
    }

    /** Mirrors the production security entry point: requests without authentication get 401. */
    private static OncePerRequestFilter requireAuthentication() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(
                    HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
                    throws ServletException, IOException {
                if (SecurityContextHolder.getContext().getAuthentication() == null) {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write("{\"message\":\"No autenticado\",\"fields\":[]}");
                    return;
                }
                filterChain.doFilter(request, response);
            }
        };
    }

    private static ProjectStatisticsResponse response() {
        return new ProjectStatisticsResponse(
                10,
                4,
                6,
                new BigDecimal("40.00"),
                new BigDecimal("60.00"),
                List.of(
                        new PriorityDistributionResponse("HIGH", 5, new BigDecimal("50.00")),
                        new PriorityDistributionResponse("MEDIUM", 3, new BigDecimal("30.00")),
                        new PriorityDistributionResponse("LOW", 2, new BigDecimal("20.00"))),
                15,
                List.of(
                        new TagDistributionResponse(1L, "backend", 6, new BigDecimal("60.00"), new BigDecimal("40.00")),
                        new TagDistributionResponse(
                                2L, "frontend", 4, new BigDecimal("40.00"), new BigDecimal("26.67"))));
    }

    @Test
    void returns200WithTheCompleteStatisticsContract() throws Exception {
        authenticate();
        given(getProjectStatisticsUseCase.get(3L)).willReturn(response());

        mockMvc.perform(get("/api/projects/3/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTestCases").value(10))
                .andExpect(jsonPath("$.completedTestCases").value(4))
                .andExpect(jsonPath("$.pendingTestCases").value(6))
                .andExpect(jsonPath("$.completedPercentage").value(40.0))
                .andExpect(jsonPath("$.pendingPercentage").value(60.0))
                .andExpect(jsonPath("$.completedPercentage").isNumber())
                .andExpect(jsonPath("$.pendingPercentage").isNumber())
                .andExpect(jsonPath("$.priorityDistribution").isArray())
                .andExpect(jsonPath("$.priorityDistribution.length()").value(3))
                .andExpect(jsonPath("$.priorityDistribution[0].priority").value("HIGH"))
                .andExpect(jsonPath("$.priorityDistribution[0].testCaseCount").value(5))
                .andExpect(jsonPath("$.priorityDistribution[0].percentage").value(50.0))
                .andExpect(jsonPath("$.priorityDistribution[1].priority").value("MEDIUM"))
                .andExpect(jsonPath("$.priorityDistribution[2].priority").value("LOW"))
                .andExpect(jsonPath("$.totalTagAssignments").value(15))
                .andExpect(jsonPath("$.tagDistribution").isArray())
                .andExpect(jsonPath("$.tagDistribution.length()").value(2))
                .andExpect(jsonPath("$.tagDistribution[0].id").value(1))
                .andExpect(jsonPath("$.tagDistribution[0].name").value("backend"))
                .andExpect(jsonPath("$.tagDistribution[0].testCaseCount").value(6))
                .andExpect(jsonPath("$.tagDistribution[0].testCasePercentage").value(60.0))
                .andExpect(
                        jsonPath("$.tagDistribution[0].tagAssignmentPercentage").value(40.0))
                .andExpect(jsonPath("$.tagDistribution[0].testCasePercentage").isNumber())
                .andExpect(
                        jsonPath("$.tagDistribution[0].tagAssignmentPercentage").isNumber())
                .andExpect(jsonPath("$.userId").doesNotExist())
                .andExpect(jsonPath("$.tagDistribution[0].normalizedName").doesNotExist());
    }

    @Test
    void returns401WithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/projects/3/statistics"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No autenticado"));
    }

    @Test
    void returns400WhenTheProjectIdIsNotNumeric() throws Exception {
        authenticate();

        mockMvc.perform(get("/api/projects/abc/statistics"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Identificador no válido"));
    }

    @Test
    void returns404ForAMissingProject() throws Exception {
        authenticate();
        given(getProjectStatisticsUseCase.get(99L)).willThrow(new ProjectNotFoundException());

        mockMvc.perform(get("/api/projects/99/statistics"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Proyecto no encontrado"));
    }

    @Test
    void returnsTheSame404ForAForeignProject() throws Exception {
        authenticate();
        given(getProjectStatisticsUseCase.get(5L)).willThrow(new ProjectNotFoundException());

        mockMvc.perform(get("/api/projects/5/statistics"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Proyecto no encontrado"));
    }

    @Test
    void returns405ForAnUnsupportedMethod() throws Exception {
        authenticate();

        mockMvc.perform(patch("/api/projects/3/statistics").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Método HTTP no soportado"));
    }

    @Test
    void returns406ForAnUnacceptableAcceptHeader() throws Exception {
        authenticate();
        given(getProjectStatisticsUseCase.get(3L)).willReturn(response());

        mockMvc.perform(get("/api/projects/3/statistics").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable())
                .andExpect(jsonPath("$.message").value("Tipo de contenido no aceptable"));
    }

    @Test
    void unexpectedErrorsReturnA500WithoutInternals() throws Exception {
        authenticate();
        given(getProjectStatisticsUseCase.get(3L)).willThrow(new RuntimeException("detalle interno"));

        mockMvc.perform(get("/api/projects/3/statistics"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Error interno del servidor"))
                .andExpect(jsonPath("$.message").value(not(containsString("detalle interno"))));
    }
}
