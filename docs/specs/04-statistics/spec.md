# Spec 04 — Estadísticas por proyecto

## Contexto y objetivo

TestCase Manager ya permite crear proyectos, test cases, pasos y etiquetas.
Falta la vista que permita entender el progreso y la distribución del testing
de cada proyecto. Esta spec define un único endpoint de solo lectura que
devuelve tres bloques de información: test cases completados y faltantes,
distribución de test cases por prioridad y distribución de etiquetas.

La distribución de etiquetas se ofrece con dos lecturas complementarias:

1. **Porcentaje sobre el total de test cases del proyecto**, que conserva la
   fórmula del alcance (§3.7 B) y puede sumar más del 100 % porque un test case
   puede tener varias etiquetas.
2. **Porcentaje sobre el total de aplicaciones de etiquetas del proyecto**, que
   indica el peso relativo de cada etiqueta dentro de todas las asociaciones
   etiqueta–test case y suma el 100 %.

Los datos se calculan siempre al vuelo a partir del esquema existente; no se
guardan valores precalculados, no se añade caché y no se modifica la base de
datos. El frontend usará esta respuesta para representar los indicadores
circulares; el renderizado y la disposición visual quedan fuera de esta spec.
La normalización y la gestión de etiquetas ya están cubiertas por la spec 02.

## Usuarios / actores

- **Usuario autenticado (`USER` o `ADMIN`)**: consulta las estadísticas de sus
  propios proyectos. En esta funcionalidad no hay diferencias de permisos entre
  roles.
- **Visitante no autenticado**: no puede acceder al endpoint; recibe 401.
- **Backend**: valida la petición, resuelve el proyecto por propietario, agrega
  los datos y devuelve la respuesta estructurada.

## Historias de usuario

- H1: Como usuario autenticado quiero ver cuántos test cases están completados y
  cuántos faltan para conocer el progreso del proyecto.
- H2: Como usuario autenticado quiero ver la distribución de los test cases por
  prioridad para saber en qué se está centrando el testing.
- H3: Como usuario autenticado quiero ver qué porcentaje de los test cases del
  proyecto usa cada etiqueta para entender su cobertura.
- H4: Como usuario autenticado quiero ver el peso relativo de cada etiqueta
  dentro de todas las etiquetas aplicadas al proyecto para conocer cuáles se
  usan más.
- H5: Como usuario autenticado quiero que las estadísticas solo incluyan mi
  proyecto y nunca datos de proyectos ajenos.
- H6: Como usuario autenticado quiero que un proyecto sin test cases muestre
  estadísticas a cero, sin errores de división entre cero.
- H7: Como usuario autenticado quiero recibir errores claros cuando el proyecto
  no exista o el identificador no sea válido.

## Requisitos funcionales (criterios de aceptación en EARS)

### Contrato de API

| Método | Ruta | Autenticación | Cuerpo | Respuesta correcta | Errores |
|---|---|---|---|---|---|
| GET | `/api/projects/{projectId}/statistics` | Bearer JWT (`USER`/`ADMIN`) | — | 200 `ProjectStatisticsResponse` | 400, 401, 403, 404, 405, 406, 500 |

El endpoint es de solo lectura: no recibe cuerpo, no admite filtros, no se
pagina y no se define ningún parámetro de consulta. El proyecto sale de la ruta
y se resuelve por `projectId + userId` del usuario autenticado.

**Ejemplo de respuesta**

```json
{
  "totalTestCases": 10,
  "completedTestCases": 4,
  "pendingTestCases": 6,
  "completedPercentage": 40.0,
  "pendingPercentage": 60.0,
  "priorityDistribution": [
    { "priority": "HIGH", "testCaseCount": 5, "percentage": 50.0 },
    { "priority": "MEDIUM", "testCaseCount": 3, "percentage": 30.0 },
    { "priority": "LOW", "testCaseCount": 2, "percentage": 20.0 }
  ],
  "totalTagAssignments": 15,
  "tagDistribution": [
    {
      "id": 1,
      "name": "backend",
      "testCaseCount": 6,
      "testCasePercentage": 60.0,
      "tagAssignmentPercentage": 40.0
    },
    {
      "id": 2,
      "name": "frontend",
      "testCaseCount": 4,
      "testCasePercentage": 40.0,
      "tagAssignmentPercentage": 26.67
    },
    {
      "id": 3,
      "name": "Regresión",
      "testCaseCount": 5,
      "testCasePercentage": 50.0,
      "tagAssignmentPercentage": 33.33
    }
  ]
}
```

**Campos de `ProjectStatisticsResponse`**

| Campo | Tipo | Observaciones |
|---|---|---|
| `totalTestCases` | number | Total de test cases del proyecto |
| `completedTestCases` | number | Test cases con estado `COMPLETED` |
| `pendingTestCases` | number | Test cases con estado `IN_PROGRESS` (faltantes) |
| `completedPercentage` | number | Porcentaje de completados sobre el total |
| `pendingPercentage` | number | Porcentaje de faltantes; complementario del anterior |
| `priorityDistribution` | array | Siempre `HIGH`, `MEDIUM` y `LOW`, en ese orden |
| `totalTagAssignments` | number | Total de asociaciones etiqueta–test case del proyecto |
| `tagDistribution` | array | Etiquetas aplicadas al menos a un test case del proyecto |

**Elemento de `priorityDistribution`**

| Campo | Tipo | Observaciones |
|---|---|---|
| `priority` | string | `HIGH`, `MEDIUM` o `LOW`, en mayúsculas |
| `testCaseCount` | number | Test cases del proyecto con esa prioridad |
| `percentage` | number | Porcentaje sobre el total de test cases del proyecto |

**Elemento de `tagDistribution`**

| Campo | Tipo | Observaciones |
|---|---|---|
| `id` | number | Identificador global de la etiqueta |
| `name` | string | Nombre visible persistido de la etiqueta |
| `testCaseCount` | number | Test cases del proyecto que tienen la etiqueta |
| `testCasePercentage` | number | Porcentaje sobre el total de test cases del proyecto |
| `tagAssignmentPercentage` | number | Porcentaje sobre el total de aplicaciones de etiquetas |

### Autenticación y propiedad

- **RF-001** — EL SISTEMA exigirá un token JWT válido en el endpoint de
  estadísticas. SI el token falta, no es válido o ha caducado, ENTONCES
  responderá 401 con `ApiError` y el mensaje «No autenticado».
- **RF-002** — EL SISTEMA obtendrá el id del usuario autenticado del contexto de
  seguridad (claims del JWT), nunca de la URL ni del cuerpo de la petición.
- **RF-003** — EL SISTEMA resolverá el proyecto por `projectId` y el `userId`
  del usuario autenticado. SI el proyecto no existe o pertenece a otro usuario,
  ENTONCES responderá 404 con «Proyecto no encontrado», también para `ADMIN`.
- **RF-004** — El endpoint exigirá rol `USER` o `ADMIN` en
  `SecurityFilterChain`. SI el rol no está autorizado, ENTONCES responderá 403.
- **RF-005** — EL SISTEMA no expondrá `userId` ni datos de otros proyectos; solo
  devolverá las métricas del proyecto solicitado.

### Test cases completados y faltantes

- **RF-006** — CUANDO un usuario autenticado solicite
  `GET /api/projects/{projectId}/statistics` de un proyecto propio, EL SISTEMA
  responderá 200 con `ProjectStatisticsResponse`.
- **RF-007** — EL SISTEMA calculará `totalTestCases` como el número total de
  test cases del proyecto, incluidos los que no tienen etiquetas.
- **RF-008** — EL SISTEMA calculará `completedTestCases` como el número de test
  cases del proyecto con estado `COMPLETED`.
- **RF-009** — EL SISTEMA calculará `pendingTestCases` como el número de test
  cases del proyecto con estado `IN_PROGRESS`. Como solo existen dos estados,
  `pendingTestCases = totalTestCases - completedTestCases`.
- **RF-010** — EL SISTEMA calculará `completedPercentage` como
  `completedTestCases / totalTestCases × 100`, redondeado a 2 decimales con
  `HALF_UP`. SI `totalTestCases` es 0, ENTONCES `completedPercentage` será
  `0.0`.
- **RF-011** — EL SISTEMA calculará `pendingPercentage` como
  `100.00 - completedPercentage` cuando `totalTestCases` sea mayor que 0, para
  que ambos porcentajes sumen exactamente `100.00`. SI `totalTestCases` es 0,
  ENTONCES `pendingPercentage` será `0.0`.
- **RF-012** — EL SISTEMA garantizará que
  `completedTestCases + pendingTestCases = totalTestCases` en toda respuesta.
  No se contabilizarán estados distintos de `IN_PROGRESS` y `COMPLETED`.

### Distribución por prioridad

- **RF-013** — EL SISTEMA devolverá `priorityDistribution` con exactamente tres
  elementos, en el orden `HIGH`, `MEDIUM`, `LOW`, aunque alguno tenga cero test
  cases.
- **RF-014** — Cada elemento de `priorityDistribution` contendrá `priority`,
  `testCaseCount` y `percentage`.
- **RF-015** — EL SISTEMA calculará `testCaseCount` como el número de test cases
  del proyecto con esa prioridad.
- **RF-016** — EL SISTEMA calculará `percentage` como
  `testCaseCount / totalTestCases × 100`, redondeado a 2 decimales con
  `HALF_UP`. SI `totalTestCases` es 0, ENTONCES los tres porcentajes serán
  `0.0`.
- **RF-017** — Como la prioridad es obligatoria, la suma de los tres
  `testCaseCount` será igual a `totalTestCases`, y la suma de los tres
  porcentajes será `100.00` con una tolerancia de ±0.01 por redondeo.
- **RF-018** — EL SISTEMA devolverá `priority` en mayúsculas (`HIGH`, `MEDIUM`,
  `LOW`) y no admitirá otros valores.

### Distribución por etiquetas

- **RF-019** — EL SISTEMA incluirá en `tagDistribution` solo las etiquetas
  aplicadas al menos a un test case del proyecto. Las etiquetas usadas solo en
  otros proyectos no aparecerán.
- **RF-020** — EL SISTEMA calculará `testCaseCount` como el número de test cases
  distintos del proyecto que tienen esa etiqueta. Si una etiqueta se comparte
  con otros proyectos, solo se contarán los test cases de este proyecto.
- **RF-021** — EL SISTEMA calculará `totalTagAssignments` como la suma de todas
  las asociaciones etiqueta–test case de los test cases del proyecto. Cada par
  `(testCaseId, tagId)` cuenta una sola vez y no se incluyen asociaciones de
  otros proyectos. Los test cases sin etiquetas no aportan asociaciones.
- **RF-022** — EL SISTEMA calculará `testCasePercentage` como
  `testCaseCount / totalTestCases × 100`, redondeado a 2 decimales con
  `HALF_UP`. Este porcentaje puede superar el 100 % y su suma puede superar el
  100 % porque un test case puede tener varias etiquetas. SI `totalTestCases`
  es 0, ENTONCES `tagDistribution` será `[]`.
- **RF-023** — EL SISTEMA calculará `tagAssignmentPercentage` como
  `testCaseCount / totalTagAssignments × 100`, redondeado a 2 decimales con
  `HALF_UP`. La suma de estos porcentajes será `100.00` con una tolerancia de
  ±0.01 por redondeo. SI `totalTagAssignments` es 0, ENTONCES
  `tagDistribution` será `[]` y no se realizará ninguna división.
- **RF-024** — Cada elemento de `tagDistribution` contendrá `id`, `name`,
  `testCaseCount`, `testCasePercentage` y `tagAssignmentPercentage`.
- **RF-025** — EL SISTEMA ordenará `tagDistribution` por `name` ascendente y, en
  caso de empate, por `id` ascendente. `name` será el nombre visible persistido;
  no se expondrá `normalizedName`.
- **RF-026** — EL SISTEMA no agrupará etiquetas por nombre visible ni por
  nombre normalizado: cada fila de `tags` es una etiqueta independiente y
  `id` es su identificador global.
- **RF-027** — Los test cases sin etiquetas contarán en `totalTestCases` y en
  las métricas de estado y prioridad, pero no en `totalTagAssignments` ni en
  `tagDistribution`.
- **RF-028** — EL SISTEMA no paginará ni limitará `tagDistribution`: devolverá
  todas las etiquetas aplicadas a los test cases del proyecto.
- **RF-029** — SI no hay etiquetas aplicadas en el proyecto, ENTONCES
  `tagDistribution` será `[]` y `totalTagAssignments` será `0`.

### Cálculo, consistencia y contrato

- **RF-030** — EL SISTEMA calculará todas las métricas al vuelo a partir de
  `test_cases`, `test_case_tags` y `tags`; no almacenará valores precalculados
  ni usará caché.
- **RF-031** — EL SISTEMA obtendrá todas las métricas de una misma lectura
  consistente, en una transacción de solo lectura, para que la respuesta no
  mezcle estados diferentes del proyecto.
- **RF-032** — EL SISTEMA usará consultas agregadas filtradas por `project_id`,
  sin cargar todos los test cases en memoria y sin N+1.
- **RF-033** — Los recuentos serán enteros no negativos. Los porcentajes serán
  números JSON entre 0 y 100 con hasta 2 decimales; no se devolverán como
  cadenas.
- **RF-034** — El endpoint no tendrá cuerpo de petición, no admitirá
  `Content-Type` de escritura y no definirá parámetros de consulta, filtros,
  búsqueda, orden configurable ni paginación.
- **RF-035** — EL SISTEMA no modificará el esquema SQL: no se crean tablas,
  columnas, índices, triggers ni restricciones, y no se añaden dependencias.
- **RF-036** — SI `projectId` no es un número entero válido, ENTONCES responderá
  400 con `ApiError`.
- **RF-037** — SI `projectId` es 0 o negativo y el resto de la petición es
  válida, ENTONCES se tratará como inexistente y responderá 404.

### Errores y validación

- **RF-038** — EL SISTEMA devolverá todos los errores con `ApiError`
  (`message` y `fields`), sin stack traces ni detalles internos.
- **RF-039** — Los códigos HTTP serán: 400 para `projectId` no numérico; 401
  para token ausente, inválido o caducado; 403 para rol no autorizado; 404 para
  proyecto inexistente o ajeno; 405 para método no soportado; 406 para `Accept`
  no aceptable; 500 para error no controlado con mensaje genérico.
- **RF-040** — Los mensajes 404 serán genéricos e idénticos para proyecto
  inexistente y ajeno: «Proyecto no encontrado».
- **RF-041** — El 401 usará «No autenticado»; el 403, «No tienes permisos para
  acceder a este recurso»; el 405, «Método HTTP no soportado»; el 406, «Tipo de
  contenido no aceptable»; el 500, «Error interno del servidor».
- **RF-042** — EL SISTEMA no devolverá 409 ni 415 en este endpoint, porque no
  recibe cuerpo ni modifica datos.
- **RF-043** — Los mensajes de error y validación se escribirán en español; los
  identificadores, clases y paquetes, en inglés.

## Requisitos no funcionales

- **Seguridad**: API stateless con JWT; la autorización por rol se centraliza en
  `SecurityFilterChain` y la propiedad del proyecto se comprueba en el caso de
  uso. Un proyecto inexistente o ajeno responde 404, nunca 403, también para
  `ADMIN`; no se expone `userId` ni información de otros proyectos.
- **Consistencia**: todas las métricas se calculan en una única transacción de
  solo lectura y reflejan el mismo estado del proyecto. No se mezclan datos de
  otros proyectos.
- **Rendimiento**: se usan consultas agregadas (`COUNT`, `GROUP BY`) filtradas
  por `project_id`, sin N+1 y sin cargar test cases ni pasos en memoria. Se
  apoyan en `idx_test_cases_project_id`, `idx_test_cases_project_status`,
  `idx_test_cases_project_priority` e `idx_test_case_tags_tag_id`. No se añaden
  índices nuevos.
- **Contrato**: JSON con nombres en camelCase (`totalTestCases`,
  `completedPercentage`, `testCasePercentage`, `tagAssignmentPercentage`);
  recuentos como números enteros; porcentajes como números con hasta 2
  decimales; listas vacías como `[]`, no `null`.
- **Arquitectura**: hexagonal; `domain/` y `application/` no importan de
  `infrastructure/`; las fórmulas viven en dominio/aplicación, nunca en el
  controlador. La persistencia expone consultas agregadas por puerto y el
  adaptador las implementa con Spring Data.
- **Validación**: siempre en backend; el `projectId` de la ruta se recibe como
  `Long` y un valor no convertible se traduce a 400 con `ApiError`.
- **Documentación**: el endpoint se documenta con springdoc y aparece en Swagger
  con seguridad bearer y su esquema de respuesta.
- **Pruebas**: tests unitarios con JUnit 5 y Mockito y tests de controlador con
  MockMvc; `mvn test` en verde. Se cubren fórmulas, redondeo, división entre
  cero, proyecto vacío, propiedad, errores y contrato.
- **Idioma**: mensajes de error y validación en español; identificadores,
  clases y paquetes en inglés; la spec en español.
- **Base de datos**: no se modifica el script SQL. No se guardan estadísticas ni
  valores derivados; se recalculan en cada petición.

## Dependencias con otras specs

- **Spec 00 — Autenticación**: aporta el JWT, los roles `USER`/`ADMIN` y el
  usuario autenticado del contexto de seguridad.
- **Spec 01 — Proyectos**: aporta la propiedad del proyecto y el 404 para
  proyectos ajenos o inexistentes.
- **Spec 02 — Test cases y etiquetas**: aporta `status`, `priority`, las
  asociaciones `test_case_tags` y las etiquetas globales reutilizables. Esta
  spec no modifica su contrato.
- **Spec 03 — Etiquetas**: no requiere trabajo nuevo; la normalización y la
  gestión de etiquetas ya están cubiertas por la spec 02.

## Casos límite

- Proyecto sin test cases: 200 con `totalTestCases: 0`,
  `completedTestCases: 0`, `pendingTestCases: 0`, `completedPercentage: 0.0`,
  `pendingPercentage: 0.0`, las tres prioridades a 0 y `0.0`, y
  `tagDistribution: []` con `totalTagAssignments: 0`.
- Todos los test cases completados: `completedPercentage: 100.0` y
  `pendingPercentage: 0.0`.
- Ningún test case completado: `completedPercentage: 0.0` y
  `pendingPercentage: 100.0`.
- 1 de 3 completados: `completedPercentage: 33.33` y
  `pendingPercentage: 66.67`.
- 2 de 3 completados: `completedPercentage: 66.67` y
  `pendingPercentage: 33.33`.
- Prioridad sin test cases: aparece con `testCaseCount: 0` y
  `percentage: 0.0`.
- Suma de porcentajes de prioridad: puede quedar en `99.99` o `100.01` por
  redondeo independiente; se acepta.
- Etiqueta aplicada a todos los test cases del proyecto:
  `testCasePercentage: 100.0`.
- Etiqueta aplicada a un solo test case de diez: `testCasePercentage: 10.0`.
- Varias etiquetas en un mismo test case: el test case cuenta en cada
  `testCaseCount`; la suma de `testCasePercentage` puede superar el 100 %.
- Todas las etiquetas aplicadas solo una vez: cada `testCaseCount` es 1 y
  `tagAssignmentPercentage = 100 / totalTagAssignments`.
- Etiqueta usada solo en otros proyectos: no aparece en `tagDistribution` ni en
  `totalTagAssignments`.
- Etiqueta compartida con otros proyectos: solo cuentan los test cases del
  proyecto consultado.
- Test case sin etiquetas: cuenta en `totalTestCases` y en estado/prioridad,
  pero no en `totalTagAssignments`.
- Proyecto sin etiquetas aplicadas: `tagDistribution: []` y
  `totalTagAssignments: 0`.
- Etiqueta con nombre visible con mayúsculas o tildes: se devuelve el nombre
  persistido y el orden usa `name` ascendente.
- Proyecto inexistente, ajeno, con id 0 o negativo: 404 con «Proyecto no
  encontrado», también para `ADMIN`.
- `projectId` no numérico (`/api/projects/abc/statistics`): 400 con `ApiError`.
- Token ausente, inválido o caducado: 401. Rol no autorizado: 403.
- Método no soportado: 405. `Accept` no aceptable: 406.
- Error no controlado: 500 con mensaje genérico, sin detalles internos.
- Proyecto con muchas etiquetas: se devuelven todas en una sola respuesta, sin
  paginación.
- Cambios concurrentes durante la petición: la lectura consistente devuelve una
  única instantánea; no se garantiza reflejar cambios posteriores.

## Fuera de alcance

- Estadísticas globales, multi-proyecto o por usuario.
- Filtros por fecha, etiqueta, prioridad o estado; búsqueda y orden configurable.
- Series temporales, tendencias, evolución histórica, comparaciones entre
  periodos y gráficos de líneas o barras.
- Histórico de ejecuciones, resultados `PASSED`/`FAILED`, evidencias o adjuntos.
- Valores precalculados, materialized views, tablas de resumen o caché.
- Exportación de estadísticas a CSV, PDF u otros formatos.
- Gestión de etiquetas (crear, listar, renombrar o eliminar) y pantalla de
  administración de etiquetas.
- Renderizado de los indicadores circulares, disposición visual del dashboard y
  diseño del frontend.
- Paginación o límite del número de etiquetas devueltas.
- Cambios en el esquema SQL, triggers, índices o restricciones nuevas.
- Nuevas dependencias.
- Roles y permisos más allá de `USER`/`ADMIN`.

## Criterios de finalización

- [ ] El endpoint `GET /api/projects/{projectId}/statistics` responde 200 con
  `ProjectStatisticsResponse` y el contrato definido (RF-006).
- [ ] El propietario se obtiene del JWT y no de la URL ni del cuerpo (RF-002).
- [ ] Un proyecto inexistente o ajeno responde 404 con «Proyecto no
  encontrado», también para `ADMIN` (RF-003, RF-040).
- [ ] `totalTestCases`, `completedTestCases` y `pendingTestCases` son correctos
  y `completed + pending = total` (RF-007, RF-008, RF-009, RF-012).
- [ ] `completedPercentage` y `pendingPercentage` usan la fórmula acordada,
  suman `100.00` cuando hay test cases y valen `0.0` sin test cases (RF-010,
  RF-011).
- [ ] `priorityDistribution` devuelve siempre `HIGH`, `MEDIUM` y `LOW`, con
  recuentos y porcentajes correctos, ceros incluidos (RF-013 a RF-018).
- [ ] `tagDistribution` solo incluye etiquetas aplicadas a test cases del
  proyecto y no etiquetas usadas solo en otros proyectos (RF-019, RF-020,
  RF-026).
- [ ] `totalTagAssignments` cuenta todas las asociaciones etiqueta–test case del
  proyecto y ninguna de otros proyectos (RF-021).
- [ ] `testCasePercentage` se calcula sobre el total de test cases y puede sumar
  más de 100 % (RF-022).
- [ ] `tagAssignmentPercentage` se calcula sobre `totalTagAssignments` y suma
  `100.00` con tolerancia ±0.01 (RF-023).
- [ ] Las etiquetas se ordenan por `name ASC, id ASC` y no exponen
  `normalizedName` (RF-024, RF-025).
- [ ] Un proyecto sin test cases devuelve todo a cero y `tagDistribution: []`,
  sin divisiones entre cero (RF-029, casos límite).
- [ ] Los porcentajes se redondean a 2 decimales con `HALF_UP` y se devuelven
  como números JSON (RF-033).
- [ ] Las métricas se calculan al vuelo, en una lectura consistente y con
  consultas agregadas sin N+1 (RF-030, RF-031, RF-032).
- [ ] Todos los errores usan `ApiError`; `projectId` no numérico da 400,
  inexistente o ajeno da 404, y no se devuelven 409 ni 415 (RF-036 a RF-042).
- [ ] `mvn test` en verde con tests unitarios de servicio, agregados y
  controlador, incluidos redondeo, proyecto vacío y propiedad.
- [ ] Swagger muestra el endpoint con seguridad bearer y su esquema de respuesta.
- [ ] No se ha modificado el script SQL ni se han añadido dependencias
  (RF-035).

## Decisiones cerradas

- Se expone un único endpoint de solo lectura,
  `GET /api/projects/{projectId}/statistics`, en lugar de tres endpoints
  separados, para que todas las métricas se calculen sobre el mismo estado.
- «Faltantes» significa test cases en estado `IN_PROGRESS`; los dos únicos
  estados existentes son `IN_PROGRESS` y `COMPLETED`.
- `pendingPercentage` es el complemento exacto de `completedPercentage` cuando
  hay test cases, para que sumen `100.00`.
- La distribución por prioridad incluye siempre las tres prioridades, aunque
  tengan cero test cases, para que el dashboard muestre un conjunto estable de
  indicadores.
- La distribución de etiquetas ofrece dos porcentajes por etiqueta:
  `testCasePercentage` sobre el total de test cases del proyecto (fórmula del
  alcance §3.7 B) y `tagAssignmentPercentage` sobre el total de aplicaciones de
  etiquetas. El primero puede superar el 100 %; el segundo suma el 100 %.
- `testCaseCount` es el mismo numerador para ambos porcentajes: número de test
  cases distintos del proyecto que tienen la etiqueta.
- Las etiquetas se ordenan por `name ASC, id ASC`; se devuelve el nombre visible
  persistido y no se expone `normalizedName`.
- Los porcentajes se redondean a 2 decimales con `HALF_UP`; se acepta una
  desviación de ±0.01 en las sumas de prioridades y de etiquetas.
- Las estadísticas se calculan al vuelo; no se guardan, no se cachean y no se
  modifican el esquema ni las dependencias.
- El renderizado de los indicadores circulares es responsabilidad del frontend.

## Dudas abiertas

Ninguna duda de producto que bloquee la implementación. El detalle técnico
(consultas agregadas, clases, DTOs y mappers) se cerrará en `plan.md`.
