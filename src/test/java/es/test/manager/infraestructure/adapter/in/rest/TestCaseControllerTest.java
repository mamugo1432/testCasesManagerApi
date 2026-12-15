package es.test.manager.infraestructure.adapter.in.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
import es.test.manager.application.dto.testcase.TestCaseSummaryResponse;
import es.test.manager.application.dto.testcase.UpdateTestCaseRequest;
import es.test.manager.application.dto.testcase.UpdateTestCaseStatusRequest;
import es.test.manager.application.dto.testcase.UpsertStepRequest;
import es.test.manager.domain.exception.InvalidPageException;
import es.test.manager.domain.exception.InvalidPageSizeException;
import es.test.manager.domain.exception.InvalidStepPositionException;
import es.test.manager.domain.exception.InvalidTagNameException;
import es.test.manager.domain.exception.InvalidTestCaseStateException;
import es.test.manager.domain.exception.ProjectNotFoundException;
import es.test.manager.domain.exception.TagConflictException;
import es.test.manager.domain.exception.TagNotFoundException;
import es.test.manager.domain.exception.TestCaseNotFoundException;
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
import es.test.manager.infraestructure.exception.GlobalExceptionHandler;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.filter.OncePerRequestFilter;

/** HTTP contract of the test case endpoints (RF-001, RF-007 a RF-084). */
@ExtendWith(MockitoExtension.class)
class TestCaseControllerTest {

    private static final AuthenticatedUser USER = new AuthenticatedUser(7L, "ana", "ana@example.com", Role.USER);
    private static final String COLLECTION = "/api/projects/3/test-cases";

    @Mock
    private CreateTestCaseUseCase createTestCaseUseCase;

    @Mock
    private ListTestCasesUseCase listTestCasesUseCase;

    @Mock
    private GetTestCaseUseCase getTestCaseUseCase;

    @Mock
    private UpdateTestCaseUseCase updateTestCaseUseCase;

    @Mock
    private DeleteTestCaseUseCase deleteTestCaseUseCase;

    @Mock
    private UpdateTestCaseStatusUseCase updateTestCaseStatusUseCase;

    @Mock
    private UpsertTestCaseStepUseCase upsertTestCaseStepUseCase;

    @Mock
    private AddTestCaseTagUseCase addTestCaseTagUseCase;

    @Mock
    private RemoveTestCaseTagUseCase removeTestCaseTagUseCase;

    private LocalValidatorFactoryBean validator;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        TestCaseController controller = new TestCaseController(
                createTestCaseUseCase,
                listTestCasesUseCase,
                getTestCaseUseCase,
                updateTestCaseUseCase,
                deleteTestCaseUseCase,
                updateTestCaseStatusUseCase,
                upsertTestCaseStepUseCase,
                addTestCaseTagUseCase,
                removeTestCaseTagUseCase);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .addFilters(requireAuthentication())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        validator.close();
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

    private static TestCaseDetailResponse detail() {
        return new TestCaseDetailResponse(
                12L,
                3L,
                "Login válido",
                "Comprobar el acceso",
                "El usuario accede",
                "HIGH",
                "IN_PROGRESS",
                List.of(new TagResponse(1L, "funcional")),
                List.of(new TestCaseStepResponse(1, "Abrir login"), new TestCaseStepResponse(2, "Pulsar Entrar")),
                "17/11/2026");
    }

    private static final String VALID_CREATE_BODY =
            """
            {
              "title": "Login válido",
              "description": "Comprobar el acceso",
              "expectedResult": "El usuario accede",
              "priority": "HIGH",
              "steps": [
                {"instruction": "Abrir login"},
                {"instruction": "Pulsar Entrar"}
              ],
              "tags": ["funcional"]
            }
            """;

    private static final String VALID_UPDATE_BODY =
            """
            {
              "title": "Login válido",
              "description": "Comprobar el acceso",
              "expectedResult": "El usuario accede",
              "priority": "HIGH",
              "steps": [
                {"instruction": "Abrir login"},
                {"instruction": "Pulsar Entrar"}
              ],
              "tags": ["funcional"],
              "status": "COMPLETED"
            }
            """;

    @Test
    void createReturns201WithTheDetail() throws Exception {
        authenticate();
        given(createTestCaseUseCase.create(eq(3L), any(CreateTestCaseRequest.class)))
                .willReturn(detail());

        mockMvc.perform(post(COLLECTION).contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.projectId").value(3))
                .andExpect(jsonPath("$.title").value("Login válido"))
                .andExpect(jsonPath("$.description").value("Comprobar el acceso"))
                .andExpect(jsonPath("$.expectedResult").value("El usuario accede"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.tags[0].id").value(1))
                .andExpect(jsonPath("$.tags[0].name").value("funcional"))
                .andExpect(jsonPath("$.steps[0].position").value(1))
                .andExpect(jsonPath("$.steps[0].instruction").value("Abrir login"))
                .andExpect(jsonPath("$.steps[1].position").value(2))
                .andExpect(jsonPath("$.createdAt").value("17/11/2026"))
                .andExpect(jsonPath("$.userId").doesNotExist());
    }

    @Test
    void createReturns400WithTheStepFieldForABlankInstruction() throws Exception {
        authenticate();

        mockMvc.perform(
                        post(COLLECTION)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "title": "Login",
                                  "priority": "HIGH",
                                  "steps": [{"instruction": "   "}]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Datos de entrada inválidos"))
                .andExpect(jsonPath("$.fields[0].field").value("steps[0].instruction"));

        verifyNoInteractions(createTestCaseUseCase);
    }

    @Test
    void createReturns400WithTheTagFieldForABlankTag() throws Exception {
        authenticate();

        mockMvc.perform(
                        post(COLLECTION)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "title": "Login",
                                  "priority": "HIGH",
                                  "steps": [{"instruction": "Abrir login"}],
                                  "tags": ["funcional", " "]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("tags[1]"));

        verifyNoInteractions(createTestCaseUseCase);
    }

    @Test
    void createReturns400WhenTheServiceRejectsATagName() throws Exception {
        authenticate();
        given(createTestCaseUseCase.create(eq(3L), any(CreateTestCaseRequest.class)))
                .willThrow(new InvalidTagNameException(0, "El nombre de la etiqueta no es válido"));

        mockMvc.perform(post(COLLECTION).contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Datos de entrada inválidos"))
                .andExpect(jsonPath("$.fields[0].field").value("tags[0]"))
                .andExpect(jsonPath("$.fields[0].message").value("El nombre de la etiqueta no es válido"));
    }

    @Test
    void createReturns404ForAMissingProject() throws Exception {
        authenticate();
        given(createTestCaseUseCase.create(eq(99L), any(CreateTestCaseRequest.class)))
                .willThrow(new ProjectNotFoundException());

        mockMvc.perform(post("/api/projects/99/test-cases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CREATE_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Proyecto no encontrado"));
    }

    @Test
    void createReturns409ForATagConflict() throws Exception {
        authenticate();
        given(createTestCaseUseCase.create(eq(3L), any(CreateTestCaseRequest.class)))
                .willThrow(new TagConflictException());

        mockMvc.perform(post(COLLECTION).contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Conflicto al crear la etiqueta"))
                .andExpect(jsonPath("$.fields[0].field").value("tags"));
    }

    @Test
    void createReturns415ForAnUnsupportedContentType() throws Exception {
        authenticate();

        mockMvc.perform(post(COLLECTION).contentType(MediaType.TEXT_PLAIN).content("title"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value("Tipo de contenido no soportado"));
    }

    @Test
    void createReturns400ForMalformedJson() throws Exception {
        authenticate();

        mockMvc.perform(post(COLLECTION).contentType(MediaType.APPLICATION_JSON).content("{\"title\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Cuerpo de la petición inválido"));
    }

    @Test
    void createIgnoresUnknownFieldsAndServerAssignedValues() throws Exception {
        authenticate();
        given(createTestCaseUseCase.create(eq(3L), any(CreateTestCaseRequest.class)))
                .willReturn(detail());

        mockMvc.perform(
                        post(COLLECTION)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "title": "Login válido",
                                  "priority": "HIGH",
                                  "steps": [{"instruction": "Abrir login"}],
                                  "status": "COMPLETED",
                                  "id": 99,
                                  "projectId": 99,
                                  "createdAt": "01/01/2000",
                                  "userId": 99
                                }
                                """))
                .andExpect(status().isCreated());

        ArgumentCaptor<CreateTestCaseRequest> request = ArgumentCaptor.forClass(CreateTestCaseRequest.class);
        verify(createTestCaseUseCase).create(eq(3L), request.capture());
        assertThat(request.getValue().title()).isEqualTo("Login válido");
        assertThat(request.getValue().steps()).hasSize(1);
    }

    @Test
    void createReturns401WithoutAuthentication() throws Exception {
        mockMvc.perform(post(COLLECTION).contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No autenticado"));
    }

    @Test
    void createReturns405ForAnUnsupportedMethod() throws Exception {
        authenticate();

        mockMvc.perform(patch(COLLECTION).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Método HTTP no soportado"));
    }

    @Test
    void createReturns500WithoutInternals() throws Exception {
        authenticate();
        given(createTestCaseUseCase.create(eq(3L), any(CreateTestCaseRequest.class)))
                .willThrow(new RuntimeException("detalle interno"));

        mockMvc.perform(post(COLLECTION).contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE_BODY))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Error interno del servidor"))
                .andExpect(jsonPath("$.message").value(not(containsString("detalle interno"))));
    }

    private static TestCaseSummaryResponse summary() {
        return new TestCaseSummaryResponse(
                12L,
                3L,
                "Login válido",
                "Comprobar el acceso",
                "HIGH",
                "IN_PROGRESS",
                List.of(new TagResponse(1L, "funcional")),
                "17/11/2026");
    }

    @Test
    void listReturns200WithTheWrapperAndTheFixedSize() throws Exception {
        authenticate();
        given(listTestCasesUseCase.list(3L, 0, 15))
                .willReturn(new TestCasePageResponse(List.of(summary()), 0, 15, 16, 2));

        mockMvc.perform(get(COLLECTION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.testCases[0].id").value(12))
                .andExpect(jsonPath("$.testCases[0].projectId").value(3))
                .andExpect(jsonPath("$.testCases[0].title").value("Login válido"))
                .andExpect(jsonPath("$.testCases[0].description").value("Comprobar el acceso"))
                .andExpect(jsonPath("$.testCases[0].priority").value("HIGH"))
                .andExpect(jsonPath("$.testCases[0].status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.testCases[0].tags[0].name").value("funcional"))
                .andExpect(jsonPath("$.testCases[0].createdAt").value("17/11/2026"))
                .andExpect(jsonPath("$.testCases[0].expectedResult").doesNotExist())
                .andExpect(jsonPath("$.testCases[0].steps").doesNotExist())
                .andExpect(jsonPath("$.testCases[0].userId").doesNotExist())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(15))
                .andExpect(jsonPath("$.totalElements").value(16))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void listUsesPageZeroByDefault() throws Exception {
        authenticate();
        given(listTestCasesUseCase.list(3L, 0, 15)).willReturn(new TestCasePageResponse(List.of(), 0, 15, 0, 0));

        mockMvc.perform(get(COLLECTION)).andExpect(status().isOk());

        verify(listTestCasesUseCase).list(3L, 0, 15);
    }

    @Test
    void listReturns400ForANegativePage() throws Exception {
        authenticate();
        given(listTestCasesUseCase.list(3L, -1, 15)).willThrow(new InvalidPageException());

        mockMvc.perform(get(COLLECTION).param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La página no es válida"))
                .andExpect(jsonPath("$.fields[0].field").value("page"));
    }

    @Test
    void listReturns400WhenThePageIsNotNumeric() throws Exception {
        authenticate();

        mockMvc.perform(get(COLLECTION).param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La página no es válida"))
                .andExpect(jsonPath("$.fields[0].field").value("page"));

        verifyNoInteractions(listTestCasesUseCase);
    }

    @Test
    void listReturns404ForAMissingProject() throws Exception {
        authenticate();
        given(listTestCasesUseCase.list(99L, 0, 15)).willThrow(new ProjectNotFoundException());

        mockMvc.perform(get("/api/projects/99/test-cases"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Proyecto no encontrado"));
    }

    @Test
    void listReturns200WithAnEmptyPageAndItsTotals() throws Exception {
        authenticate();
        given(listTestCasesUseCase.list(3L, 9, 15)).willReturn(new TestCasePageResponse(List.of(), 9, 15, 16, 2));

        mockMvc.perform(get(COLLECTION).param("page", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.testCases").isEmpty())
                .andExpect(jsonPath("$.page").value(9))
                .andExpect(jsonPath("$.size").value(15))
                .andExpect(jsonPath("$.totalElements").value(16))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void listReturns401WithoutAuthentication() throws Exception {
        mockMvc.perform(get(COLLECTION))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No autenticado"));
    }

    @Test
    void listReturns406ForAnUnacceptableAcceptHeader() throws Exception {
        authenticate();
        given(listTestCasesUseCase.list(3L, 0, 15)).willReturn(new TestCasePageResponse(List.of(), 0, 15, 0, 0));

        mockMvc.perform(get(COLLECTION).accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable())
                .andExpect(jsonPath("$.message").value("Tipo de contenido no aceptable"));
    }

    @Test
    void getReturns200WithTheDetail() throws Exception {
        authenticate();
        given(getTestCaseUseCase.get(3L, 12L)).willReturn(detail());

        mockMvc.perform(get(COLLECTION + "/12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.projectId").value(3))
                .andExpect(jsonPath("$.title").value("Login válido"))
                .andExpect(jsonPath("$.expectedResult").value("El usuario accede"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.tags[0].name").value("funcional"))
                .andExpect(jsonPath("$.steps[0].position").value(1))
                .andExpect(jsonPath("$.steps[0].instruction").value("Abrir login"))
                .andExpect(jsonPath("$.createdAt").value("17/11/2026"))
                .andExpect(jsonPath("$.userId").doesNotExist());
    }

    @Test
    void getReturns404ForAMissingProject() throws Exception {
        authenticate();
        given(getTestCaseUseCase.get(99L, 12L)).willThrow(new ProjectNotFoundException());

        mockMvc.perform(get("/api/projects/99/test-cases/12"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Proyecto no encontrado"));
    }

    @Test
    void getReturns404ForAMissingTestCase() throws Exception {
        authenticate();
        given(getTestCaseUseCase.get(3L, 99L)).willThrow(new TestCaseNotFoundException());

        mockMvc.perform(get(COLLECTION + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Test case no encontrado"));
    }

    @Test
    void getReturns400WhenTheTestCaseIdIsNotNumeric() throws Exception {
        authenticate();

        mockMvc.perform(get(COLLECTION + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Identificador no válido"));

        verifyNoInteractions(getTestCaseUseCase);
    }

    @Test
    void getReturns400WhenTheProjectIdIsNotNumeric() throws Exception {
        authenticate();

        mockMvc.perform(get("/api/projects/abc/test-cases/12"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Identificador no válido"));

        verifyNoInteractions(getTestCaseUseCase);
    }

    @Test
    void getReturns401WithoutAuthentication() throws Exception {
        mockMvc.perform(get(COLLECTION + "/12"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No autenticado"));
    }

    @Test
    void updateReturns200WithTheDetail() throws Exception {
        authenticate();
        given(updateTestCaseUseCase.update(eq(3L), eq(12L), any(UpdateTestCaseRequest.class)))
                .willReturn(detail());

        mockMvc.perform(put(COLLECTION + "/12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_UPDATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.title").value("Login válido"))
                .andExpect(jsonPath("$.expectedResult").value("El usuario accede"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.steps[1].position").value(2))
                .andExpect(jsonPath("$.tags[0].name").value("funcional"))
                .andExpect(jsonPath("$.createdAt").value("17/11/2026"))
                .andExpect(jsonPath("$.userId").doesNotExist());
    }

    @Test
    void updateReturns400WithTheStepFieldForABlankInstruction() throws Exception {
        authenticate();

        mockMvc.perform(
                        put(COLLECTION + "/12")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "title": "Login",
                                  "priority": "HIGH",
                                  "steps": [{"instruction": "   "}],
                                  "status": "IN_PROGRESS"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Datos de entrada inválidos"))
                .andExpect(jsonPath("$.fields[0].field").value("steps[0].instruction"));

        verifyNoInteractions(updateTestCaseUseCase);
    }

    @Test
    void updateReturns400WhenCompletedHasNoExpectedResult() throws Exception {
        authenticate();

        mockMvc.perform(
                        put(COLLECTION + "/12")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "title": "Login",
                                  "priority": "HIGH",
                                  "steps": [{"instruction": "Abrir login"}],
                                  "status": "COMPLETED"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Datos de entrada inválidos"))
                .andExpect(jsonPath("$.fields[0].field").value("expectedResult"));

        verifyNoInteractions(updateTestCaseUseCase);
    }

    @Test
    void updateReturns400WhenTheServiceDefendsTheCompletedState() throws Exception {
        authenticate();
        given(updateTestCaseUseCase.update(eq(3L), eq(12L), any(UpdateTestCaseRequest.class)))
                .willThrow(new InvalidTestCaseStateException());

        mockMvc.perform(put(COLLECTION + "/12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_UPDATE_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("expectedResult"));
    }

    @Test
    void updateReturns404ForAMissingProject() throws Exception {
        authenticate();
        given(updateTestCaseUseCase.update(eq(99L), eq(12L), any(UpdateTestCaseRequest.class)))
                .willThrow(new ProjectNotFoundException());

        mockMvc.perform(put("/api/projects/99/test-cases/12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_UPDATE_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Proyecto no encontrado"));
    }

    @Test
    void updateReturns404ForAMissingTestCase() throws Exception {
        authenticate();
        given(updateTestCaseUseCase.update(eq(3L), eq(99L), any(UpdateTestCaseRequest.class)))
                .willThrow(new TestCaseNotFoundException());

        mockMvc.perform(put(COLLECTION + "/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_UPDATE_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Test case no encontrado"));
    }

    @Test
    void updateReturns409ForATagConflict() throws Exception {
        authenticate();
        given(updateTestCaseUseCase.update(eq(3L), eq(12L), any(UpdateTestCaseRequest.class)))
                .willThrow(new TagConflictException());

        mockMvc.perform(put(COLLECTION + "/12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_UPDATE_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Conflicto al crear la etiqueta"))
                .andExpect(jsonPath("$.fields[0].field").value("tags"));
    }

    @Test
    void updateReturns415ForAnUnsupportedContentType() throws Exception {
        authenticate();

        mockMvc.perform(put(COLLECTION + "/12")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("title"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value("Tipo de contenido no soportado"));
    }

    @Test
    void updateReturns401WithoutAuthentication() throws Exception {
        mockMvc.perform(put(COLLECTION + "/12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_UPDATE_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No autenticado"));
    }

    @Test
    void updateReturns405ForAnUnsupportedMethod() throws Exception {
        authenticate();

        mockMvc.perform(patch(COLLECTION + "/12").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Método HTTP no soportado"));
    }

    @Test
    void deleteReturns204WithoutBody() throws Exception {
        authenticate();

        mockMvc.perform(delete(COLLECTION + "/12"))
                .andExpect(status().isNoContent())
                .andExpect(jsonPath("$").doesNotExist());

        verify(deleteTestCaseUseCase).delete(3L, 12L);
    }

    @Test
    void deleteReturns404ForAMissingProject() throws Exception {
        authenticate();
        willThrow(new ProjectNotFoundException()).given(deleteTestCaseUseCase).delete(99L, 12L);

        mockMvc.perform(delete("/api/projects/99/test-cases/12"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Proyecto no encontrado"));
    }

    @Test
    void deleteReturns404ForAMissingTestCase() throws Exception {
        authenticate();
        willThrow(new TestCaseNotFoundException()).given(deleteTestCaseUseCase).delete(3L, 99L);

        mockMvc.perform(delete(COLLECTION + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Test case no encontrado"));
    }

    @Test
    void deleteReturns400WhenTheTestCaseIdIsNotNumeric() throws Exception {
        authenticate();

        mockMvc.perform(delete(COLLECTION + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Identificador no válido"));

        verifyNoInteractions(deleteTestCaseUseCase);
    }

    @Test
    void deleteReturns400WhenTheProjectIdIsNotNumeric() throws Exception {
        authenticate();

        mockMvc.perform(delete("/api/projects/abc/test-cases/12"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Identificador no válido"));

        verifyNoInteractions(deleteTestCaseUseCase);
    }

    @Test
    void deleteReturns401WithoutAuthentication() throws Exception {
        mockMvc.perform(delete(COLLECTION + "/12"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No autenticado"));
    }

    @Test
    void listUsesTheRequestedSize() throws Exception {
        authenticate();
        given(listTestCasesUseCase.list(3L, 0, 20))
                .willReturn(new TestCasePageResponse(List.of(summary()), 0, 20, 16, 1));

        mockMvc.perform(get(COLLECTION).param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(20));

        verify(listTestCasesUseCase).list(3L, 0, 20);
    }

    @Test
    void listReturns400ForAnInvalidSize() throws Exception {
        authenticate();
        given(listTestCasesUseCase.list(3L, 0, 0)).willThrow(new InvalidPageSizeException());

        mockMvc.perform(get(COLLECTION).param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El tamaño de página debe estar entre 1 y 100"))
                .andExpect(jsonPath("$.fields[0].field").value("size"));
    }

    @Test
    void listReturns400WhenSizeIsNotNumeric() throws Exception {
        authenticate();

        mockMvc.perform(get(COLLECTION).param("size", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El tamaño de página no es válido"))
                .andExpect(jsonPath("$.fields[0].field").value("size"));

        verifyNoInteractions(listTestCasesUseCase);
    }

    @Test
    void updateStatusReturns200WithTheDetail() throws Exception {
        authenticate();
        given(updateTestCaseStatusUseCase.updateStatus(eq(3L), eq(12L), any(UpdateTestCaseStatusRequest.class)))
                .willReturn(detail());

        mockMvc.perform(patch(COLLECTION + "/12/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        verify(updateTestCaseStatusUseCase).updateStatus(eq(3L), eq(12L), any(UpdateTestCaseStatusRequest.class));
    }

    @Test
    void updateStatusReturns400ForAnInvalidStatus() throws Exception {
        authenticate();

        mockMvc.perform(patch(COLLECTION + "/12/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"completed\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("status"));

        verifyNoInteractions(updateTestCaseStatusUseCase);
    }

    @Test
    void updateStatusReturns400WhenCompletedHasNoStoredExpectedResult() throws Exception {
        authenticate();
        given(updateTestCaseStatusUseCase.updateStatus(eq(3L), eq(12L), any(UpdateTestCaseStatusRequest.class)))
                .willThrow(new InvalidTestCaseStateException());

        mockMvc.perform(patch(COLLECTION + "/12/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("expectedResult"));
    }

    @Test
    void upsertStepReturns200WithTheDetail() throws Exception {
        authenticate();
        given(upsertTestCaseStepUseCase.upsertStep(eq(3L), eq(12L), eq(1), any(UpsertStepRequest.class)))
                .willReturn(detail());

        mockMvc.perform(put(COLLECTION + "/12/steps/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"instruction\":\"Nuevo paso\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps[0].instruction").value("Abrir login"));
    }

    @Test
    void upsertStepReturns400ForABlankInstruction() throws Exception {
        authenticate();

        mockMvc.perform(put(COLLECTION + "/12/steps/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"instruction\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("instruction"));

        verifyNoInteractions(upsertTestCaseStepUseCase);
    }

    @Test
    void upsertStepReturns400ForAnInvalidPosition() throws Exception {
        authenticate();
        given(upsertTestCaseStepUseCase.upsertStep(eq(3L), eq(12L), eq(3), any(UpsertStepRequest.class)))
                .willThrow(new InvalidStepPositionException());

        mockMvc.perform(put(COLLECTION + "/12/steps/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"instruction\":\"Nuevo paso\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("position"));
    }

    @Test
    void upsertStepReturns400WhenThePositionIsNotNumeric() throws Exception {
        authenticate();

        mockMvc.perform(put(COLLECTION + "/12/steps/abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"instruction\":\"Nuevo paso\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("position"));

        verifyNoInteractions(upsertTestCaseStepUseCase);
    }

    @Test
    void addTagReturns200WithTheDetail() throws Exception {
        authenticate();
        given(addTestCaseTagUseCase.addTag(eq(3L), eq(12L), any(AddTagRequest.class)))
                .willReturn(detail());

        mockMvc.perform(post(COLLECTION + "/12/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"funcional\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags[0].name").value("funcional"));
    }

    @Test
    void addTagReturns400ForABlankName() throws Exception {
        authenticate();

        mockMvc.perform(post(COLLECTION + "/12/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("name"));

        verifyNoInteractions(addTestCaseTagUseCase);
    }

    @Test
    void addTagReportsAnInvalidNameOnTheNameField() throws Exception {
        authenticate();
        given(addTestCaseTagUseCase.addTag(eq(3L), eq(12L), any(AddTagRequest.class)))
                .willThrow(new InvalidTagNameException("name", "La etiqueta no es válida"));

        mockMvc.perform(post(COLLECTION + "/12/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"funcional\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("name"));
    }

    @Test
    void addTagReturns409ForATagConflictOnTheNameField() throws Exception {
        authenticate();
        given(addTestCaseTagUseCase.addTag(eq(3L), eq(12L), any(AddTagRequest.class)))
                .willThrow(new TagConflictException("name"));

        mockMvc.perform(post(COLLECTION + "/12/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"funcional\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fields[0].field").value("name"));
    }

    @Test
    void removeTagReturns204WithoutBody() throws Exception {
        authenticate();

        mockMvc.perform(delete(COLLECTION + "/12/tags/1"))
                .andExpect(status().isNoContent())
                .andExpect(jsonPath("$").doesNotExist());

        verify(removeTestCaseTagUseCase).removeTag(3L, 12L, 1L);
    }

    @Test
    void removeTagReturns404WhenTheTagIsNotAssociated() throws Exception {
        authenticate();
        willThrow(new TagNotFoundException()).given(removeTestCaseTagUseCase).removeTag(3L, 12L, 99L);

        mockMvc.perform(delete(COLLECTION + "/12/tags/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Etiqueta no encontrada"));
    }

    @Test
    void removeTagReturns401WithoutAuthentication() throws Exception {
        mockMvc.perform(delete(COLLECTION + "/12/tags/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No autenticado"));
    }
}
