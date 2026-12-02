# Tareas — Estadísticas por proyecto

Descomposición ejecutable de `docs/specs/04-statistics/plan.md` para la spec
`docs/specs/04-statistics/spec.md`. Cada tarea está pensada para menos de 30
minutos, se ejecuta en el orden indicado y termina con una verificación
observable.

**Objetivo:** implementar `GET /api/projects/{projectId}/statistics` con
progreso, distribución por prioridad y distribución por etiquetas, sin
modificar el esquema SQL ni añadir dependencias.

**Arquitectura:** hexagonal estricta. Dominio y aplicación no conocen Spring
Data ni JPA; las consultas agregadas viven en el adaptador de persistencia.

**Stack:** Java 21, Spring Boot 4.1.1, Spring Data JPA, MySQL 8, MapStruct,
Lombok, JUnit 5, Mockito, MockMvc, springdoc.

**Spec:** `docs/specs/04-statistics/spec.md`
**Plan:** `docs/specs/04-statistics/plan.md`

## Reglas de ejecución

- Trabajar una tarea cada vez y no marcar la casilla hasta que su línea
  `Hecho cuando:` se cumpla.
- TDD: escribir primero el test, verlo fallar, implementar lo mínimo y verlo
  pasar.
- Un commit por tarea, con mensaje `feat(statistics): ...` o
  `test(statistics): ...`.
- No modificar `docs/esquema_creacion_base_datos.sql` ni `pom.xml`.
- Si una tarea revela una necesidad fuera del plan, parar y consultar antes de
  ampliar el alcance.
- Comando base de verificación: `.\mvnw.cmd test -q`.

## Fase 0 — Punto de partida

- [x] **T0.1 — Confirmar la suite base** (~5 min)
  - RF: Todos.
  - Depende de: —
  - Hecho cuando: `.\mvnw.cmd test -q` termina en `BUILD SUCCESS` con 0 fallos.

## Fase 1 — Dominio

- [x] **T1.1 — Crear `PriorityStatistics` y `TagStatistics`** (~15 min)
  - Crea en `domain/model` dos records: `PriorityStatistics(priority,
    testCaseCount, percentage)` y `TagStatistics(tagId, name, testCaseCount,
    testCasePercentage, tagAssignmentPercentage)` con `BigDecimal` en los
    porcentajes.
  - RF: RF-013 a RF-018, RF-019 a RF-029.
  - Depende de: T0.1.
  - Hecho cuando: ambos records existen con esos campos y `.\mvnw.cmd -q -DskipTests compile` termina en `BUILD SUCCESS`.

- [x] **T1.2 — Crear el modelo `ProjectStatistics`** (~10 min)
  - Crea el record `ProjectStatistics(totalTestCases, completedTestCases,
    pendingTestCases, completedPercentage, pendingPercentage,
    priorityDistribution, totalTagAssignments, tagDistribution)` con listas de
    `PriorityStatistics` y `TagStatistics`.
  - RF: RF-006 a RF-012, RF-021.
  - Depende de: T1.1.
  - Hecho cuando: el record compila, expone los ocho campos y no importa nada de `infraestructure/`.

- [x] **T1.3 — Crear los datos crudos de persistencia** (~15 min)
  - Crea en `domain/model` los records `ProjectStatisticsData(totalTestCases,
    completedTestCases, priorityCounts, tagCounts)`, `PriorityCount(priority,
    count)` y `TagCount(tagId, name, count)`, sin porcentajes.
  - RF: RF-007 a RF-023.
  - Depende de: T1.2.
  - Hecho cuando: los tres records compilan y `ProjectStatisticsData` no contiene ningún campo de porcentaje.

- [x] **T1.4 — `StatisticsCalculator` — completados y faltantes** (~25 min)
  - Escribe `StatisticsCalculatorTest` y luego el cálculo de `totalTestCases`,
    `completedTestCases`, `pendingTestCases`, `completedPercentage` y
    `pendingPercentage`, con `BigDecimal` escala 2 y `HALF_UP`.
  - RF: RF-007 a RF-012, RF-033.
  - Depende de: T1.3.
  - Hecho cuando: el test pasa para 0 test cases, 0 %, 100 %, 1/3 → 33.33/66.67 y 2/3 → 66.67/33.33, con `completed + pending = total`.

- [x] **T1.5 — `StatisticsCalculator` — distribución por prioridad** (~20 min)
  - Añade a la calculadora el relleno de `HIGH`, `MEDIUM` y `LOW` en ese orden,
    con recuentos y porcentaje sobre el total de test cases.
  - RF: RF-013 a RF-018, RF-033.
  - Depende de: T1.4.
  - Hecho cuando: el test pasa con las tres prioridades siempre presentes, ceros incluidos, y porcentajes sumando `100.00` con tolerancia ±0.01.

- [x] **T1.6 — `StatisticsCalculator` — porcentajes de etiquetas** (~25 min)
  - Añade `totalTagAssignments` como suma de recuentos y calcula
    `testCasePercentage` sobre `totalTestCases` y `tagAssignmentPercentage`
    sobre `totalTagAssignments`.
  - RF: RF-019 a RF-023, RF-029, RF-033.
  - Depende de: T1.4, T1.5.
  - Hecho cuando: el test pasa con total 0 y etiquetas vacías, con `testCasePercentage` pudiendo superar 100 y con `tagAssignmentPercentage` sumando `100.00` ±0.01.

- [x] **T1.7 — `StatisticsCalculator` — orden y casos límite de etiquetas** (~15 min)
  - Ordena por `name` ascendente y, en empate, por `tagId` ascendente; cubre
    etiquetas con nombres en mayúsculas o tildes y una etiqueta sin uso.
  - RF: RF-024 a RF-028.
  - Depende de: T1.6.
  - Hecho cuando: el test pasa con orden determinista `name ASC, tagId ASC` y sin etiquetas con recuento cero en la salida.

## Fase 2 — DTOs y mapper

- [x] **T2.1 — Crear los DTOs de fila** (~10 min)
  - Crea `application/dto/statistics/PriorityDistributionResponse(priority,
    testCaseCount, percentage)` y `TagDistributionResponse(id, name,
    testCaseCount, testCasePercentage, tagAssignmentPercentage)`.
  - RF: RF-013 a RF-029, RF-033.
  - Depende de: T1.7.
  - Hecho cuando: ambos records compilan con porcentajes `BigDecimal` y `TagDistributionResponse` no expone `normalizedName`.

- [ ] **T2.2 — Crear `ProjectStatisticsResponse`** (~10 min)
  - Crea el record con los ocho campos de la respuesta y listas de los DTOs de
    la tarea anterior, sin `userId`.
  - RF: RF-006 a RF-012, RF-021, RF-033.
  - Depende de: T2.1.
  - Hecho cuando: el record compila, usa listas (no `null`) y no incluye `userId` ni datos de otros proyectos.

- [ ] **T2.3 — Crear `ProjectStatisticsDtoMapper`** (~25 min)
  - Implementa el mapper MapStruct de dominio a DTO, incluido `tagId` → `id`,
    prioridad como texto y paso de listas; escribe
    `ProjectStatisticsDtoMapperTest`.
  - RF: RF-006, RF-024, RF-033.
  - Depende de: T2.2.
  - Hecho cuando: el test pasa y verifica todos los campos, `HIGH`/`MEDIUM`/`LOW` como texto, listas vacías como `[]` y ausencia de `userId`/`normalizedName`.

- [ ] **T2.4 — Crear los puertos de estadísticas** (~10 min)
  - Crea `domain/port/in/GetProjectStatisticsUseCase` con
    `ProjectStatisticsResponse get(Long projectId)` y
    `domain/port/out/ProjectStatisticsRepository` con
    `ProjectStatisticsData findByProjectId(Long projectId)`.
  - RF: RF-001 a RF-037.
  - Depende de: T2.2.
  - Hecho cuando: ambos puertos existen, solo referencian dominio y DTOs de aplicación, y `.\mvnw.cmd -q -DskipTests compile` pasa.

## Fase 3 — Aplicación

- [ ] **T3.1 — `ProjectStatisticsService` — flujo y propiedad** (~25 min)
  - Implementa el caso de uso: obtiene el usuario con `CurrentUserProvider`,
    busca el proyecto por `id + userId`, carga los agregados, calcula y mapea;
    anota la lectura como `@Transactional(readOnly = true)`.
  - RF: RF-001 a RF-006, RF-030 a RF-032.
  - Depende de: T2.3, T2.4.
  - Hecho cuando: `ProjectStatisticsServiceTest` pasa comprobando que el usuario sale del puerto, el proyecto se busca por `id + userId`, no se escribe nada y el resultado mapeado es el esperado.

- [ ] **T3.2 — `ProjectStatisticsService` — proyecto ajeno y vacío** (~20 min)
  - Añade tests de proyecto inexistente, proyecto ajeno y proyecto sin test
    cases; verifica que el ajeno lanza `ProjectNotFoundException` sin consultar
    agregados, también para `ADMIN`.
  - RF: RF-003, RF-007 a RF-029, RF-037, RF-040.
  - Depende de: T3.1.
  - Hecho cuando: los tests pasan con 404 de proyecto, sin llamada al puerto de agregados para el ajeno y con todo a cero y `[]` para el proyecto vacío.

## Fase 4 — Persistencia

- [ ] **T4.1 — Proyecciones y consultas agregadas JPA** (~25 min)
  - Crea `PriorityCountRow(Priority priority, long count)` y
    `TagCountRow(Long tagId, String name, long count)`; amplía
    `TestCaseJpaRepository` con `countByProjectId`, `countByProjectIdAndStatus`
    y el `GROUP BY priority`, y `TestCaseTagJpaRepository` con el `GROUP BY`
    etiqueta filtrado por `projectId`.
  - RF: RF-007 a RF-023, RF-030 a RF-032.
  - Depende de: T1.3.
  - Hecho cuando: las proyecciones y métodos existen, el JPQL solo referencia campos de `TestCaseJpaEntity`/`TestCaseTagJpaEntity` y `.\mvnw.cmd -q -DskipTests compile` pasa.

- [ ] **T4.2 — `ProjectStatisticsRepositoryAdapter`** (~25 min)
  - Implementa el puerto con las consultas anteriores, compone
    `ProjectStatisticsData` y suma los recuentos de etiquetas para
    `totalTagAssignments`; escribe
    `ProjectStatisticsRepositoryAdapterTest` con los repositorios JPA mockeados.
  - RF: RF-007 a RF-023, RF-030 a RF-032.
  - Depende de: T4.1.
  - Hecho cuando: el test pasa verificando el `projectId` recibido, el mapeo de recuentos, la suma de `totalTagAssignments` y el resultado vacío sin excepciones.

## Fase 5 — Web

- [ ] **T5.1 — Crear `ProjectStatisticsController`** (~15 min)
  - Expone `GET /api/projects/{projectId}/statistics`, recibe `projectId` como
    `Long`, delega en el caso de uso, no declara cuerpo ni parámetros de
    consulta y añade `@Operation`, `@Tag` y `@SecurityRequirement("bearerAuth")`.
  - RF: RF-001, RF-004, RF-006, RF-034, RF-036.
  - Depende de: T3.2, T4.2.
  - Hecho cuando: el controlador compila, la ruta y el método coinciden con la spec y no existe `@RequestBody`, `@RequestParam` ni `@AuthenticationPrincipal`.

- [ ] **T5.2 — Test de contrato 200** (~20 min)
  - Añade `ProjectStatisticsControllerTest` con el caso correcto: todos los
    campos, listas y porcentajes numéricos.
  - RF: RF-005, RF-006, RF-033, RF-034.
  - Depende de: T5.1.
  - Hecho cuando: el test pasa verificando el JSON completo, porcentajes como números, `priorityDistribution` con tres filas y ausencia de `userId`/`normalizedName`.

- [ ] **T5.3 — Tests de error del controlador** (~25 min)
  - Cubre `projectId` no numérico (400), proyecto inexistente o ajeno (404),
    método no soportado (405), `Accept` no aceptable (406) y error no
    controlado (500), todos con `ApiError`.
  - RF: RF-036 a RF-043.
  - Depende de: T5.2.
  - Hecho cuando: los cinco tests pasan con sus códigos y mensajes, sin stack traces, y el 404 es idéntico para inexistente y ajeno.

- [ ] **T5.4 — Test de seguridad del endpoint** (~20 min)
  - Añade `ProjectStatisticsEndpointSecurityTest`: sin token y con token
    inválido devuelve 401; `USER` y `ADMIN` acceden; un rol no autorizado
    devuelve 403; la ruta queda cubierta por `/api/projects/**`.
  - RF: RF-001 a RF-005.
  - Depende de: T5.1.
  - Hecho cuando: el test pasa con la cadena de seguridad real y sin modificar `SecurityConfig`.

- [ ] **T5.5 — Test de OpenAPI** (~15 min)
  - Añade `ProjectStatisticsControllerOpenApiTest` y comprueba que el endpoint
    aparece con `bearerAuth`, su `operationId`/resumen y las respuestas de la
    spec.
  - RF: RF-006 (soporte), RF-039.
  - Depende de: T5.1.
  - Hecho cuando: el test pasa y el esquema `bearerAuth` sigue registrado en `OpenApiConfig`.

## Fase 6 — Verificación

- [ ] **T6.1 — Suite completa y formato** (~10 min)
  - Ejecuta `.\mvnw.cmd spotless:apply` y después `.\mvnw.cmd test -q`.
  - RF: Todos.
  - Depende de: T5.5.
  - Hecho cuando: Spotless no deja cambios pendientes y la suite termina en `BUILD SUCCESS` con 0 fallos.

- [ ] **T6.2 — Verificación manual contra MySQL** (~25 min)
  - Con un proyecto de 10 test cases (4 completados, prioridades variadas,
    etiquetas compartidas con otro proyecto y un test case sin etiquetas),
    llama al endpoint y compara con `GROUP BY`/`COUNT` directos; activa el log
    SQL y cuenta las consultas.
  - RF: RF-007 a RF-032.
  - Depende de: T6.1.
  - Hecho cuando: los recuentos, porcentajes, etiquetas compartidas y `totalTagAssignments` coinciden con SQL, y la petición usa un número acotado de consultas sin N+1.

- [ ] **T6.3 — Confirmar esquema y dependencias intactos** (~5 min)
  - Ejecuta la comprobación de diff sobre el script SQL y el `pom.xml`.
  - RF: RF-035.
  - Depende de: T6.1.
  - Hecho cuando: `git diff --exit-code -- docs/esquema_creacion_base_datos.sql pom.xml` termina con código 0.

- [ ] **T6.4 — Comprobar Swagger UI** (~10 min)
  - Abre Swagger UI y revisa el endpoint de estadísticas.
  - RF: RF-006 (soporte).
  - Depende de: T6.1.
  - Hecho cuando: el endpoint aparece con el candado bearer, el esquema de respuesta y los códigos 200/400/401/403/404/405/406/500.
