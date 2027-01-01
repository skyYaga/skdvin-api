# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

REST API backend for skdvin, a tandem skydiving booking system (jumpdays, time slots, customer appointments, tandem masters, video flyers, legacy vouchers). Spring Boot 4.2 / Java 25 / Maven, MongoDB, Auth0 for authentication. Base package: `in.skdv.skdvinbackend`.

## Commands

```bash
./mvnw clean verify                     # build + run all tests (Docker needed, see below)
./mvnw clean verify -Pcoverage          # what CI runs, with JaCoCo coverage (plus SonarCloud)
./mvnw test -Dtest=AppointmentServiceTest                 # one test class
./mvnw test -Dtest=AppointmentServiceTest#testMethodName  # one test method
./mvnw spring-boot:run -Dspring-boot.run.profiles=localdev # run locally on port 8081
```

- **Tests need Docker**: `AbstractSkdvinTest` starts a `mongo:8.0` Testcontainer with a replica set (`@ServiceConnection`) once per JVM (singleton container, so cached Spring contexts stay valid), plus a WireMock server (`wiremock-spring-boot`, `@EnableWireMock`, random HTTP port) that stands in for the Auth0 Management API and its `/oauth/token` endpoint (`auth0.management.url` points at it).
- **Local run** needs MongoDB as a **replica set**, because the app uses Mongo transactions (`MongoTransactionManager`). Start it with `docker compose -f mongo-local/docker-compose.yml up`. The default `DB_URI` is `mongodb://localhost:27017/test?replicaSet=rs0`. It is bound to `spring.mongodb.uri`; Boot 4 no longer reads `spring.data.mongodb.uri`.
- Config comes from env vars in `application.yml` (`AUTH0_*`, `MAIL_*`, `DB_URI`, `SKDVIN_BASEURL`, `SKDVIN_FROM`, `SKDVIN_CORS_ENABLED`, `SKDVIN_CORS_ALLOWED_ORIGINS`). `SKDVIN_CORS_ALLOWED_ORIGINS` is a comma-separated origin list that defaults to `SKDVIN_BASEURL`; entries with `*` are origin patterns, and a bare `*` fails startup. `SKDVIN_BASEURL` is also the base of the mail links. `application-localdev.yml` is gitignored and holds the local dev values.
- API docs: the hand-written spec `src/main/resources/static/docs/openapi.yaml` is served at `/docs/openapi.yaml`. Swagger UI (springdoc) at `/docs/swagger-ui.html` shows that spec (`springdoc.swagger-ui.url`). springdoc's code-derived `/docs/api-docs` stays enabled only because the UI needs it; it is not the reference. Lint the spec with `npx @redocly/cli lint` (CI does too; rules in `redocly.yaml`).
- CI runs on pushes and PRs to `master` and `develop`. Dependabot minor and patch PRs merge automatically. Releases use `maven-release-plugin` and publish to GitHub Packages.
- **Deploy (Fly.io, region `fra` next to Atlas):** on pushes to `master`, the jobs `image`, `deploy-uat` and `deploy-prod` in `maven-build.yml` run after the tests. They build an OCI image with Paketo buildpacks (`./mvnw spring-boot:build-image`, no Dockerfile), push it to GHCR (private, `ghcr.io/skyyaga/skdvin-api:<sha>`), attest it, and deploy **the same digest** to uat and then, after approval in the GitHub environment `prod`, to prod. `.github/scripts/fly-deploy.sh` copies the digest into the app's Fly registry (`registry.fly.io/skdvin-api-<env>`, because Fly can't pull private GHCR images), runs `flyctl deploy` (blue/green, gated on `GET /actuator/health`) and smoke-tests it. Rollback: run `redeploy.yml` with an older digest (each deploy run's summary lists it). App settings are in `fly.uat.toml` / `fly.prod.toml`: always on, 512 MB (thread count 50 and a 64 MB code cache for the memory calculator). Secrets are set with `fly secrets set` and never go in the repo. GitHub needs only `FLY_API_TOKEN` (an app-scoped deploy token) in each environment.

## Architecture

The code is layered: `controller/api` → `service` (interfaces `I*Service`, implementations in `service/impl`) → `repository` (Spring Data Mongo).

**Domain model: appointments live inside jumpdays.** A `Jumpday` (one Mongo document per date) holds a list of `Slot`s (time plus capacities for tandem, picOrVid, picAndVid and handcam), and each `Slot` holds its embedded `Appointment`s. Appointments have no collection of their own. Finding, updating or deleting one means loading or searching the jumpday documents (see `AppointmentService`). Slot availability is computed in `Slot` (the `get*Available()` methods and `isValidForQuery`). picAndVid bookings also use up picOrVid capacity. Appointment IDs are numeric and come from `SequenceRepository`, a counter document updated with `findAndModify`.

**Model packages:**
- `model/common`: `Abstract*` base classes shared by entities and DTOs, plus query/result types (`SlotQuery`, `FreeSlot`, `GroupSlot`).
- `model/entity`: Mongo documents and embedded types.
- `api`, `api.model` (generated, in `target/generated-sources/openapi`): the controller interfaces (one per spec tag, e.g. `JumpdaysApi`) and the API payloads (`*Dto`, e.g. `JumpdayDto`, `JumpdayResultDto`), generated from the spec by `openapi-generator-maven-plugin`. Never edit them; change the spec.
- `model/common/user`: `User`, `UserRole` and `UserListResult`, what `IUserService` works with.
- `model/mapper`: MapStruct mappers between entities and the generated `*Dto`s. `ApiTypeMapper` holds the shared conversions (`LocalTime` ↔ `HH:mm`, `LocalDateTime` ↔ ISO string, `ZoneId` ↔ string, assignment maps keyed by date); the other mappers `use` it. The compiler args set them to the Spring component model with constructor injection, and they work alongside Lombok through `lombok-mapstruct-binding`.

Controllers implement the generated interfaces (mappings, parameters, `@ResponseStatus` and validation come from there; the implementing methods carry only `@Override` and `@PreAuthorize`). They map DTO ↔ entity with these mappers and return the generated envelope, e.g. `new JumpdayResultDto().success(true).payload(...)`; errors return `ErrorResultDto` from `GlobalExceptionAdvice`. Because the generated interfaces are `@Validated` and their return types `@Valid`, responses are bean-validated too.

**Security:** this is an OAuth2 resource server that takes Auth0 JWTs. Authorities are read from the `permissions` claim, which yields `SCOPE_` prefixed strings (constants in `config/Authorities`). Endpoints are protected with `@PreAuthorize("hasAuthority('SCOPE_...')")`. The public endpoints are whitelisted in `SecurityConfig`: `POST /api/appointment`, `GET /api/appointment/slots`, the appointment confirm link, `GET /api/settings/common`, `/docs/**` and `GET /actuator/health` (actuator exposes only `health`, without details). User and role management goes through the Auth0 Management API (`Auth0UserService`, auth0-java 5.x `ManagementApi` built in `Auth0Config`). The SDK gets its token with the client credentials flow (`auth0.management.client-id`/`client-secret`), caches it and renews it before it expires. The API base URL is `auth0.management.url`, which defaults to `https://{domain}/api/v2`. The token endpoint is derived from it. List calls return a `SyncPagingIterable`: use `getItems()` for the requested page only, because iterating it fetches every page.

**Errors and i18n:** services throw the custom exceptions in `exception/` (`NotFoundException`, `InvalidRequestException`, the `ConflictException` subtypes, ...), each carrying an `ErrorMessage` enum. `GlobalExceptionAdvice` maps them to HTTP statuses and resolves the enum's key against `src/main/resources/i18n/messages*.properties`, with locale taken from `Accept-Language` and German as the default. A new `ErrorMessage` needs entries in all three properties files (default, `_de`, `_en`).

**Email uses an outbox:** services don't send mail directly. They save an `OutgoingMail` (`EmailOutboxRepository`) with an `EmailType`, and `task/MailScheduler` sends the open entries every 10 s, marking each `SENT` or `FAILED`. Templates are Thymeleaf HTML in `templates/mail/html/`, with texts in `mail/mail-messages*.properties`. The other `@Scheduled` tasks are `CancelUnconfirmedAppointmentsTask` and `SendAppointmentReminderTask`.

**Scheduling:** `config/SchedulingConfig` enables scheduling and ShedLock (Mongo provider, `shedLock` collection, DB server clock). Every `@Scheduled` method needs a `@SchedulerLock` (name `Class.method`, `lockAtMostFor` well above the longest run, below the interval): two instances may overlap during zero-downtime deploys, and without the lock both would send the same mails. A run that finds the lock held is skipped. `skdvin.scheduling.enabled=false` (env `SKDVIN_SCHEDULING_ENABLED`) turns scheduling off entirely; `AbstractSkdvinTest` does so, because the task tests call the methods directly (`SchedulerLockTest` turns it back on).

**Monitoring:** Sentry (DSN from the environment, so it stays off locally and in tests) collects errors, traces and, via the logback `SentryAppender`, all INFO+ log lines as Sentry Logs. `sentry.monitor-scheduled-tasks` turns every `@Scheduled` method into a Sentry Crons monitor. Sentry can only derive a monitor from `fixedRate` (or `cron`) of one minute or more, not from `fixedDelay`. Use `fixedRate` for new tasks, or add them to `sentry.exclude-scheduled-tasks` (`MailScheduler.send` is excluded because it runs every 10 s). The Sentry free plan allows one monitor, so only `CancelUnconfirmedAppointmentsTask` is monitored. It shares the single scheduler thread with the other tasks, so a stalled scheduler shows up there too.

**Time handling:** the app timezone is `skdvin.timezone` (Europe/Berlin), exposed as a `ZoneId` bean and through `TimezoneService`. Custom Mongo converters in `repository/converter` store `LocalDate`/`LocalTime`. `AppointmentService` keeps a `clock` field that tests override with `ReflectionTestUtils.setField`.

**Migrations:** none. Mongock was removed in the Boot 4 upgrade. Its five old change units had all been applied, and the leftover `mongockChangeLog`/`mongockLock` collections are unused. If a data migration is needed again, add a tool such as Flamingock.

**Jackson 3:** Boot 4 uses Jackson 3 (`tools.jackson.*`, annotations still `com.fasterxml.jackson.annotation`). Jackson 3 doesn't use Lombok's package-private `@Builder` constructor, so deserialized classes need `@NoArgsConstructor`/`@AllArgsConstructor`. `application.yml` keeps the Jackson 2 behaviour of turning `null` for primitive fields into the default value.

**OpenAPI spec is the golden record:** `static/docs/openapi.yaml` describes the API exactly as it behaves, quirks included (listed in its `info.description`). To change the API, change the spec first: the build regenerates the interfaces and models, and the compiler then shows which controller or mapper to adapt. Don't put constraint annotations (`@Pattern`, `@Valid`, ...) on implementing methods: Hibernate Validator forbids redefining the interface's constraints. Every operation needs `operationId` = controller method name, a tag, a summary, a description and `x-required-scopes` (the scopes from `@PreAuthorize`, `[]` plus `security: []` for public operations). Responses use the `Result` envelope via `allOf` wrappers (`JumpdayResult`, ...); errors use `ErrorResult` and the shared `components/responses`.

## Testing conventions

- `OpenApiResponseValidator` (registered by `OpenApiValidationConfig`, imported by `AbstractSkdvinTest`) validates **every MockMvc response** below `/api/` against the spec. It turns the response schema into a strict JSON Schema (networknt, `$ref` inlined, `allOf` merged, `additionalProperties: false`): an unknown path, an undocumented status code, an undocumented field or a wrong type fails the test. Request validation is off. Call real paths (no trailing slash), even in 401 tests.
- `OpenApiSpecTest` checks that spec and controllers have the same operations, operation ids, success status codes and scopes.

- Integration tests use `@SpringBootTest` and extend `AbstractSkdvinTest` (Mongo container, WireMock, mocked `JwtDecoder`). Controller tests add `@AutoConfigureMockMvc`.
- To authenticate a MockMvc request, send `.header("Authorization", MockJwtDecoder.addHeader(Authorities.READ_APPOINTMENTS))`. The mocked decoder turns the token string back into a JWT carrying that permission. A new authority must also be added to `MockJwtDecoder.convertPermission`.
- `ModelMockHelper` builds test jumpdays, appointments, tandem masters and other fixtures.
- Collaborators are mocked with `@MockitoBean` (for example `JavaMailSender` and `ISettingsService`).
