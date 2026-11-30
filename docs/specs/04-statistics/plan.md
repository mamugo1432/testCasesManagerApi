# Plan — Estadísticas por proyecto

Plan técnico de implementación para `specs/04-statistics/spec.md`. Define
módulos, modelo de datos, decisiones justificadas, errores y estrategia de
tests. Cada parte indica los RF que cubre. Sin código: las firmas concretas se
resolverán durante la implementación.

El plan respeta la constitución: arquitectura hexagonal estricta, esquema SQL
como única fuente de verdad, autorización por rol en `SecurityFilterChain`,
propiedad comprobada en el caso de uso con 404 para recursos ajenos, reglas de
negocio en dominio/aplicación y estadísticas calculadas al vuelo, nunca
almacenadas.

## 1. Decisiones técnicas

| # | Decisión | Alternativa descartada | Por qué | RF |
|---|---|---|---|---|
| D1 | Un único endpoint de solo lectura: `GET /api/projects/{projectId}/statistics`, que devuelve las tres métricas en una sola respuesta | Tres endpoints separados (`/test-cases-progress`, `/priority-distribution`, `/tag-distribution`) | Una sola petición y una sola lectura consistente; se evita que el dashboard mezcle estados diferentes y se reduce el contrato HTTP | RF-006, RF-031, RF-034 |
| D2 | Caso de uso dedicado `GetProjectStatisticsUseCase` implementado por `ProjectStatisticsService` | Añadir un método de estadísticas a `ProjectService` o a `TestCaseService` | Las estadísticas son una responsabilidad de lectura distinta del CRUD; separarlas mantiene los servicios pequeños y evita acoplar el dashboard a los casos de uso de escritura | RF-001 a RF-037 |
| D3 | Puerto de salida dedicado `ProjectStatisticsRepository` que devuelve datos agregados crudos (`ProjectStatisticsData`) | Añadir métodos de agregación a `TestCaseRepository`/`ProjectRepository` o inyectar repositorios Spring Data en el servicio | Mantiene cohesionado el contrato de persistencia, permite mockearlo en tests y evita que `application/` conozca JPA o Spring Data | RF-007 a RF-023, RF-030 a RF-032 |
| D4 | La propiedad se resuelve con `CurrentUserProvider` y `ProjectRepository.findByIdAndUserId` antes de calcular nada | Consultar las estadísticas directamente por `projectId` sin comprobar el dueño | Constitución 4: un proyecto ajeno responde 404, nunca 403, y no se revela su existencia; tampoco hay privilegios especiales para `ADMIN` | RF-002 a RF-005, RF-037 |
| D5 | `StatisticsCalculator` puro en dominio: calcula porcentajes, redondeo, relleno de prioridades y orden de etiquetas | Calcular en el controlador, en el mapper o en el adaptador de persistencia | Constitución 5: las fórmulas son reglas de negocio; un servicio puro las hace testeables sin Spring ni BD y garantiza un resultado determinista | RF-007 a RF-029, RF-033 |
| D6 | Agregados calculados en BD con `COUNT` y `GROUP BY`, filtrados por `project_id` | Cargar todos los test cases del proyecto y calcular en memoria | Rendimiento y memoria: no se cargan entidades ni pasos, se evita el N+1 y se cumple la constitución 8 (estadísticas al vuelo) | RF-007 a RF-023, RF-030 a RF-032 |
| D7 | Porcentajes con `BigDecimal` a escala 2 y `RoundingMode.HALF_UP`, serializados como número JSON | `double` con redondeo manual, porcentajes enteros o porcentajes como cadenas | Evita artefactos de coma flotante, fija un redondeo reproducible y mantiene el contrato numérico de la spec | RF-010, RF-011, RF-016, RF-022, RF-023, RF-033 |
| D8 | `pendingPercentage` es el complemento exacto de `completedPercentage` cuando hay test cases; ambos son `0.0` cuando no hay | Calcular pendientes con una división independiente (`pending / total × 100`) | Garantiza que los dos porcentajes sumen `100.00` y evita discrepancias de ±0.01 entre dos redondeos del mismo total | RF-010 a RF-012 |
| D9 | `priorityDistribution` devuelve siempre `HIGH`, `MEDIUM` y `LOW`, en el orden del enum, rellenando con cero las ausentes | Devolver solo las prioridades presentes u ordenar por número de test cases | La prioridad es obligatoria y el dashboard necesita un conjunto estable de indicadores; el orden del enum es determinista | RF-013 a RF-018 |
| D10 | Etiquetas: solo las aplicadas en el proyecto; `totalTagAssignments` es la suma de asociaciones; se devuelven dos porcentajes, uno sobre test cases y otro sobre aplicaciones | Usar solo la fórmula del alcance (denominador total de test cases), usar solo el denominador de aplicaciones o usar el número de etiquetas distintas | Decisión de producto: se conservan las dos lecturas. La primera mide cobertura de test cases; la segunda, peso relativo de la etiqueta. El número de etiquetas distintas no aporta una distribución útil | RF-019 a RF-029 |
| D11 | El orden de etiquetas se resuelve en dominio por `name` natural y, en empate, por `id` | Delegar el orden solo a `ORDER BY name` de MySQL o usar `normalizedName` | Coincide con el orden de etiquetas de la spec 02 (`Comparator.comparing(Tag::getName)`), es determinista y no depende de la colación del motor | RF-024 a RF-026 |
| D12 | El caso de uso se ejecuta en una transacción de solo lectura | Sin transacción o con consultas independientes sin snapshot común | Las cuatro consultas agregadas deben reflejar el mismo estado del proyecto; la lectura de solo lectura evita bloqueos y mezclas | RF-031 |
| D13 | Se reutilizan `ProjectNotFoundException` y el `GlobalExceptionHandler` existentes; no se crean excepciones nuevas | Crear excepciones específicas de estadísticas (`StatisticsNotFoundException`, `InvalidStatisticsRequestException`) | El contrato de error ya está cubierto: 404 para proyecto ajeno/inexistente, 400 para id no numérico y 500 genérico. Menos clases y mismo `ApiError` | RF-036 a RF-043 |
| D14 | Se reutiliza `SecurityConfig`: `/api/projects/**` ya exige `USER` o `ADMIN`; el usuario se obtiene con `CurrentUserProvider`, sin `@AuthenticationPrincipal` | Crear una cadena de seguridad específica o inyectar el principal en el controlador | Constitución 4: la autorización por rol está centralizada y la propiedad se comprueba en el caso de uso | RF-001 a RF-005 |
| D15 | `ProjectStatisticsDtoMapper` con MapStruct para la estructura; los cálculos no viven en el mapper | Construir el DTO en el controlador o poner las fórmulas en el mapper | Separa transporte de reglas de negocio; el mapper solo renombra (`tagId` → `id`) y convierte enums a texto | RF-006, RF-024, RF-033 |
| D16 | `totalTagAssignments` se obtiene sumando los recuentos agrupados por etiqueta | Ejecutar un `COUNT(*)` adicional sobre `test_case_tags` | La consulta agrupada ya devuelve todos los recuentos; sumarlos evita una consulta y garantiza que el denominador coincide con los numeradores | RF-021 a RF-023 |
| D17 | Tests unitarios y de controlador con JUnit 5, Mockito y MockMvc; sin Testcontainers ni H2 | Tests de integración con base de datos real o embebida | Decisión del proyecto: no se añaden dependencias ni se levanta BD en los tests; las consultas agregadas se verifican con mocks y manualmente contra MySQL | Todos; RF-030 a RF-032 manuales |
| D18 | Sin cambios de esquema, índices, propiedades ni dependencias | Añadir índices para estadísticas, una tabla de resumen o propiedades de paginación/límite | Constitución 3: el script SQL es la fuente de verdad; los índices existentes cubren el filtro por proyecto y el volumen esperado no exige más | RF-028, RF-034, RF-035 |

## 2. Modelo de datos

### 2.1 Base de datos (script existente, sin cambios)

El esquema de `docs/esquema_creacion_base_datos.sql` es la única fuente de
verdad. No se crean tablas, columnas, índices, triggers ni restricciones.

| Tabla | Columnas relevantes | Uso en las estadísticas | RF |
|---|---|---|---|
| `projects` | `id`, `user_id` | Resolver el proyecto por `id + user_id` antes de calcular | RF-002 a RF-004 |
| `test_cases` | `id`, `project_id`, `status`, `priority` | Total, completados, faltantes y distribución por prioridad | RF-007 a RF-018 |
| `test_case_tags` | `test_case_id`, `tag_id` | Asociaciones etiqueta–test case del proyecto; base de `testCaseCount` y `totalTagAssignments` | RF-019 a RF-023 |
| `tags` | `id`, `name`, `normalized_name` | Identificador y nombre visible de cada etiqueta | RF-024 a RF-026 |

Índices existentes que cubren las consultas:

- `idx_test_cases_project_id` para filtrar los test cases del proyecto.
- `idx_test_cases_project_status` para el recuento de completados.
- `idx_test_cases_project_priority` para agrupar por prioridad.
- `pk_test_case_tags (test_case_id, tag_id)` y `idx_test_case_tags_tag_id`
  para recorrer y agrupar las asociaciones.
- `uq_tags_normalized_name` no se usa para ordenar; el orden se resuelve en
  dominio por `name`.

### 2.2 Modelo de dominio

| Modelo | Campos | Responsabilidad | RF |
|---|---|---|---|
| `ProjectStatistics` | `totalTestCases`, `completedTestCases`, `pendingTestCases`, `completedPercentage`, `pendingPercentage`, `priorityDistribution`, `totalTagAssignments`, `tagDistribution` | Resultado ya calculado, listo para mapear al DTO | RF-006 a RF-029 |
| `PriorityStatistics` | `priority`, `testCaseCount`, `percentage` | Fila de la distribución por prioridad | RF-013 a RF-018 |
| `TagStatistics` | `tagId`, `name`, `testCaseCount`, `testCasePercentage`, `tagAssignmentPercentage` | Fila de la distribución por etiqueta | RF-019 a RF-029 |
| `ProjectStatisticsData` | `totalTestCases`, `completedTestCases`, `priorityCounts`, `tagCounts` | Datos crudos que entrega el puerto de salida, sin porcentajes | RF-007 a RF-023 |
| `PriorityCount` | `priority`, `count` | Recuento agrupado por prioridad | RF-013 a RF-017 |
| `TagCount` | `tagId`, `name`, `count` | Recuento agrupado por etiqueta dentro del proyecto | RF-019 a RF-023 |
| `StatisticsCalculator` | — | Servicio puro: calcula porcentajes, rellena prioridades ausentes, ordena etiquetas y devuelve `ProjectStatistics` | RF-007 a RF-029, RF-033 |

`ProjectStatisticsData` y sus filas son modelos de dominio, no proyecciones
JPA: el adaptador traduce las proyecciones de Spring Data a estos objetos. Así
`domain/` y `application/` no dependen de JPA.

### 2.3 DTOs (`application/dto/statistics`)

| DTO | Contenido | Reglas / formato | RF |
|---|---|---|---|
| `ProjectStatisticsResponse` | `totalTestCases`, `completedTestCases`, `pendingTestCases`, `completedPercentage`, `pendingPercentage`, `priorityDistribution`, `totalTagAssignments`, `tagDistribution` | Recuentos `long`; porcentajes `BigDecimal`; no expone `userId` ni datos de otros proyectos | RF-006 a RF-012, RF-021, RF-033 |
| `PriorityDistributionResponse` | `priority`, `testCaseCount`, `percentage` | `priority` como texto en mayúsculas; siempre tres filas | RF-013 a RF-018 |
| `TagDistributionResponse` | `id`, `name`, `testCaseCount`, `testCasePercentage`, `tagAssignmentPercentage` | `id` es el id global de `tags`; `name` es el nombre visible; no se expone `normalizedName` | RF-019 a RF-029 |

No hay DTO de entrada: el endpoint no recibe cuerpo ni parámetros de consulta.

### 2.4 Persistencia

| Elemento | Responsabilidad | RF |
|---|---|---|
| `TestCaseJpaRepository` (ampliado) | `countByProjectId`, `countByProjectIdAndStatus` y consulta agrupada por prioridad | RF-007 a RF-018 |
| `TestCaseTagJpaRepository` (ampliado) | Consulta agrupada por etiqueta para los test cases del proyecto: `(tagId, name, count)` | RF-019 a RF-023 |
| `PriorityCountRow` | Proyección `(Priority priority, long count)` de la consulta agrupada por prioridad | RF-013 a RF-017 |
| `TagCountRow` | Proyección `(Long tagId, String name, long count)` de la consulta agrupada por etiqueta | RF-019 a RF-023 |
| `ProjectStatisticsRepositoryAdapter` | Implementa `ProjectStatisticsRepository`; ejecuta las consultas, compone `ProjectStatisticsData` y suma los recuentos de etiquetas para `totalTagAssignments` | RF-007 a RF-023, RF-030 a RF-032 |

## 3. Módulos y estructura

### 3.1 Dominio (`domain/`)

| Módulo | Responsabilidad | RF |
|---|---|---|
| `model/ProjectStatistics` | Resultado calculado de todas las métricas | RF-006 a RF-029 |
| `model/PriorityStatistics` | Fila de distribución por prioridad | RF-013 a RF-018 |
| `model/TagStatistics` | Fila de distribución por etiqueta | RF-019 a RF-029 |
| `model/ProjectStatisticsData` | Datos crudos entregados por el puerto de salida | RF-007 a RF-023 |
| `model/PriorityCount`, `model/TagCount` | Recuentos agrupados sin porcentajes | RF-013 a RF-023 |
| `service/StatisticsCalculator` | Fórmulas, redondeo, relleno de prioridades y orden de etiquetas | RF-007 a RF-029, RF-033 |
| `port/in/GetProjectStatisticsUseCase` | Contrato: obtener las estadísticas de un proyecto propio | RF-001 a RF-037 |
| `port/out/ProjectStatisticsRepository` | Contrato: cargar los agregados de un proyecto | RF-007 a RF-023, RF-030 a RF-032 |
| `exception/ProjectNotFoundException` | Reutilizada: proyecto inexistente o ajeno | RF-003, RF-037, RF-040 |

### 3.2 Aplicación (`application/`)

| Módulo | Responsabilidad | RF |
|---|---|---|
| `dto/statistics/ProjectStatisticsResponse`, `PriorityDistributionResponse`, `TagDistributionResponse` | Contrato de salida | RF-006 a RF-029, RF-033 |
| `mapper/ProjectStatisticsDtoMapper` | MapStruct: dominio → DTO; `tagId` → `id`, enum de prioridad → texto, listas | RF-006, RF-024, RF-033 |
| `service/ProjectStatisticsService` | Implementa el caso de uso: usuario actual, propiedad del proyecto, carga de agregados, cálculo y mapeo; transacción de solo lectura | RF-001 a RF-037 |

`StatisticsCalculator` se mantiene separado del servicio para que las fórmulas
se prueben sin mocks de persistencia y para que el servicio solo coordine
seguridad, propiedad, carga y mapeo.

### 3.3 Infraestructura (`infraestructure/`)

| Módulo | Responsabilidad | RF |
|---|---|---|
| `adapter/in/rest/ProjectStatisticsController` | `GET /api/projects/{projectId}/statistics`; recibe `projectId` como `Long`; sin `@AuthenticationPrincipal`; anotaciones springdoc | RF-001, RF-006, RF-036, RF-039 |
| `adapter/out/persistence/ProjectStatisticsRepositoryAdapter` | Implementa `ProjectStatisticsRepository` sobre las consultas agregadas | RF-007 a RF-023, RF-030 a RF-032 |
| `adapter/out/persistence/PriorityCountRow`, `TagCountRow` | Proyecciones de las consultas agrupadas | RF-013 a RF-023 |
| `adapter/out/persistence/TestCaseJpaRepository` | Se amplía con los recuentos y el `GROUP BY` de prioridad | RF-007 a RF-018 |
| `adapter/out/persistence/TestCaseTagJpaRepository` | Se amplía con el `GROUP BY` de etiquetas por proyecto | RF-019 a RF-023 |
| `exception/GlobalExceptionHandler` | Sin excepciones nuevas: reutiliza 404 de proyecto, 400 de tipo de id, 401/403 de seguridad, 405, 406 y 500 | RF-036 a RF-043 |
| `config/SecurityConfig` | Sin cambios: `/api/projects/**` ya exige `USER` o `ADMIN` | RF-001, RF-004 |
| `config/OpenApiConfig` | Sin cambios: se reutiliza el esquema `bearerAuth` | RF-006 (soporte) |
| `application.properties` | Sin propiedades nuevas | RF-034, RF-035 |

### 3.4 Flujo del caso de uso

1. `ProjectStatisticsController` recibe `projectId` como `Long` y delega en
   `GetProjectStatisticsUseCase`. Spring Security ya ha exigido token y rol.
2. `ProjectStatisticsService` obtiene el usuario actual con
   `CurrentUserProvider` y busca el proyecto por `id + userId`. Si no existe o
   es ajeno, lanza `ProjectNotFoundException` (404).
3. El servicio pide a `ProjectStatisticsRepository` los agregados del proyecto:
   total de test cases, completados, recuentos por prioridad y recuentos por
   etiqueta. El adaptador suma los recuentos de etiquetas para
   `totalTagAssignments`.
4. `StatisticsCalculator` calcula:
   - faltantes = total − completados;
   - porcentaje de completados y su complemento de faltantes;
   - distribución de las tres prioridades, rellenando con cero;
   - porcentaje de cada etiqueta sobre el total de test cases y sobre el total
     de aplicaciones;
   - orden de etiquetas por nombre y id.
5. `ProjectStatisticsDtoMapper` convierte el resultado de dominio en
   `ProjectStatisticsResponse`.
6. El controlador devuelve 200 con el objeto. No se escribe nada en BD.

## 4. Validaciones de entrada

| Regla | Mecanismo previsto | RF |
|---|---|---|
| `projectId` entero | Se recibe como `Long`; un valor no convertible lo traduce el handler a 400 | RF-036 |
| `projectId` 0 o negativo | La búsqueda por `id + userId` no encuentra nada y responde 404 | RF-037 |
| Propiedad del proyecto | `ProjectRepository.findByIdAndUserId` antes de calcular | RF-002 a RF-004 |
| Token y rol | `SecurityConfig` y filtro JWT existentes | RF-001, RF-004 |
| Sin cuerpo ni parámetros | El controlador solo declara `@GetMapping` y el `projectId` de ruta; no hay `@RequestBody` ni `@RequestParam` | RF-034 |
| `Accept` no aceptable | Handler existente de `HttpMediaTypeNotAcceptableException` | RF-039, RF-041 |

## 5. Errores y códigos HTTP

| Excepción / condición | HTTP | Cuerpo | RF |
|---|---|---|---|
| `ProjectNotFoundException` | 404 | `ApiError("Proyecto no encontrado")`, idéntico para inexistente y ajeno | RF-003, RF-037, RF-040 |
| `MethodArgumentTypeMismatchException` con `projectId` | 400 | `ApiError("Identificador no válido")` | RF-036, RF-039 |
| Token ausente, inválido o caducado | 401 | `ApiError("No autenticado")` desde `JwtAuthenticationEntryPoint` | RF-001, RF-039, RF-041 |
| Rol no autorizado | 403 | `ApiError("No tienes permisos para acceder a este recurso")` desde `SecurityConfig` | RF-004, RF-039, RF-041 |
| `HttpRequestMethodNotSupportedException` | 405 | `ApiError("Método HTTP no soportado")` | RF-039, RF-041 |
| `HttpMediaTypeNotAcceptableException` | 406 | `ApiError("Tipo de contenido no aceptable")` | RF-039, RF-041 |
| `Exception` no controlada | 500 | `ApiError("Error interno del servidor")`, sin detalles internos | RF-038, RF-039, RF-041 |

No se devuelven 409 ni 415: el endpoint no recibe cuerpo ni modifica datos
(RF-042). Todas las respuestas usan `ApiError` (`message` y `fields`).

## 6. Estrategia de tests

Solo tests unitarios y de controlador, según la decisión del proyecto. No se
levanta una base de datos en los tests: las consultas agregadas y su
comportamiento en MySQL se verifican manualmente.

### 6.1 Tests unitarios y de controlador

| Test | Qué verifica | RF |
|---|---|---|
| `StatisticsCalculatorTest` | Total, completados y faltantes; `pending = total − completed`; porcentajes 0/100; 1/3 → 33.33/66.67; 2/3 → 66.67/33.33; redondeo `HALF_UP`; total 0 sin división; tres prioridades siempre presentes y en orden; porcentajes de prioridad; etiquetas con `testCasePercentage` y `tagAssignmentPercentage`; `totalTagAssignments` 0; orden por nombre e id; tolerancia ±0.01 en sumas | RF-007 a RF-029, RF-033 |
| `ProjectStatisticsServiceTest` — flujo correcto | Usuario actual del puerto; proyecto por `id + userId`; llamada al puerto de agregados; resultado mapeado; no se escribe nada | RF-002, RF-003, RF-006, RF-007 a RF-023 |
| `ProjectStatisticsServiceTest` — propiedad | Proyecto inexistente o ajeno lanza `ProjectNotFoundException` y no se consultan agregados; también para un usuario `ADMIN` simulado | RF-003, RF-004, RF-040 |
| `ProjectStatisticsServiceTest` — proyecto vacío | No hay test cases: total 0, porcentajes 0.0, prioridades a cero y etiquetas vacías | RF-007 a RF-029 |
| `ProjectStatisticsDtoMapperTest` | Mapea todos los campos; `tagId` → `id`; prioridad a texto en mayúsculas; porcentajes `BigDecimal`; listas vacías como `[]`; no expone `userId` ni `normalizedName` | RF-006, RF-024, RF-033 |
| `ProjectStatisticsRepositoryAdapterTest` | Recuentos total y completados; consulta agrupada por prioridad; consulta agrupada por etiqueta filtrada por proyecto; suma de recuentos para `totalTagAssignments`; resultados vacíos; no se consultan otros proyectos | RF-007 a RF-023, RF-030 a RF-032 |
| `ProjectStatisticsControllerTest` | 200 con el contrato; 400 de `projectId` no numérico; 404 de proyecto; 401 sin token; 405; 406; 500 sin detalles; sin cuerpo de petición; porcentajes como números | RF-001, RF-006, RF-033, RF-036 a RF-043 |
| `ProjectStatisticsEndpointSecurityTest` | La cadena real rechaza sin token y con token inválido (401); `USER` y `ADMIN` acceden; una ruta no listada responde 403; la ruta está cubierta por `/api/projects/**` | RF-001, RF-002, RF-004 |
| `ProjectStatisticsControllerOpenApiTest` | El método tiene `@Operation`, `@SecurityRequirement("bearerAuth")`, `@Tag` y los códigos de respuesta de la spec; el esquema bearer sigue registrado | RF-006 (soporte), RF-039 |
| `GlobalExceptionHandlerTest` (ampliado o verificado) | `ProjectNotFoundException` → 404; tipo de `projectId` inválido → 400; 406; 500 sin detalles; los mensajes 404 son idénticos para inexistente y ajeno | RF-036 a RF-043 |

### 6.2 Verificación manual contra MySQL

| Verificación | Qué comprueba | RF |
|---|---|---|
| Proyecto de prueba con 10 test cases | Total, completados y faltantes coinciden con las filas de `test_cases`; `completed + pending = total`; porcentajes correctos | RF-007 a RF-012 |
| Distribución de prioridades | Los recuentos por `HIGH`, `MEDIUM` y `LOW` coinciden con `GROUP BY priority`; las prioridades sin filas aparecen a cero | RF-013 a RF-018 |
| Etiquetas compartidas | Una etiqueta usada en este proyecto y en otro cuenta solo los test cases de este proyecto; una etiqueta usada solo en otro no aparece | RF-019, RF-020, RF-026 |
| Varias etiquetas por test case | Un test case con dos etiquetas suma en ambos `testCaseCount`; `testCasePercentage` puede superar 100; `tagAssignmentPercentage` suma 100 | RF-019 a RF-025 |
| `totalTagAssignments` | Coincide con `COUNT(*)` de `test_case_tags` unido a los test cases del proyecto | RF-021 |
| Proyecto sin etiquetas | `tagDistribution: []` y `totalTagAssignments: 0` | RF-029 |
| Proyecto sin test cases | Todo a cero, prioridades a cero y etiquetas vacías, sin error de división | RF-007 a RF-029 |
| Redondeo | Un proyecto con 3 test cases y 1 completado devuelve 33.33/66.67; porcentajes de etiquetas como 1/3 → 33.33 | RF-010, RF-011, RF-016, RF-022, RF-023 |
| N+1 | Con el log SQL activado, la petición usa un número acotado de consultas agregadas, no una por test case ni por etiqueta | RF-032 |
| Seguridad y errores | 401 sin token, 403 con rol no autorizado, 404 con proyecto ajeno, 400 con id no numérico, 405, 406 y 500 con `ApiError` | RF-001 a RF-005, RF-036 a RF-043 |
| Esquema y dependencias | `git diff --exit-code -- docs/esquema_creacion_base_datos.sql pom.xml` termina con código 0 | RF-035 |

### 6.3 Cobertura de RF

| RF | Dónde se cubre |
|---|---|
| RF-001 | `SecurityConfig`, `ProjectStatisticsEndpointSecurityTest`, `ProjectStatisticsControllerTest` (401) |
| RF-002 | `CurrentUserProvider`, `ProjectStatisticsServiceTest` |
| RF-003 | `ProjectRepository.findByIdAndUserId`, `ProjectStatisticsServiceTest`, `ProjectStatisticsControllerTest` (404) |
| RF-004 | `SecurityConfig`, `ProjectStatisticsEndpointSecurityTest` (403) |
| RF-005 | `ProjectStatisticsResponse` sin `userId`, `ProjectStatisticsControllerTest` |
| RF-006 | `ProjectStatisticsController`, `ProjectStatisticsService`, `ProjectStatisticsResponse`, `ProjectStatisticsControllerTest` |
| RF-007 a RF-012 | `StatisticsCalculator`, `ProjectStatisticsService`, `ProjectStatisticsServiceTest`, `ProjectStatisticsControllerTest` |
| RF-013 a RF-018 | `StatisticsCalculator`, `StatisticsCalculatorTest`, `ProjectStatisticsServiceTest` |
| RF-019 a RF-029 | `StatisticsCalculator`, `ProjectStatisticsRepositoryAdapter`, `ProjectStatisticsRepositoryAdapterTest`, `ProjectStatisticsServiceTest`, verificación manual de etiquetas compartidas y varias etiquetas |
| RF-030 a RF-032 | `ProjectStatisticsService` (solo lectura), `ProjectStatisticsRepositoryAdapter` (agregados), `ProjectStatisticsRepositoryAdapterTest`, verificación manual de N+1 |
| RF-033 | `StatisticsCalculator` (`BigDecimal`), `ProjectStatisticsDtoMapperTest`, `ProjectStatisticsControllerTest` |
| RF-034 | `ProjectStatisticsController` sin cuerpo ni parámetros, `ProjectStatisticsControllerTest` |
| RF-035 | Revisión de `application.properties`, `pom.xml` y script SQL; verificación manual con `git diff` |
| RF-036 a RF-043 | `GlobalExceptionHandler`, `ProjectStatisticsControllerTest`, `ProjectStatisticsEndpointSecurityTest` |

## 7. Puntos abiertos y supuestos

- **Dos porcentajes de etiquetas:** se mantienen ambos por decisión de
  producto. `testCasePercentage` usa el total de test cases como denominador y
  puede sumar más de 100 %; `tagAssignmentPercentage` usa el total de
  aplicaciones y suma 100 % con tolerancia ±0.01.
- **Serialización de `BigDecimal`:** se usará escala 2; `40.00` y `40.0` son
  equivalentes como número JSON. Los tests comparan valores numéricos, no el
  texto exacto.
- **`totalTagAssignments` por suma de recuentos:** la consulta agrupada por
  etiqueta devuelve todos los pares `(test_case_id, tag_id)` del proyecto; la
  suma de sus recuentos es el total. No hay etiquetas con recuento cero en la
  agrupación.
- **Etiquetas duplicadas por test case:** la PK de `test_case_tags` impide el
  mismo par dos veces; por eso `testCaseCount` y el número de aplicaciones de
  una etiqueta coinciden.
- **Sin paginación de etiquetas:** se devuelven todas las etiquetas aplicadas
  al proyecto. Se acepta que un proyecto con muchas etiquetas genere una
  respuesta grande; el alcance no define límite.
- **Orden de etiquetas:** se ordena en dominio con el orden natural de Java,
  igual que la spec 02, para no depender de la colación de MySQL.
- **Lectura consistente:** `@Transactional(readOnly = true)`; no se añade
  bloqueo optimista ni pesimista porque el endpoint no escribe.
- **`projectId` 0 o negativo:** se trata como inexistente; la búsqueda por
  propietario no devuelve fila y se responde 404.
- **Sin excepciones nuevas:** se reutilizan `ProjectNotFoundException` y los
  handlers existentes; si el handler actual no cubriera 406 o el tipo de
  `projectId`, se amplía, pero no se crea un árbol de excepciones de
  estadísticas.
- **Sin cambios de esquema ni dependencias:** cualquier necesidad de índice
  nuevo o de una tabla de resumen se consultaría antes de implementarla.

## 8. Secuencia de implementación

1. Modelos de dominio (`ProjectStatistics`, `PriorityStatistics`,
   `TagStatistics`, `ProjectStatisticsData`, `PriorityCount`, `TagCount`) y
   `StatisticsCalculator` con `StatisticsCalculatorTest`.
2. Puerto de entrada, puerto de salida, DTOs y `ProjectStatisticsDtoMapper` con
   `ProjectStatisticsDtoMapperTest`.
3. `ProjectStatisticsService` con tests de flujo correcto, propiedad, proyecto
   vacío y errores.
4. Ampliación de `TestCaseJpaRepository` y `TestCaseTagJpaRepository`,
   proyecciones y `ProjectStatisticsRepositoryAdapter` con su test.
5. `ProjectStatisticsController`, anotaciones springdoc y tests de controlador,
   seguridad y OpenAPI; verificación del `GlobalExceptionHandler`.
6. `mvnw.cmd test` en verde, `mvnw.cmd spotless:apply` y verificación manual
   contra MySQL de recuentos, etiquetas compartidas, redondeo y N+1.

## 9. Criterios de finalización

- [ ] El endpoint `GET /api/projects/{projectId}/statistics` responde 200 con
  el contrato de la spec.
- [ ] El propietario sale del JWT; un proyecto inexistente o ajeno responde 404,
  también para `ADMIN`.
- [ ] Completados, faltantes y sus porcentajes son correctos; suman 100.00
  cuando hay test cases y quedan a 0.0 sin ellos.
- [ ] La distribución por prioridad devuelve siempre `HIGH`, `MEDIUM` y `LOW`,
  con recuentos y porcentajes correctos.
- [ ] La distribución por etiquetas incluye solo etiquetas del proyecto y
  devuelve `testCasePercentage` y `tagAssignmentPercentage` con los
  denominadores acordados.
- [ ] `totalTagAssignments` cuenta solo las asociaciones de los test cases del
  proyecto.
- [ ] Las etiquetas se ordenan por nombre e id y no exponen `normalizedName`.
- [ ] Los porcentajes se redondean a 2 decimales con `HALF_UP` y se devuelven
  como números.
- [ ] Las métricas se calculan al vuelo, en una lectura consistente y con
  consultas agregadas sin N+1.
- [ ] Todos los errores usan `ApiError`; el id no numérico da 400, el proyecto
  ajeno o inexistente da 404 y no se devuelven 409 ni 415.
- [ ] `mvnw.cmd test` en verde con tests de calculadora, servicio, mapper,
  adaptador, controlador, seguridad y OpenAPI.
- [ ] Swagger muestra el endpoint con seguridad bearer y su esquema de
  respuesta.
- [ ] No se ha modificado el script SQL ni se han añadido dependencias.
