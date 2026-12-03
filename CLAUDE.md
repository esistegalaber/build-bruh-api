# CLAUDE.md

Spring Boot 4.2 (Java 25) REST API, backed by PostgreSQL 18 with Flyway. Tests are Spock specs (Groovy) on Testcontainers. Build, test and run: see `README.md`.

Layers (`com.egalaber.buildbruh`): `api.v1.impl` (controllers) → `core.service` (+ static mappers in `core.mapping`) → `core.repository` → `core.domain` (entities). The auth domain (users, Teams, memberships and tokens) lives apart from `core`, in `auth.domain` / `auth.repository` / `auth.service`.

## Gotchas

- **Contract first.** `src/main/resources/openapi/build-bruh-api.yaml` generates the endpoint interfaces (`api.v1`) and the `I*` model records (`api.model`). Never edit or hand-write them, and put no logic in them. Change the contract, run `./mvnw generate-sources`, then implement what the compiler asks for. The UI's user contract, `src/main/resources/auth-openapi/build-bruh-user.yaml` (→ `auth.api` / `auth.api.model`), works the same way, but is not served and is only for the UI; keep it out of `openapi/`.
- **Record constructor order is the contract's property order.** Mappers call constructors positionally, so reordering properties can silently swap arguments of the same type. Hand over copies of collections, never Hibernate's persistent ones.
- **Every schema change is a new migration in `db/migration`,** and updates `SchemaNamesSpec`. Hibernate only validates (`ddl-auto=validate`). Never edit an existing migration: installed databases checksum it.
- **Build queries by composing `Specification`s** in `*Specs` classes, not derived query methods or JPQL.
- **Entities:** Lombok `@Getter`/`@Setter` only, never `@Data` or `@EqualsAndHashCode`.
- **`testdata.sql`:** add new tables to its delete list in FK-safe order. Comments must be `-- …`, never `# …`: a `#` comment swallows the next statement.
- **Specs import `ApiModels` factories by explicit static import, never a wildcard.** Sonar flags the wildcard as unused, and removing it breaks the specs at runtime.
- **`BaseRestSpec` boots on the real port 8080.** If something else holds it, run `SERVER_PORT=18080 ./mvnw verify`.
- Use `./mvnw clean verify` after moving migrations: stale files in `target/` break runs.
- **Run `./mvnw spotless:apply` before committing Java or Groovy changes.** `verify` fails on unformatted files, and on wildcard imports in Java, which `spotless:apply` can't fix: replace them by hand.
- Errors: throw subclasses of `BuildBruhException`, and document each 400/401/404 in the contract.
- **`/api/auth/` is outside the public contract.** Those are Spring Security's own OAuth2 endpoints (GitHub sign-in), not generated and not in `build-bruh-api.yaml`. The exceptions are `/api/auth/user` and `/api/auth/token` (with what is below it), from the user contract: they require sign-in (an empty `401` otherwise); everything else under `/api/auth/` is `permitAll`.
- **`/api/v1/**` needs a Team credential,** resolved by `auth.TeamCredentialFilter`: `Authorization: Bearer <token>` (it alone decides when present), or a session plus `X-Build-Bruh-Team: <organisation login>`. Every refusal is a `401` `IExceptionInfo` (key `unauthorized`) written by the filter, and logs one DEBUG line. Code asks for the request's Team with `auth.service.CurrentTeam`. Everything else (health, Swagger UI, `/openapi/*.yaml`) stays permitted. REST specs send the test token of `testdata.sql` by default (`BaseRestSpec.anonymous()` sends none); `BaseGitHubSignInSpec` empties the auth tables, so those specs sign in.
- **CSRF is off on purpose** (`auth.SecurityConfig`): instead the session cookie is `SameSite=Lax` (`application.properties`), creating a token accepts only `application/json`, and a session request to `/api/v1` needs the custom `X-Build-Bruh-Team` header, which a cross-site form can't send. Revisit it when a session grants anything that a cross-site form or a simple request could do.
