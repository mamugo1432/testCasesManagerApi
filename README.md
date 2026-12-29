# TestCase Manager — Backend API

Backend REST para **TestCase Manager**, una aplicación para organizar proyectos y gestionar casos de prueba manuales (*test cases*). Permite registrar usuarios, autenticarse con JWT, crear proyectos, mantener test cases con pasos ordenados y etiquetas globales, y consultar estadísticas de testing por proyecto.

![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F?style=flat-square)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36?style=flat-square)
![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL%2015%2B-4169E1?style=flat-square)
![OpenAPI](https://img.shields.io/badge/Docs-OpenAPI%203-85EA2D?style=flat-square)

---

## Tabla de contenidos

- [Alcance del proyecto](#alcance-del-proyecto)
- [Funcionalidades principales](#funcionalidades-principales)
- [Stack tecnológico](#stack-tecnológico)
- [Arquitectura](#arquitectura)
- [Modelo de datos](#modelo-de-datos)
- [Reglas de negocio clave](#reglas-de-negocio-clave)
- [Inicio rápido](#inicio-rápido)
- [Documentación de la API](#documentación-de-la-api)
- [Pruebas y calidad](#pruebas-y-calidad)
- [Documentación del proyecto](#documentación-del-proyecto)
- [Notas de integración y limitaciones conocidas](#notas-de-integración-y-limitaciones-conocidas)

---

## Alcance del proyecto

Este repositorio contiene **únicamente el backend** de TestCase Manager. El frontend (React + TypeScript) definido en el alcance funcional no forma parte de este código.

### En alcance

- Registro e inicio de sesión con JWT y consulta del usuario autenticado.
- Roles `USER` y `ADMIN` (cuenta nueva siempre `USER`; `ADMIN` se asigna manualmente en base de datos).
- Gestión de proyectos propios: crear, listar, consultar y eliminar.
- Límite configurable de proyectos por usuario (10 por defecto).
- Gestión de test cases por proyecto: crear, listar paginado, consultar, reemplazar, cambiar estado y eliminar.
- Pasos ordenados dentro de cada test case: añadir, editar, eliminar y reordenar.
- Etiquetas globales reutilizables con normalización en backend.
- Estadísticas por proyecto: progreso, distribución por prioridad y distribución por etiquetas.
- Documentación interactiva de la API con OpenAPI / Swagger UI.

### Fuera de alcance (versión actual)

- Frontend y despliegue de la aplicación completa.
- Refresh token, logout en servidor, recuperación de contraseña y verificación de email.
- Gestión de cuenta y administración de usuarios.
- Colaboración entre usuarios o asignación de test cases a personas.
- Resultados de ejecución (`PASSED` / `FAILED`), historial, evidencias, comentarios o auditoría.
- Importación / exportación de test cases.
- Gestión independiente de etiquetas globales (listar, renombrar o eliminar).
- Filtros, búsqueda, orden configurable o notificaciones.

El detalle completo está en [`docs/alcance_proyecto.md`](docs/alcance_proyecto.md).

---

## Funcionalidades principales

- **API REST stateless** con autenticación Bearer JWT (HS256) y contraseñas cifradas con BCrypt.
- **Aislamiento por propietario**: cada usuario solo accede a sus propios proyectos y recursos dependientes. Un recurso inexistente o ajeno responde `404`, nunca `403`, para no revelar su existencia; la regla aplica también a `ADMIN`.
- **Arquitectura hexagonal**: dominio, aplicación y adaptadores con puertos de entrada y salida.
- **Etiquetas globales** normalizadas en backend y reutilizadas entre proyectos, con unicidad garantizada en base de datos.
- **Estadísticas calculadas al vuelo** en una transacción de solo lectura, sin valores precalculados ni caché.
- **Errores estructurados** en JSON con un formato común y códigos HTTP coherentes.
- **Validación en backend** con Jakarta Bean Validation y reglas de dominio.
- **OpenAPI 3 / Swagger UI** con esquema de seguridad Bearer.
- **Pruebas automatizadas** con JUnit 5, Mockito y MockMvc.

---

## Stack tecnológico

| Componente | Tecnología / versión |
|---|---|
| Lenguaje | Java 21 |
| Framework | Spring Boot 4.1.1 (Web MVC, Data JPA, Security, Validation) |
| Build | Maven (Maven Wrapper incluido) |
| Base de datos | PostgreSQL 15+ |
| Persistencia | Spring Data JPA / Hibernate (`ddl-auto=none`) |
| Seguridad | Spring Security + JWT (`jjwt 0.12.6`) + BCrypt |
| Mapeo de objetos | MapStruct + Lombok |
| Documentación API | springdoc-openapi (Swagger UI) |
| Formato de código | Spotless + Palantir Java Format |
| Pruebas | JUnit 5, Mockito, MockMvc |

> **Nota:** el runtime usa PostgreSQL. Algunos documentos y comentarios antiguos aún mencionan MySQL; el esquema vigente es [`docs/esquema_creacion_base_datos_postgresql.sql`](docs/esquema_creacion_base_datos_postgresql.sql).

---

## Arquitectura

El backend sigue una **arquitectura hexagonal** con dependencias dirigidas hacia el dominio:

```text
src/main/java/es/test/manager
├── domain/             # Entidades, enums, puertos, excepciones y lógica pura
├── application/        # Casos de uso, DTOs, mappers y validadores
└── infraestructure/    # Adaptadores REST, persistencia JPA, seguridad JWT y configuración
```

**Flujo de una petición:** el filtro JWT valida el token y carga el usuario en el contexto de seguridad; `SecurityFilterChain` autoriza por rol; el controlador delega en un caso de uso; el servicio verifica la propiedad del recurso y aplica las reglas de negocio; los adaptadores de persistencia acceden a la base de datos; `GlobalExceptionHandler` traduce los errores a un JSON común.

Decisiones destacadas:

- Autorización en dos niveles: rol en `SecurityConfig`, propiedad del recurso en cada caso de uso.
- Sin estado en servidor: el JWT es la única credencial.
- Borrados en cascada delegados a la base de datos; las etiquetas globales no se eliminan.
- Esquema controlado por script SQL; Hibernate no crea ni modifica tablas.

---

## Modelo de datos

El modelo relacional se compone de seis entidades:

- **User**: cuentas y roles.
- **Project**: proyectos propiedad de un usuario.
- **TestCase**: casos de prueba de un proyecto.
- **TestStep**: pasos ordenados de un test case.
- **Tag**: etiquetas globales reutilizables.
- **TestCaseTag**: asociación N:M entre test cases y etiquetas.

Relaciones: `User 1—N Project`, `Project 1—N TestCase`, `TestCase 1—N TestStep`, `TestCase N—M Tag` (mediante `TestCaseTag`).

El esquema completo, con columnas, índices y restricciones, está en [`docs/esquema_creacion_base_datos_postgresql.sql`](docs/esquema_creacion_base_datos_postgresql.sql).

---

## Reglas de negocio clave

- **Propiedad:** todos los recursos se resuelven con el id del usuario autenticado. Un recurso inexistente o ajeno responde `404`.
- **Proyectos:** un proyecto solo requiere título; el listado no está paginado y se ordena por creación descendente. Cada usuario puede tener como máximo 10 proyectos (configurable); superar el límite responde `409`.
- **Test cases:** `priority` es `HIGH`, `MEDIUM` o `LOW`; `status` es `IN_PROGRESS` o `COMPLETED`. Al crear siempre empieza en `IN_PROGRESS`. Para pasar a `COMPLETED`, `expectedResult` debe tener contenido no vacío.
- **Listado de test cases:** paginado (`page` base 0, `size` 1–100, 15 por defecto) y ordenado por creación descendente.
- **Pasos:** se numeran desde 1 sin huecos. Se pueden añadir, editar, eliminar y reordenar.
- **Etiquetas:** son globales. El backend recorta espacios, pasa a minúsculas y elimina diacríticos salvo la tilde de la `ñ`; si la etiqueta normalizada ya existe, se reutiliza.
- **Fechas:** `createdAt` se asigna en el servidor y se devuelve como `dd/MM/yyyy`.
- **Estadísticas:** se calculan al vuelo, con porcentajes redondeados a 2 decimales. Un proyecto sin test cases devuelve contadores a cero y listas vacías.

---

## Inicio rápido

### Requisitos previos

- JDK 21.
- Maven 3.9+ o usar el Maven Wrapper incluido (`./mvnw` / `mvnw.cmd`).
- PostgreSQL 15+ accesible.

### 1. Crear la base de datos y aplicar el esquema

```bash
psql -U postgres -c "CREATE DATABASE testcase_manager;"
psql -U postgres -d testcase_manager -f docs/esquema_creacion_base_datos_postgresql.sql
```

### 2. Configurar la conexión y el secreto JWT

Revisa `src/main/resources/application.properties` o sobrescribe los valores con variables de entorno:

- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` para tu PostgreSQL.
- `JWT_SECRET` con un valor de al menos 32 bytes.

Para desarrollo local puedes exportar esas variables antes de arrancar:

```bash
export SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/testcase_manager"
export SPRING_DATASOURCE_USERNAME="postgres"
export SPRING_DATASOURCE_PASSWORD="postgres"
export JWT_SECRET="change-this-dev-secret-0123456789-0123456789-abc"
./mvnw spring-boot:run
```

En Windows (PowerShell), usar `$env:VARIABLE = "valor"` y `.\mvnw.cmd spring-boot:run`.

### 3. Comandos habituales

```bash
./mvnw clean package      # Compilar y empaquetar
./mvnw test               # Ejecutar la suite de tests
./mvnw spotless:apply     # Aplicar formato
java -jar target/manager-0.0.1-SNAPSHOT.jar
```

### 4. URLs útiles

| Recurso | URL |
|---|---|
| API REST | `http://localhost:8080/api` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |

### 5. Docker (opcional)

El repositorio incluye `Dockerfile.txt`. Para construir y ejecutar la imagen:

```bash
docker build -f Dockerfile.txt -t testcase-manager .
docker run --rm -p 8080:8080 \
  -e SPRING_DATASOURCE_URL="jdbc:postgresql://host.docker.internal:5432/testcase_manager" \
  -e SPRING_DATASOURCE_USERNAME="postgres" \
  -e SPRING_DATASOURCE_PASSWORD="postgres" \
  -e JWT_SECRET="change-this-dev-secret-0123456789-0123456789-abc" \
  testcase-manager
```

---

## Documentación de la API

La referencia completa de endpoints, parámetros, cuerpos de petición, respuestas y códigos de error está en **Swagger UI**:

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

Autenticación: obtener un token en `POST /api/auth/login` y enviarlo como `Authorization: Bearer <token>` en el resto de peticiones. En Swagger UI, usar el botón **Authorize** e introducir el token.

Los errores se devuelven con un formato común:

```json
{
  "message": "Datos de entrada inválidos",
  "fields": [
    { "field": "title", "message": "El título es obligatorio" }
  ]
}
```

Códigos HTTP habituales: `400` validación, `401` no autenticado, `403` rol no autorizado, `404` recurso inexistente o ajeno, `409` conflicto (duplicados o límite de proyectos), `500` error interno.

---

## Pruebas y calidad

```bash
./mvnw test
./mvnw spotless:apply
./mvnw spotless:check
```

La suite (40 clases de test) cubre servicios de aplicación, cálculo de estadísticas, normalización de etiquetas, seguridad JWT, mappers, adaptadores de persistencia, controladores REST y manejo global de errores.

---

## Documentación del proyecto

| Documento | Contenido |
|---|---|
| [`docs/alcance_proyecto.md`](docs/alcance_proyecto.md) | Alcance funcional, objetivos y criterios de aceptación |
| [`docs/specs/00-authentication/spec.md`](docs/specs/00-authentication/spec.md) | Autenticación y usuarios |
| [`docs/specs/01-projects/spec.md`](docs/specs/01-projects/spec.md) | Gestión de proyectos |
| [`docs/specs/02-test-cases/spec.md`](docs/specs/02-test-cases/spec.md) | Test cases, pasos y etiquetas |
| [`docs/specs/04-statistics/spec.md`](docs/specs/04-statistics/spec.md) | Estadísticas por proyecto |
| [`docs/esquema_creacion_base_datos_postgresql.sql`](docs/esquema_creacion_base_datos_postgresql.sql) | Esquema SQL vigente |
| [`docs/constitution.md`](docs/constitution.md) | Principios y convenciones de desarrollo |

---

## Notas de integración y limitaciones conocidas

- **CORS:** el backend no define configuración CORS; si el frontend se sirve desde otro origen, añadir CORS o usar un proxy inverso.
- **Límite de proyectos:** la comprobación es *best-effort*; bajo peticiones concurrentes pueden crearse más proyectos que el límite. Reducir el límite no borra proyectos existentes.
- **Etiquetas concurrentes:** si dos peticiones crean la misma etiqueta nueva a la vez, una recibe `409`.
- **Regla `COMPLETED`:** la implementación actual exige `expectedResult` no vacío; el documento de alcance menciona además "al menos un paso", pero la spec 02 y el código no imponen ese mínimo.
- **Pasos:** no hay `DELETE` de paso individual; la eliminación y reordenación se hacen reemplazando la lista en el `PUT` del test case o mediante el endpoint de paso.
- **Etiquetas:** no existe listado, renombrado ni borrado de etiquetas globales.
- **Logout:** no hay endpoint de logout ni revocación de tokens; el cliente descarta el token y este caduca según su expiración.
- **Dockerfile:** el archivo se llama `Dockerfile.txt`; al construir la imagen se omiten los tests (`-DskipTests`).

---

