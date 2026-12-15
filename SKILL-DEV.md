---
name: spring-boot-template-kuppakorn
description: Enforces Java 21 LTS, Spring Boot 4.2.x layered architecture, Apache Commons Lang 3 null/empty checks, MapStruct 1.6.3 mapping, RFC 9457 ProblemDetail error handling, MDC structured request logging, memory-safe repository/container defaults, and Instancio 6.2.2 testing standards for the assignment microservice repository. Use whenever creating, modifying, refactoring, or testing code in this repository.
---

# Microservice Development Rules & Engineering Standards (`assignment`)

## 1. Tech Stack & Core Architecture
- **Language & Runtime:** Java 21 LTS (use Java `record` for immutable DTOs and Stream API).
- **Framework:** Spring Boot `4.2.x` (`jakarta.*` namespace, Jackson 3 `tools.jackson.databind.*`).
- **Base Package:** `com.example.assignment`
- **Architecture Style:** Strict Traditional Layered Architecture:
  `Filter` -> `Controller` -> `Service` -> `Mapper` -> `Repository`
- **Mandatory Dependencies & Versions (`pom.xml`):**
  - `spring-boot-starter-web`, `spring-boot-starter-validation`, `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`
  - `org.projectlombok:lombok`
  - `org.apache.commons:commons-lang3` (`3.22.0`)
  - `org.mapstruct:mapstruct` (`1.6.3`) + `org.mapstruct:mapstruct-processor` (`1.6.3`) + `org.projectlombok:lombok-mapstruct-binding` (`0.2.0`)
  - `org.instancio:instancio-junit` (`6.2.2`, scope `test`)
- **Annotation Processor Execution Order (CRITICAL):**
  In `maven-compiler-plugin`, ALWAYS order `<annotationProcessorPaths>` as:
  1. `lombok`
  2. `lombok-mapstruct-binding` (`0.2.0`)
  3. `mapstruct-processor` (`1.6.3`)
  Configure compiler args:
  - `-Amapstruct.defaultComponentModel=spring`
  - `-Amapstruct.unmappedTargetPolicy=ERROR`

---

## 2. Null, Empty & String Handling (`commons-lang3` Standard)
- **NEVER write manual `collection == null || collection.isEmpty()` or `str == null || str.isBlank()` checks.**
- Always use Apache Commons Lang 3 (`3.22.0`):
  - **Collections / Objects:** `ObjectUtils.isEmpty(...)`, `ObjectUtils.isNotEmpty(...)`
  - **Strings:** `StringUtils.isBlank(...)`, `StringUtils.isNotBlank(...)`, `StringUtils.trim(...)`, `StringUtils.trimToNull(...)`, `StringUtils.defaultIfBlank(...)`, `StringUtils.left(...)`

---

## 3. Mapping Layer (`MapStruct 1.6.3`)
- All object transformations between DTOs (`UserRequest`, `UserResponse`) and Domain Entities (`User`) MUST be defined as `@Mapper` interfaces in `mapper/`.
- Configure every mapper with strict compile-time target checking and Spring component integration:
  ```java
  @Mapper(
      componentModel = MappingConstants.ComponentModel.SPRING,
      unmappedTargetPolicy = ReportingPolicy.ERROR
  )
  public interface UserMapper { ... }
  ```
- Normalize request strings via type-safe `@Named` default methods (`@Named("trim")` using `StringUtils.trim` for required fields, `@Named("trimToNull")` using `StringUtils.trimToNull` for optional fields).
- Explicitly ignore unmapped target fields (e.g., `@Mapping(target = "id", ignore = true)` on `toEntity(UserRequest)`).
- Always map outgoing domain entities to immutable Java `record` DTOs (`UserResponse`) so mutable entities never escape the service layer.

---

## 4. API Routing & Input Validation (`controller/`, `dto/`)
- Restrict numeric path variables directly in controller mappings using regex: `/{userId:\\d+}` across `GET`, `PUT`, and `DELETE` endpoints to reject non-numeric or negative IDs consistently with `404 Not Found`.
- Validate all incoming request DTOs (`@Valid @RequestBody UserRequest`) with clear English messages tailored to the dataset patterns:
  - `name` (required): `@NotBlank`, `@Size(min = 2, max = 100)`, `@Pattern("^[\\p{L}\\p{M}.'\\-\\s]+$")` (supports Thai & English letters, spaces, `.`, `-`, `'`).
  - `username` (required): `@NotBlank`, `@Size(min = 3, max = 30)`, `@Pattern("^[a-zA-Z0-9._-]+$")` (no spaces).
  - `email` (required): `@NotBlank`, `@Email`, `@Size(max = 100)`.
  - `phone` (optional): `@Size(max = 30)`, `@Pattern("^$|^[0-9()+.\\-\\s]+(?:\\s*(?:x|ext\\.?)\\s*[0-9]+)?$")`.
  - `website` (optional): `@Size(max = 100)`, `@Pattern("^$|^(https?://)?([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(/.*)?$")`.

---

## 5. Error Handling (`RFC 9457 ProblemDetail`)
- Centralize all exception handling in `exception/GlobalExceptionHandler` (`@Order(Ordered.HIGHEST_PRECEDENCE)`, `@RestControllerAdvice`) with `spring.mvc.problemdetails.enabled: true` in `application.yml`.
- Standard HTTP status & `ProblemDetail` mappings:
  - `MethodArgumentNotValidException` -> `400 Bad Request`, title `"Validation Failed"`, include `validationErrors` (`Map<String, String>`) prioritizing `@NotBlank` when multiple constraints fail on a blank field.
  - `MethodArgumentTypeMismatchException` / `HttpMessageNotReadableException` -> `400 Bad Request`, title `"Bad Request"`.
  - `UserNotFoundException` (`"User not found with id: " + userId`) -> `404 Not Found`, title `"Resource Not Found"`, include `userId`.
  - `NoResourceFoundException` -> `404 Not Found`, title `"Not Found"`.
  - `UserStoreCapacityExceededException` -> `507 Insufficient Storage`, title `"Insufficient Storage"`, include `maxCapacity`.
  - Unhandled `Exception` -> `500 Internal Server Error`, title `"Internal Server Error"`.
- Log all `4xx` / capacity errors at `WARN` level and `5xx` errors at `ERROR` level using key=value format without logging sensitive field values.

---

## 6. Structured Request & Business Action Logging (`filter/`, `application.yml`)
- `filter/RequestLoggingFilter` extends `OncePerRequestFilter` with `@Order(Ordered.HIGHEST_PRECEDENCE)`:
  - Reuse incoming `X-Request-Id` header if `StringUtils.isNotBlank` (trimmed and capped to 64 chars) or generate an 8-character `traceId`.
  - Resolve semantic `action` (`GET_ALL_USERS`, `GET_USER_BY_ID`, `CREATE_USER`, `UPDATE_USER`, `DELETE_USER`).
  - Store `traceId` and `action` in SLF4J `MDC`, echo `X-Request-Id` on the response, and wrap all work after `MDC.put(...)` in `try { ... } finally { ... MDC.clear(); }` so worker threads never leak context.
  - Log `event=http_request_received` (`method`, `uri`, `query`, `clientIp`) and `event=http_request_completed` (`method`, `uri`, `status`, `durationMs`).
- Configure `logging.pattern.console` in `application.yml` with ISO-8601 timestamps and MDC fields:
  `%d{yyyy-MM-dd'T'HH:mm:ss.SSSXXX} %-5level [${spring.application.name:assignment},%X{traceId:-NO_TRACE},%X{action:-SYSTEM}] [%thread] %logger{36} - %msg%n`
- Log write operations in `UserServiceImpl` (`event=user_created`, `event=user_updated`, `event=user_deleted`) at `INFO` level with `userId` only (never log PII).

---

## 7. Data Seeding, Memory Safety & Container Defaults
- **Startup Seeding (`config/UserDataSeeder`):**
  - Implement `ApplicationRunner` using `RestClient` + `SimpleClientHttpRequestFactory` with 2-second connect timeout and 3-second read timeout.
  - Verify `response.getStatusCode() == HttpStatus.OK && ObjectUtils.isNotEmpty(users)`.
  - Wrap remote fetch in `try-catch`: on timeout, non-200 status, empty payload, or network error, log `WARN` and seed 3 local fallback records without failing startup.
- **In-Memory Store Safety (`repository/InMemoryUserRepository`):**
  - Enforce configurable max capacity (`app.user-store.max-capacity: 10000` in `application.yml`), throwing `UserStoreCapacityExceededException` when exceeded on new inserts.
  - Advance `AtomicLong` sequence in `save`/`saveAll` via `idGenerator.updateAndGet(curr -> Math.max(curr, id))` to prevent ID collisions.
  - Return defensive copies (`copyOf(...)`) from all read/write methods so internal mutable `User` instances cannot be mutated externally.
- **Container JVM Flags (`Dockerfile`):**
  - Run with `-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/tmp/heapdump.hprof` as a non-root user.

---

## 8. Testing Standards (`Instancio 6.2.2` & JUnit 5)
- Use `@ExtendWith(InstancioExtension.class)` and shared lenient `Model` factories in `testutil/UserTestModels.java` for generating valid `User`, `UserRequest`, and `UserResponse` test fixtures.
- For MapStruct unit tests (`UserServiceTest`, `UserMapperTest`), obtain the generated mapper via `Mappers.getMapper(UserMapper.class)`.
- For controller slice tests (`UserControllerTest`), use `@WebMvcTest(UserController.class)` (from `spring-boot-starter-webmvc-test`), `@MockitoBean`, and `tools.jackson.databind.ObjectMapper`.
- Always verify changes with `./mvnw clean test` (JDK 21) before finishing.
