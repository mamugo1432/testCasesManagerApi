# Graph Report - manager  (2026-12-15)

## Corpus Check
- 190 files · ~75,556 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 6 file(s) not represented in the graph (top: (none) 2, .properties 2, .cmd 1)

## Summary
- 1467 nodes · 5519 edges · 66 communities (25 shown, 41 thin omitted)
- Extraction: 82% EXTRACTED · 18% INFERRED · 0% AMBIGUOUS · INFERRED: 977 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `6ec6fccc`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- org.springframework.http.ResponseEntity
- TestCaseEndpointSecurityTest.java
- TestCaseServiceTest
- .getCurrentUser
- list
- .get
- TestCaseControllerTest.java
- org.junit.jupiter.api.Test
- TestCaseServiceTest.java
- ProjectStatisticsServiceTest.java
- .normalize
- lombok.Getter
- GlobalExceptionHandlerTest.java
- UserJpaEntity
- ProjectStatisticsDtoMapperTest.java
- Role
- TestCaseJpaEntity.java
- lombok.RequiredArgsConstructor
- User
- Tag
- ProjectStatisticsControllerTest
- CredentialsAuthenticatorAdapterTest
- TestCaseJpaEntity
- AuthServiceTest
- AuthenticatedUser
- UserRepository
- FieldError
- RegisterRequestValidationTest
- CreateProjectRequestValidationTest
- list
- ProjectStatisticsData
- TagJpaEntity
- ProjectLimitProperties
- .extractUser
- DeleteTestCaseUseCase
- GlobalExceptionHandlerTest
- Project
- ManagerApplication.java
- CreateTestCaseRequestValidationTest
- es.test:manager
- TagConflictException
- UpdateTestCaseRequest
- JwtTokenService.java
- TestCaseNotFoundException.java
- SecurityConfig.java
- CompletedRequiresExpectedResult.java
- CompletedRequiresExpectedResultValidatorTest
- TestCaseActionRequestValidationTest

## God Nodes (most connected - your core abstractions)
1. `TestCaseControllerTest` - 80 edges
2. `TestCaseServiceTest` - 78 edges
3. `AuthenticatedUser` - 55 edges
4. `TestCaseJpaEntity` - 36 edges
5. `GlobalExceptionHandler` - 33 edges
6. `ProjectControllerTest` - 33 edges
7. `TestCaseService` - 32 edges
8. `CreateTestCaseRequestValidationTest` - 32 edges
9. `TestCase` - 31 edges
10. `Project` - 31 edges

## Surprising Connections (you probably didn't know these)
- `AuthService` --references--> `UserDtoMapper`  [EXTRACTED]
  src/main/java/es/test/manager/application/service/AuthService.java → src/main/java/es/test/manager/application/mapper/UserDtoMapper.java
- `AuthService` --references--> `CredentialsAuthenticator`  [EXTRACTED]
  src/main/java/es/test/manager/application/service/AuthService.java → src/main/java/es/test/manager/domain/port/out/CredentialsAuthenticator.java
- `AuthService` --references--> `TokenService`  [EXTRACTED]
  src/main/java/es/test/manager/application/service/AuthService.java → src/main/java/es/test/manager/domain/port/out/TokenService.java
- `AuthService` --references--> `UserRepository`  [EXTRACTED]
  src/main/java/es/test/manager/application/service/AuthService.java → src/main/java/es/test/manager/domain/port/out/UserRepository.java
- `AuthServiceTest` --references--> `AuthService`  [EXTRACTED]
  src/test/java/es/test/manager/application/service/AuthServiceTest.java → src/main/java/es/test/manager/application/service/AuthService.java

## Import Cycles
- None detected.

## Communities (66 total, 41 thin omitted)

### Community 3 - "TestCaseServiceTest"
Cohesion: 0.07
Nodes (8): AddTagRequest, UpdateTestCaseStatusRequest, UpsertStepRequest, AddTestCaseTagUseCase, UpdateTestCaseStatusUseCase, UpsertTestCaseStepUseCase, TestCaseRepository, TestCaseServiceTest

### Community 4 - ".getCurrentUser"
Cohesion: 0.05
Nodes (15): CreateProjectRequest, ProjectResponse, ProjectDtoMapper, ProjectService, CreateProjectUseCase, DeleteProjectUseCase, GetProjectUseCase, ListProjectsUseCase (+7 more)

### Community 5 - "list"
Cohesion: 0.17
Nodes (8): TagResponse, TestCaseDetailResponse, TestCaseStepResponse, TestCaseSummaryResponse, TestCaseDtoMapper, CreateTestCaseUseCase, GetTestCaseUseCase, TestCaseDtoMapperTest

### Community 7 - "TestCaseControllerTest.java"
Cohesion: 0.09
Nodes (4): JwtAuthenticationFilter, OncePerRequestFilter, OncePerRequestFilter, OncePerRequestFilter

### Community 9 - "TestCaseServiceTest.java"
Cohesion: 0.12
Nodes (5): TestCaseService, InvalidPageSizeException, InvalidStepPositionException, TagNotFoundException, TestCaseEndpointSecurityTest

### Community 10 - "ProjectStatisticsServiceTest.java"
Cohesion: 0.16
Nodes (4): Role, ADMIN, USER, ProjectRepository

### Community 11 - ".normalize"
Cohesion: 0.13
Nodes (3): InvalidTagNameException, TagNormalizer, TagNormalizerTest

### Community 12 - "lombok.Getter"
Cohesion: 0.29
Nodes (4): PageResult, TagName, TestStep, TestCaseTagId

### Community 13 - "GlobalExceptionHandlerTest.java"
Cohesion: 0.10
Nodes (3): InvalidPageException, InvalidTestCaseStateException, ProjectLimitExceededException

### Community 14 - "UserJpaEntity"
Cohesion: 0.14
Nodes (3): UserJpaEntity, UserJpaRepository, UserRepositoryAdapter

### Community 15 - "ProjectStatisticsDtoMapperTest.java"
Cohesion: 0.16
Nodes (8): PriorityDistributionResponse, ProjectStatisticsResponse, TagDistributionResponse, ProjectStatisticsDtoMapper, PriorityStatistics, ProjectStatistics, TagStatistics, ProjectStatisticsDtoMapperTest

### Community 18 - "lombok.RequiredArgsConstructor"
Cohesion: 0.06
Nodes (17): AuthResponse, RegisterRequest, UserResponse, AuthService, InvalidEmailException, InvalidUsernameException, LoginUseCase, RegisterUseCase (+9 more)

### Community 19 - "User"
Cohesion: 0.16
Nodes (3): UserDtoMapper, User, UserMapper

### Community 20 - "Tag"
Cohesion: 0.12
Nodes (7): TagResolver, Tag, TagRepository, TagJpaRepository, TagRepositoryAdapter, TagResolverTest, TagRepositoryAdapterTest

### Community 22 - "CredentialsAuthenticatorAdapterTest"
Cohesion: 0.17
Nodes (3): CredentialsAuthenticator, CredentialsAuthenticatorAdapter, CredentialsAuthenticatorAdapterTest

### Community 23 - "TestCaseJpaEntity"
Cohesion: 0.06
Nodes (9): TestCase, TestCaseJpaEntity, TestCaseRepositoryAdapter, TestCaseTagRow, TestCaseMapper, TestStepMapper, TestCaseRepositoryAdapterTest, TestCaseMapperTest (+1 more)

### Community 24 - "AuthServiceTest"
Cohesion: 0.25
Nodes (4): LoginRequest, InvalidCredentialsException, TokenService, AuthServiceTest

### Community 26 - "UserRepository"
Cohesion: 0.17
Nodes (7): ProjectStatisticsService, ProjectNotFoundException, GetProjectStatisticsUseCase, ProjectStatisticsRepository, UserRepository, JpaUserDetailsService, JpaUserDetailsServiceTest

### Community 30 - "list"
Cohesion: 0.16
Nodes (8): Priority, HIGH, LOW, MEDIUM, PriorityCount, Status, COMPLETED, IN_PROGRESS

### Community 31 - "ProjectStatisticsData"
Cohesion: 0.09
Nodes (11): ProjectStatisticsData, TagCount, StatisticsCalculator, PriorityCountRow, ProjectStatisticsRepositoryAdapter, TagCountRow, TestCaseJpaRepository, TestCaseTagJpaRepository (+3 more)

### Community 32 - "TagJpaEntity"
Cohesion: 0.30
Nodes (3): TagJpaEntity, TagMapper, TagMapperTest

### Community 39 - "Project"
Cohesion: 0.15
Nodes (6): Project, ProjectJpaEntity, ProjectJpaRepository, ProjectRepositoryAdapter, ProjectMapper, ProjectMapperTest

### Community 55 - "UpdateTestCaseRequest"
Cohesion: 0.19
Nodes (5): StepRequest, UpdateTestCaseRequest, CompletedRequiresExpectedResultValidator, UpdateTestCaseUseCase, UpdateTestCaseRequestValidationTest

### Community 56 - "JwtTokenService.java"
Cohesion: 0.15
Nodes (3): InvalidTokenException, SecurityContextCurrentUserProvider, JwtTokenService

### Community 59 - "SecurityConfig.java"
Cohesion: 0.05
Nodes (7): ApiError, OpenApiConfig, SecurityConfig, JwtAuthenticationEntryPoint, ProjectControllerOpenApiTest, ProjectStatisticsControllerOpenApiTest, TestCaseControllerOpenApiTest

## Knowledge Gaps
- **8 isolated node(s):** `COMPLETED`, `IN_PROGRESS`, `ADMIN`, `USER`, `HIGH` (+3 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 126 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **41 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AuthenticatedUser` connect `AuthenticatedUser` to `TestCaseEndpointSecurityTest.java`, `JwtTokenService.java`, `.getCurrentUser`, `.extractUser`, `TestCaseControllerTest.java`, `ProjectStatisticsServiceTest.java`, `lombok.Getter`, `Role`, `lombok.RequiredArgsConstructor`, `User`, `ProjectStatisticsControllerTest`, `CredentialsAuthenticatorAdapterTest`, `AuthServiceTest`, `UserRepository`?**
  _High betweenness centrality (0.032) - this node is a cross-community bridge._
- **What connects `COMPLETED`, `IN_PROGRESS`, `ADMIN` to the rest of the system?**
  _8 weakly-connected nodes found - possible missing edges._
- **Should `org.springframework.http.ResponseEntity` be split into smaller, more focused modules?**
  _Cohesion score 0.1443850267379679 - nodes in this community are weakly interconnected._
- **Why does `UpdateTestCaseRequest` connect `UpdateTestCaseRequest` to `org.junit.jupiter.api.Test`, `UpdateTestCaseRequest.java`, `assertthat`, `CompletedRequiresExpectedResultValidatorTest`?**
  _High betweenness centrality (0.031) - this node is a cross-community bridge._
- **Should `assertthat` be split into smaller, more focused modules?**
  _Cohesion score 0.14408602150537633 - nodes in this community are weakly interconnected._
- **Why does `CompletedRequiresExpectedResultValidator` connect `UpdateTestCaseRequest` to `CompletedRequiresExpectedResult.java`?**
  _High betweenness centrality (0.016) - this node is a cross-community bridge._
- **Should `TestCaseServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.06680512287988924 - nodes in this community are weakly interconnected._