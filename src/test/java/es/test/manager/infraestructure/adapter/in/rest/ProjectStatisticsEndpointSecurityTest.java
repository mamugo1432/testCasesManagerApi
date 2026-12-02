package es.test.manager.infraestructure.adapter.in.rest;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.test.manager.application.dto.statistics.PriorityDistributionResponse;
import es.test.manager.application.dto.statistics.ProjectStatisticsResponse;
import es.test.manager.domain.exception.InvalidTokenException;
import es.test.manager.domain.model.AuthenticatedUser;
import es.test.manager.domain.model.Role;
import es.test.manager.domain.port.in.GetProjectStatisticsUseCase;
import es.test.manager.domain.port.out.TokenService;
import es.test.manager.infraestructure.config.SecurityConfig;
import es.test.manager.infraestructure.security.JwtAuthenticationEntryPoint;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Exercises the real security chain ({@link SecurityConfig} + JWT filter) over the statistics
 * endpoint, so a route accidentally made public or a broken rule fails here (RF-001 a RF-005).
 */
@WebMvcTest(ProjectStatisticsController.class)
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class})
class ProjectStatisticsEndpointSecurityTest {

    private static final AuthenticatedUser USER = new AuthenticatedUser(7L, "ana", "ana@example.com", Role.USER);
    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1L, "admin", "admin@example.com", Role.ADMIN);
    private static final String STATISTICS = "/api/projects/3/statistics";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetProjectStatisticsUseCase getProjectStatisticsUseCase;

    @MockitoBean
    private TokenService tokenService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private static ProjectStatisticsResponse response() {
        return new ProjectStatisticsResponse(
                0,
                0,
                0,
                new BigDecimal("0.00"),
                new BigDecimal("0.00"),
                List.of(
                        new PriorityDistributionResponse("HIGH", 0, new BigDecimal("0.00")),
                        new PriorityDistributionResponse("MEDIUM", 0, new BigDecimal("0.00")),
                        new PriorityDistributionResponse("LOW", 0, new BigDecimal("0.00"))),
                0,
                List.of());
    }

    @Test
    void requestsWithoutATokenAreRejectedByTheRealSecurityChain() throws Exception {
        mockMvc.perform(get(STATISTICS))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No autenticado"));
    }

    @Test
    void invalidTokensAreRejectedByTheRealJwtFilter() throws Exception {
        given(tokenService.extractUser("bad-token")).willThrow(new InvalidTokenException());

        mockMvc.perform(get(STATISTICS).header(HttpHeaders.AUTHORIZATION, "Bearer bad-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No autenticado"));
    }

    @Test
    void validUserTokensReachTheController() throws Exception {
        given(tokenService.extractUser("good-token")).willReturn(USER);
        given(getProjectStatisticsUseCase.get(3L)).willReturn(response());

        mockMvc.perform(get(STATISTICS).header(HttpHeaders.AUTHORIZATION, "Bearer good-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTestCases").value(0));
    }

    @Test
    void validAdminTokensReachTheController() throws Exception {
        given(tokenService.extractUser("admin-token")).willReturn(ADMIN);
        given(getProjectStatisticsUseCase.get(3L)).willReturn(response());

        mockMvc.perform(get(STATISTICS).header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTestCases").value(0));
    }

    @Test
    void authenticatedUsersAreForbiddenFromUnlistedRoutes() throws Exception {
        given(tokenService.extractUser("good-token")).willReturn(USER);

        mockMvc.perform(get("/api/unknown").header(HttpHeaders.AUTHORIZATION, "Bearer good-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("No tienes permisos para acceder a este recurso"));
    }
}
