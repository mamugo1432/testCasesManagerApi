package es.test.manager.infraestructure.adapter.in.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.test.manager.application.dto.testcase.AddTagRequest;
import es.test.manager.application.dto.testcase.CreateTestCaseRequest;
import es.test.manager.application.dto.testcase.TagResponse;
import es.test.manager.application.dto.testcase.TestCaseDetailResponse;
import es.test.manager.application.dto.testcase.TestCasePageResponse;
import es.test.manager.application.dto.testcase.TestCaseStepResponse;
import es.test.manager.application.dto.testcase.UpdateTestCaseRequest;
import es.test.manager.application.dto.testcase.UpdateTestCaseStatusRequest;
import es.test.manager.application.dto.testcase.UpsertStepRequest;
import es.test.manager.domain.exception.InvalidTokenException;
import es.test.manager.domain.model.AuthenticatedUser;
import es.test.manager.domain.model.Role;
import es.test.manager.domain.port.in.AddTestCaseTagUseCase;
import es.test.manager.domain.port.in.CreateTestCaseUseCase;
import es.test.manager.domain.port.in.DeleteTestCaseUseCase;
import es.test.manager.domain.port.in.GetTestCaseUseCase;
import es.test.manager.domain.port.in.ListTestCasesUseCase;
import es.test.manager.domain.port.in.RemoveTestCaseTagUseCase;
import es.test.manager.domain.port.in.UpdateTestCaseStatusUseCase;
import es.test.manager.domain.port.in.UpdateTestCaseUseCase;
import es.test.manager.domain.port.in.UpsertTestCaseStepUseCase;
import es.test.manager.domain.port.out.TokenService;
import es.test.manager.infraestructure.config.SecurityConfig;
import es.test.manager.infraestructure.security.JwtAuthenticationEntryPoint;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Exercises the real security chain ({@link SecurityConfig} + JWT filter) over the nested test case
 * endpoints, so an endpoint accidentally made public or a broken role rule fails here (RF-001,
 * RF-002, RF-005).
 */
@WebMvcTest(TestCaseController.class)
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class})
class TestCaseEndpointSecurityTest {

    private static final AuthenticatedUser USER = new AuthenticatedUser(7L, "ana", "ana@example.com", Role.USER);
    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1L, "admin", "admin@example.com", Role.ADMIN);
    private static final String COLLECTION = "/api/projects/3/test-cases";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateTestCaseUseCase createTestCaseUseCase;

    @MockitoBean
    private ListTestCasesUseCase listTestCasesUseCase;

    @MockitoBean
    private GetTestCaseUseCase getTestCaseUseCase;

    @MockitoBean
    private UpdateTestCaseUseCase updateTestCaseUseCase;

    @MockitoBean
    private DeleteTestCaseUseCase deleteTestCaseUseCase;

    @MockitoBean
    private UpdateTestCaseStatusUseCase updateTestCaseStatusUseCase;

    @MockitoBean
    private UpsertTestCaseStepUseCase upsertTestCaseStepUseCase;

    @MockitoBean
    private AddTestCaseTagUseCase addTestCaseTagUseCase;

    @MockitoBean
    private RemoveTestCaseTagUseCase removeTestCaseTagUseCase;

    @MockitoBean
    private TokenService tokenService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private static TestCaseDetailResponse detail() {
        return new TestCaseDetailResponse(
                12L,
                3L,
                "Login válido",
                null,
                null,
                "HIGH",
                "IN_PROGRESS",
                List.of(new TagResponse(1L, "funcional")),
                List.of(new TestCaseStepResponse(1, "Abrir login")),
                "17/11/2026");
    }

    private static final String VALID_BODY =
            """
            {
              "title": "Login válido",
              "priority": "HIGH",
              "steps": [{"instruction": "Abrir login"}],
              "tags": ["funcional"]
            }
            """;

    private static final String VALID_UPDATE_BODY =
            """
            {
              "title": "Login válido",
              "priority": "HIGH",
              "steps": [{"instruction": "Abrir login"}],
              "tags": ["funcional"],
              "status": "IN_PROGRESS"
            }
            """;

    @Test
    void requestsWithoutATokenAreRejectedByTheRealSecurityChain() throws Exception {
        mockMvc.perform(get(COLLECTION))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No autenticado"));
    }

    @Test
    void invalidTokensAreRejectedByTheRealJwtFilter() throws Exception {
        given(tokenService.extractUser("bad-token")).willThrow(new InvalidTokenException());

        mockMvc.perform(get(COLLECTION).header(HttpHeaders.AUTHORIZATION, "Bearer bad-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No autenticado"));
    }

    @Test
    void validUserTokensReachTheController() throws Exception {
        given(tokenService.extractUser("good-token")).willReturn(USER);
        given(listTestCasesUseCase.list(3L, 0, 15)).willReturn(new TestCasePageResponse(List.of(), 0, 15, 0, 0));

        mockMvc.perform(get(COLLECTION).header(HttpHeaders.AUTHORIZATION, "Bearer good-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(15));
    }

    @Test
    void validAdminTokensReachTheController() throws Exception {
        given(tokenService.extractUser("admin-token")).willReturn(ADMIN);
        given(listTestCasesUseCase.list(3L, 0, 15)).willReturn(new TestCasePageResponse(List.of(), 0, 15, 0, 0));

        mockMvc.perform(get(COLLECTION).header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(15));
    }

    @Test
    void authenticatedUsersAreForbiddenFromUnlistedRoutes() throws Exception {
        given(tokenService.extractUser("good-token")).willReturn(USER);

        mockMvc.perform(get("/api/unknown").header(HttpHeaders.AUTHORIZATION, "Bearer good-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("No tienes permisos para acceder a este recurso"));
    }

    @Test
    void everyNestedRouteIsCoveredByTheProjectsWildcard() throws Exception {
        given(tokenService.extractUser("good-token")).willReturn(USER);
        given(createTestCaseUseCase.create(eq(3L), any(CreateTestCaseRequest.class)))
                .willReturn(detail());
        given(listTestCasesUseCase.list(3L, 0, 15)).willReturn(new TestCasePageResponse(List.of(), 0, 15, 0, 0));
        given(getTestCaseUseCase.get(3L, 12L)).willReturn(detail());
        given(updateTestCaseUseCase.update(eq(3L), eq(12L), any(UpdateTestCaseRequest.class)))
                .willReturn(detail());
        given(updateTestCaseStatusUseCase.updateStatus(eq(3L), eq(12L), any(UpdateTestCaseStatusRequest.class)))
                .willReturn(detail());
        given(upsertTestCaseStepUseCase.upsertStep(eq(3L), eq(12L), eq(1), any(UpsertStepRequest.class)))
                .willReturn(detail());
        given(addTestCaseTagUseCase.addTag(eq(3L), eq(12L), any(AddTagRequest.class)))
                .willReturn(detail());

        mockMvc.perform(post(COLLECTION)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer good-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated());
        mockMvc.perform(get(COLLECTION).header(HttpHeaders.AUTHORIZATION, "Bearer good-token"))
                .andExpect(status().isOk());
        mockMvc.perform(get(COLLECTION + "/12").header(HttpHeaders.AUTHORIZATION, "Bearer good-token"))
                .andExpect(status().isOk());
        mockMvc.perform(put(COLLECTION + "/12")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer good-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_UPDATE_BODY))
                .andExpect(status().isOk());
        mockMvc.perform(patch(COLLECTION + "/12/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer good-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(put(COLLECTION + "/12/steps/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer good-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"instruction\":\"Abrir login\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post(COLLECTION + "/12/tags")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer good-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"funcional\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(delete(COLLECTION + "/12/tags/1").header(HttpHeaders.AUTHORIZATION, "Bearer good-token"))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete(COLLECTION + "/12").header(HttpHeaders.AUTHORIZATION, "Bearer good-token"))
                .andExpect(status().isNoContent());
    }
}
