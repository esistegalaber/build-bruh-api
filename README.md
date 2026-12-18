# Build Bruh

[![Check](https://github.com/esistegalaber/build-bruh-api/actions/workflows/check.yml/badge.svg?branch=main)](https://github.com/esistegalaber/build-bruh-api/actions/workflows/check.yml)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=esistegalaber_build-bruh-api&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=esistegalaber_build-bruh-api)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=esistegalaber_build-bruh-api&metric=coverage)](https://sonarcloud.io/summary/new_code?id=esistegalaber_build-bruh-api)

Build Bruh is a small REST service that keeps track of **what your CI has built and where it has been deployed**.

When many projects and branches are built in different pipelines, simple questions get hard to answer:
*What is the latest build of `backend` on `main`? Which builds make up our staging environment? What is running on
server X right now?* Build Bruh answers them by acting as a central record that every pipeline talks to.

## What it does

- **Hands out build numbers.** Each project/branch pair has its own counter. A pipeline asks for the next number
  instead of relying on the CI server's job number, so numbering survives job re-creation or switching CI systems.
- **Records builds.** After a successful build, the pipeline registers it (project, branch, build number) and can
  attach free-form JSON **data** (e.g. the git commit, the Docker image or `qa: passed`). Data can be merged in
  later, e.g. once a build has passed further testing. The API stores `data`, and searching builds and resolving
  build sets filter by it: a build matches when its `data` contains the filter, at any depth, with exact values.
  Searching deployments filters by their own `data` the same way.
- **Keeps track of projects and branches** automatically. They are created the first time a build for them arrives,
  and can be marked active or inactive to hide old branches.
- **Describes environments as build sets.** A *build-set template* is a named list of entries like
  "project `backend`, branch `main`, with the data `qa: passed`", optionally pinned to a specific build number. Resolving
  the template returns the concrete builds that currently match, i.e. *the exact set of artifacts to deploy*.
- **Records deployments.** A deployment ties a set of builds to a **server** at a point in time, so you can ask
  what is currently deployed where and search the deployment history.
- **Search and stats** over builds and deployments by project, branch, data and server, plus simple counts for
  dashboards.

## A typical pipeline flow

Every request to `/api/v1` needs a Team's token (see [Credentials](#credentials)); the examples send it as `$TOKEN`.

```shell
API=http://localhost:8080/api/v1
AUTH="Authorization: Bearer $TOKEN"

# 1. Get the next build number for this project/branch
curl -s -H "$AUTH" -X POST $API/build-numbers/next -H 'Content-Type: application/json' \
     -d '{"project":"backend","branch":"main"}'
# -> {"project":"backend","branch":"main","number":42}

# 2. Build, then register the build with some data
curl -s -H "$AUTH" -X POST $API/builds/create -H 'Content-Type: application/json' \
     -d '{"project":"backend","branch":"main","buildNumber":42,
          "data":{"git":{"sha":"3f2c1ab"}}}'

# 3. Later: resolve an environment template into the concrete builds to deploy
curl -s -H "$AUTH" $API/build-sets/of/staging

# 4. After deploying, record what went where
curl -s -H "$AUTH" -X POST $API/deployments -H 'Content-Type: application/json' \
     -d '{"serverName":"staging-01","builds":[{"id":123}]}'

# 5. What is running on that server now?
curl -s -H "$AUTH" $API/deployments/staging-01
```

## Credentials

Every `/api/v1` request needs one of two credentials, or the API answers `401` with an `IExceptionInfo` (key `unauthorized`) whose message says why (no credential, an unknown or revoked token, not a Bearer token, `X-Build-Bruh-Team` missing, not a member of the Team):

- **A Team's token,** for pipelines: `Authorization: Bearer bruh_<token>`. A member of the Team creates it after signing in (see [Sign in with GitHub](#sign-in-with-github)); the token belongs to one Team. If an `Authorization` header is present it alone decides: a bad token is refused even with a session.
- **A session,** for the UI: the `JSESSIONID` cookie of a GitHub sign-in plus `X-Build-Bruh-Team: <organisation login>`, one of the user's organisations (in any case, their own account included). The user becomes a member of that organisation's Team.

```shell
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/projects
curl -s -b "JSESSIONID=$SESSION" -H 'X-Build-Bruh-Team: acme' http://localhost:8080/api/v1/projects
```

`/api/auth/**` and `/actuator/health/**` need neither. The data is still shared between Teams.

## API overview

All endpoints live under `/api/v1`. The API is defined contract first, and the contract lives in
[build-bruh-contract](https://github.com/esistegalaber/build-bruh-contract), not here: the build generates the
endpoint interfaces and API models from its released jar (`com.egalaber.buildbruh:build-bruh-contract`, the pom property
`build-bruh-contract.version`: see [The contract](#the-contract)). The running app serves neither the contract nor docs
of it; read the contract, and its licence, in that repo.

| Area          | Endpoints                                                                                              |
|---------------|--------------------------------------------------------------------------------------------------------|
| Build numbers | `POST /build-numbers/next`, `GET /build-numbers/current/{project}/{branch}`, `POST /build-numbers/set`  |
| Builds        | `POST /builds/create`, `GET /builds/{id}`, `POST /builds/search`, `POST /builds/merge-data/{id}`        |
| Build sets    | `GET/POST /build-sets`, `GET/DELETE /build-sets/{name}`, `GET /build-sets/of/{name}`, `POST /build-sets/verify` |
| Deployments   | `POST /deployments`, `GET /deployments/{serverName}`, `POST /deployments/search`, `POST /deployments/merge-data-to-builds/{id}` |
| Servers       | `GET /servers`, `POST /servers`                                                                        |
| Projects      | `GET /projects`, `POST /projects/{active,inactive}/{projectId}`, `POST /projects/{branch-active,branch-inactive}/{branchId}` |
| Misc          | `GET /search-data` (known projects and branches), `GET /stats`             |

## Tech stack

Java 25, Spring Boot 4, Spring Data JPA / Hibernate, PostgreSQL 18 with Flyway migrations, OpenAPI contract first (openapi-generator, from build-bruh-contract).
Tests are Spock specifications that run against a PostgreSQL 18 started by Testcontainers.

## Build

Requires JDK 25 or newer, and a running Docker daemon for the tests. The build needs build-bruh-contract (it generates the API from it), which Maven fetches from GitHub Packages: see [The contract](#the-contract) for the credentials.

```shell
./mvnw verify    # the tests run on PostgreSQL 18, started by Testcontainers
```

## CI

CI is built from the shared stages of [build-bruh-workflows](https://github.com/esistegalaber/build-bruh-workflows) (its README lists each stage and its inputs). Every stage only calls this repo's own commands, so each build, test and check also runs locally without that repo. The stages are pinned to a release by its full commit SHA (`# vX.Y.Z` names the version); Dependabot's `github-actions` updates bump the pin (or bump it by hand, as that README's "Moving to a new version" says). Tool versions (Trivy, gitleaks, Semgrep, actionlint, zizmor, diff-cover) are set only there.

| Workflow | Runs on | What |
|---|---|---|
| `check.yml` | PRs (and called by `release.yml`) | `build`: the Maven build (`./mvnw -B verify`, uploads the jar as `app-jar`), Dependency scan, Coverage gate, Sonar; `security`: the Security stage; `workflow-lint`: the Workflow lint stage |
| `release.yml` | `vX.Y.Z` tags, pushes to `main`, hand-started runs on `main` | `check.yml`, then the Image stage with `publish: true`, which packs the jar that run tested (see [Run as Docker service](#run-as-docker-service)), then the Register build stage, which registers the build in Build Bruh (Actions secret `BRUH_TOKEN`, a Team token `build-bruh-api`; only warns when Build Bruh fails) |
| `ghcr-cleanup.yml` | weekly, by hand | the Image cleanup stage |

A new push to a PR cancels its running `check.yml`. The checks are the same as before, except that there is no image smoke test in CI. Only `release.yml` holds `packages: write`.

## The contract

The API holds no contract of its own. It generates its interfaces and models from `com.egalaber.buildbruh:build-bruh-contract` (`openapi/build-bruh-api.yaml` and `auth-openapi/build-bruh-user.yaml` of its jar, read from the classpath by both `openapi-generator-maven-plugin` executions), at the version of the pom property `build-bruh-contract.version`, the one place that names it. The jar is also a `test` dependency (`ContractSpec` reads both contracts from it); it never reaches the app jar or the image. To change the contract, change build-bruh-contract and release it; then bump the property here by hand (Dependabot ignores it) and implement what the compiler asks for.

GitHub Packages needs a token even to read, so set it up once, either way:

- **A token:** a personal access token with `read:packages`, as a server with the id `github` in `~/.m2/settings.xml` (the id of the one repository, `https://maven.pkg.github.com/esistegalaber/*`, that serves every package of the owner; declared as a plugin repository too, for the generator's contract dependency):

  ```xml
  <settings>
    <servers>
      <server>
        <id>github</id>
        <username>YOUR_GITHUB_LOGIN</username>
        <password>THE_TOKEN</password>
      </server>
    </servers>
  </settings>
  ```

- **A local contract,** for a contract change that isn't released yet: `./mvnw install` in the build-bruh-contract checkout (its `./install-local.sh` builds every client too) puts the jar into `~/.m2`, where Maven finds it without asking GitHub. It installs the version of that checkout's pom (`${revision}`; `-Drevision=1.1.0-rc.1` picks another): build here against it with the same version in the pom, or without editing it: `./mvnw verify -Dbuild-bruh-contract.version=<version>`.
- **A release candidate:** a PR that needs an unreleased contract sets the property to `X.Y.Z-rc.N` (an rc published by build-bruh-contract) and moves it to `X.Y.Z` before the merge.

CI resolves both packages with the repo secret `PACKAGES_TOKEN`, a classic PAT with `read:packages`: Maven packages are scoped to their own repo, so this repo's `GITHUB_TOKEN` can't read them. The Dockerfile only packs a built jar, so `docker build .` needs no credentials.

## Coverage gate

`./mvnw verify` writes the JaCoCo report to `target/site/jacoco/` (`jacoco.xml` and HTML). On every push to `main` and PR, the `build` job then runs the Coverage gate stage, [diff-cover](https://github.com/Bachmann1234/diff_cover) on it, and fails when **less than 80% of the changed lines** in `src/main/java` are covered. Only lines JaCoCo measures count: specs, resources, YAML, the pom and generated sources don't, and a change without such lines passes. The changed lines are those of the range the run covers: a push's `before..after`, `origin/main` on a new branch or when `before` is all zeros, a PR's base to head. Tag and hand-started runs skip the gate; a push to `main` runs through `release.yml`, which calls `check.yml`. The figure and each file's uncovered lines are on the run's summary page, pass or fail.

Run it locally after `./mvnw verify`, with your changes committed (it compares the commits against the ref):

```shell
pipx run --spec diff-cover==12.0.0 diff-cover target/site/jacoco/jacoco.xml \
  --src-roots src/main/java --compare-branch origin/main --fail-under 80
```

The stage sets the diff-cover version, which Dependabot doesn't update; use the same version here (the stage's README names it).

## Security checks

Every push to `main` and PR runs three checks in CI (a push through `release.yml`, which calls `check.yml`). Semgrep and gitleaks run in the `security` job of `check.yml` (the Security stage); Trivy `fs` runs in its `build` job (the Dependency scan stage), after a successful `./mvnw -B verify`, so it resolves the pom's parents, BOMs and dependencies from the local Maven repository (`~/.m2`) that the build filled and doesn't ask Maven Central (which rate-limits with a 429):

| Check | What | Fails the run on |
|---|---|---|
| Semgrep CE | the code in `src/main` (free rules `p/default` and `p/java`) | a finding of severity ERROR |
| gitleaks | the commits of the run: a push's `before..after`, a PR's base to head, `origin/main` on a new branch; the checkout on tag and hand-started runs | any secret |
| Trivy `fs` | the Maven dependencies in `pom.xml` | a HIGH or CRITICAL finding that has a fix |

The Image stage's Trivy scan (`release.yml`: release tags, pushes to `main` and hand-started runs on `main`) covers the base image's OS packages. Dependabot proposes updates for GitHub Actions, Maven dependencies and the Docker base images.

A false positive is suppressed only through the tool's ignore file in the repo root (`.semgrepignore`, `.gitleaksignore`, `.trivyignore`), and every entry carries a comment that says why. Run a check locally with its Docker image, for example `docker run --rm -v "$PWD:/repo" ghcr.io/gitleaks/gitleaks:v8.30.1 git /repo`.

## SonarCloud

The `build` job ends with the Sonar stage: `./mvnw -B sonar:sonar` sends the analysis, with the JaCoCo report the build wrote, to the SonarCloud project [`esistegalaber_build-bruh-api`](https://sonarcloud.io/project/overview?id=esistegalaber_build-bruh-api) (the `sonar.*` properties are in `pom.xml`). It runs on pushes to `main` (in `release.yml`'s checks, which pass the token) and on PRs, and does nothing, without failing the job, on release tags (each tag would become a Sonar branch), without the Actions secret `SONAR_TOKEN` (Dependabot PRs get no secrets) and while the repo is private (SonarCloud's free plan covers public repos only). Sonar's quality gate is informational: it is not a required check, and the [Coverage gate](#coverage-gate) stays the check that blocks a merge, next to the [security checks](#security-checks). SonarCloud's Automatic Analysis must stay off, because it clashes with this analysis.

## Specs and their database state

Every spec declares the database state it needs with the state DSL and gets exactly that state before each test: no shared SQL file. The DSL is the API's own test code, in `src/test/groovy/com/egalaber/buildbruh/dsl/` (package `com.egalaber.buildbruh.dsl`): the `BuildBruhState` trait (chained methods and id lookups), `AbstractBuildBruhSpec` (which writes the declared state before every test), `StateWriter` (the plain JDBC writer) and `DatabaseReset`. It was copied from build-bruh-dsl v0.4.0 (commit `596a1d6`) and has no release or version of its own: a schema change and its DSL change are one commit.

Every spec extends `BaseBuildBruhSpec` or `BaseRestSpec`, which extend `AbstractBuildBruhSpec` and implement the API's `SpecState` trait (on top of `BuildBruhState`). The spec declares its state once, in `buildBruhState()`; before each test method (in `setup()`) the DSL empties every table and restarts the sequences, then writes that state, on a connection of its own in auto-commit mode (`SpecState.buildBruhConnection()`, the Testcontainers database). The rows are committed, so the REST server sees them. A transactional spec (`BaseBuildBruhSpec`) still rolls back what the test writes itself.

`SpecState` holds `testTeam()` and `otherTeam()`, which declare the Teams `test-team` and `other-team` with the tokens `TEST_TOKEN_SECRET` and `OTHER_TEAM_TOKEN_SECRET`. The default `buildBruhState()` is just those two calls. A spec that needs data overrides it, calls `testTeam()` first (so `test-team` is the first Team, with the id `TEST_TEAM_ID`) and `otherTeam()` too, and chains its own calls after the Team they belong to. Don't call `super.buildBruhState()` and add to it: a Team can't be declared twice. A spec that needs an empty database (`BaseGitHubSignInSpec` and the other sign-in specs) overrides it with an empty body. Put `@TypeChecked` on every `buildBruhState()`, never on the spec class (it breaks Spock's conditions).

```groovy
@Override
@TypeChecked
void buildBruhState() {
    testTeam().build('backend', 'main', 1, data: [qa: 'passed']).server('staging')
    otherTeam()
}

def "reads a build"() {
    expect:
    restTemplate.getForEntity("${baseUrl()}/builds/${buildId('test-team', 'backend', 'main', 1)}", Map)
}
```

In a REST spec, `otherTeam()` declares the Team; `otherTeamClient()` is the HTTP client that sends other-team's token. Under `@TypeChecked`, a `deployment` of several builds with options takes its builds as an array: `deployment(['backend/main#2', 'backend/main#1'] as String[], deployedAt: …)`.

What a declaration offers:

- **Chained methods:** each returns the trait, so calls chain. `team(name)`, `member(login)`, `project(name)`, `branch(project, name)`, `build(project, branch, number)`, `buildNumber(project, branch, number)`, `server(name)`, `deployment(buildKey…)`, `buildSet(name)`, `template(project, branch, number)` and `token(name, secret: …)`. Required values are positional, optional ones are named options (`version` on all but `token`; `data` on `build`, `deployment` and `template`; `createdAt`, `joinedAt`, `deployedAt`, `revokedAt` and `active` where they fit). A `deployment` belongs to the most recent `server` and names its builds as `project/branch#number` keys of the same Team; a `template` to the most recent `buildSet`. Every call belongs to the most recent `team`; `token(…, secret: 'bruh_ABCDEFGHrest')` stores the SHA-256 hex hash and the prefix `ABCDEFGH`.
- **`@TypeChecked`** on `buildBruhState()` turns a misspelt method, an unknown option and an option of the wrong type into compile errors. Put it on the method: on a whole Spock spec it breaks Spock's conditions. Without it the DSL checks the options at run time and throws a `DeclarationException` naming the key.
- **Lookups:** refer to rows through the trait's lookups, never through hard-coded ids: `teamId(t)`, `memberId(t, login)`, `projectId(t, p)`, `branchId(t, p, b)`, `buildId(t, p, b, n)`, `buildNumberId(t, p, b)`, `serverId(t, s)`, `deploymentIds(t, s)` (a list, in declared order), `buildSetId(t, name)` and `tokenId(t, name)` return the ids of the last write. An undeclared name, or a lookup before the first write (in `setupSpec`, say), throws an `IllegalStateException` naming it.
- **When it runs:** `setupSpec` declares and checks the whole declaration once; `setup` resets the database and writes the declared state before every test. A spec's own `setup()` runs after that.
- **Defaults:** a Team gets provider `github`, a unique `provider_id` and its name as login. A token in a Team without members is created by `<team>-admin`, a member of it; with members, by the first one. Timestamps default to one instant per write; `createdAt`, `joinedAt`, `deployedAt` and token `revokedAt` set them. `version` and `data` keep their column defaults when not set.
- **`buildNumber('backend', 'main', 5)`** writes the `build_number` row; builds don't create one.
- **Mistakes** (a call before its parent, an unknown option, an unknown build in a deployment, a duplicate build, server, member, token or build set, a secret without `bruh_` or with fewer than 8 characters after it) fail the spec in `setupSpec` with a `DeclarationException` naming the culprit, before the first row is written.
- **The reset** (`DatabaseReset.reset`) truncates every table except `flyway_schema_history` (`TRUNCATE … RESTART IDENTITY CASCADE`). A table the DSL doesn't know makes it fail, naming the table, before anything is truncated: a migration that adds a table adds it to `DatabaseReset.KNOWN_TABLES` in the same change, and a column the writer must fill needs a line in `StateWriter`.
- **Connections:** the base spec asks `buildBruhConnection()` for a connection for each write, closes it after use, and neither commits it nor changes its auto-commit mode. On a connection in auto-commit mode a database error in the middle of a write leaves the rows before it.

## Formatting

Java (`src/main/java`) and Groovy (`src/test/groovy`) are formatted by [Spotless](https://github.com/diffplug/spotless): palantir-java-format for Java (4 spaces, 120 columns, imports ordered, unused imports removed) and a few light rules for Groovy (import order, no semicolons, 4-space indent, no trailing whitespace).

```shell
./mvnw spotless:apply    # fixes the formatting of all Java and Groovy files
./mvnw spotless:check    # checks it, and names the files that don't follow it
```

`./mvnw verify` runs the check, so CI fails on a badly formatted file. A run names the files with one kind of problem only (Java format, Groovy format or wildcard imports): fix them, then run the check again. Wildcard imports in Java (`import x.*;`) fail the check too, but `spotless:apply` can't fix them: replace them by explicit imports by hand. Groovy specs may keep them.

In IntelliJ IDEA, the [Spotless Applier](https://plugins.jetbrains.com/plugin/22455-spotless-applier) plugin runs the project's own Spotless through Maven, so it formats Java and Groovy with exactly the rules and versions in `pom.xml` (Code > Reformat File With Spotless, ⌘⌥; on macOS). The [palantir-java-format](https://plugins.jetbrains.com/plugin/13180-palantir-java-format) plugin formats Java as you type, but leaves out the import and Groovy rules, and its formatter version doesn't follow the pom: run `spotless:apply` before committing.

## Supported databases

Build Bruh runs on **PostgreSQL 18** only: MariaDB and MySQL are no longer supported from v0.7.0 on, and an installation
on either starts over on an empty PostgreSQL 18 (no data is carried over). Every text column uses an ICU collation
(`und-u-ks-level1`), so project and branch values match without regard to case and accents.

Start one, and point the API at it with `SPRING_DATASOURCE_URL` (the dev default is the same database on
`localhost:5432`):

```shell
docker run --name build_bruh_db -d -p 5432:5432 -e POSTGRES_DB=build_bruh -e POSTGRES_USER=build_bruh -e POSTGRES_PASSWORD=build_bruh postgres:18
```

| Variable                     | Value                                          |
|------------------------------|------------------------------------------------|
| `SPRING_DATASOURCE_URL`      | `jdbc:postgresql://<db-host>:5432/build_bruh`  |
| `SPRING_DATASOURCE_USERNAME` | `build_bruh`                                   |
| `SPRING_DATASOURCE_PASSWORD` | `build_bruh`                                   |

**A managed PostgreSQL** needs an ICU-enabled build and the right to `CREATE COLLATION`: the schema creates the
collation `case_accent_insensitive`.

## Run locally

Start a database as above (the dev default is PostgreSQL on `localhost:5432`; for another one, set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`), then:

```shell
./mvnw spring-boot:run
```

The schema is created and migrated by Flyway on startup. The API listens on port 8080.

## Health checks

For orchestrators, load balancers and people, without credentials, on the API's port:

| Check     | URL                          | `200` means                                    | Not `200` (`503`)                                       |
|-----------|------------------------------|------------------------------------------------|---------------------------------------------------------|
| Liveness  | `/actuator/health/liveness`  | The process works. Ignores the database.       | Broken; restarting it may help.                          |
| Readiness | `/actuator/health/readiness` | Ready to serve: started, and the database answers. | Don't send traffic: the database is unreachable, or it is shutting down. |

```shell
curl -s http://localhost:8080/actuator/health/readiness
# -> {"status":"UP"}
```

`/actuator/health` combines both. The responses show only the status, no details. While the API shuts down, it refuses new
connections, so the checks fail with connection refused instead of `503`; requests in progress still finish.

## Run as Docker service

Published images are on GHCR, public, no login needed:

```shell
docker pull ghcr.io/esistegalaber/build-bruh-api:latest   # the newest release (also X.Y.Z and X.Y)
docker pull ghcr.io/esistegalaber/build-bruh-api:main     # the last push to main (also sha-<7>)
```

Images are published by `release.yml` for release tags (`X.Y.Z`, `X.Y` and `latest`) and by every push to `main`
(`main` and `sha-<7>`; `gh workflow run release.yml -R esistegalaber/build-bruh-api` on `main` re-publishes them). PRs
run the checks only and publish nothing. An image is built only after every check of the run passed (tests, the
security scan, on PostgreSQL 18) and its Trivy scan passed, and it packs the jar that run tested; a tag's jar carries
`X.Y.Z`. There is no smoke test of the image in CI. The images are amd64 only.

To build it yourself, build the jar first: the one Dockerfile packs `target/build-bruh-api-*.jar` and compiles nothing.

```shell
./mvnw package -DskipTests
docker build -t build-bruh-api .
docker run -d --read-only --tmpfs /tmp -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://<db-host>:5432/build_bruh \
  -e SPRING_DATASOURCE_USERNAME=build_bruh \
  -e SPRING_DATASOURCE_PASSWORD=build_bruh \
  build-bruh-api
```

The image contains no database settings or credentials: pass them with the `SPRING_DATASOURCE_*` variables. It runs
as a non-root user (`65532`) on a distroless Java 25 base without a shell, and works with a read-only root filesystem
when `/tmp` is writable (`--tmpfs /tmp`). JVM memory follows the container's limit (`-XX:MaxRAMPercentage=75`);
override it with `-e JAVA_TOOL_OPTIONS=...`.

### Local image from your own build

The same Dockerfile, for your machine's architecture (`.dockerignore` lets only the jar into the build context). Tagged
`ghcr.io/esistegalaber/build-bruh-api:local`, which the workspace's `compose.local.yaml` runs:

```shell
./mvnw package -DskipTests && docker build -t ghcr.io/esistegalaber/build-bruh-api:local .
```

## Sign in with GitHub

The API can run a GitHub sign-in: a browser that opens `/api/auth/oauth2/authorization/github` is sent to GitHub,
and after the user approves, back to the API, which logs who signed in (one line with the GitHub id, login and
name, and the names of the other attributes GitHub returned, never the access token or the secret) and sends the
browser on. Nothing requires sign-in: every endpoint works as before, signed in or not. The `/api/auth/` paths are
not part of the API contract. Every signed-in user also has a Solo-Team, their own GitHub account, which is listed
first among their organisations and which only they can use.

Sign-in is on only when a GitHub client ID is set. Without it the API starts and works as before, and
`/api/auth/oauth2/authorization/github` answers `404`.

**Register your own GitHub OAuth app** (GitHub: Settings, Developer settings, OAuth Apps, New OAuth App) and
set its **Authorization callback URL** to the address your browser sees, plus the callback path:

| Where the browser reaches Build Bruh | Authorization callback URL |
|---|---|
| Local development, `npm start` in the UI | `http://localhost:4200/api/auth/login/oauth2/code/github` |
| Behind the UI image | `<public address>/api/auth/login/oauth2/code/github` |
| The API alone | `http://localhost:8080/api/auth/login/oauth2/code/github` |

Then pass the app's client ID and secret, and the callback URL, to the API:

| Environment variable | Meaning | Default |
|---|---|---|
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_CLIENT_ID` | The OAuth app's client ID. Setting it turns sign-in on | unset: sign-in off |
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_CLIENT_SECRET` | The OAuth app's client secret | |
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_REDIRECT_URI` | The callback URL registered at GitHub. Set it to your public address behind a proxy, such as the UI image: a URL built from the request would show the API's own host | `{baseUrl}/api/auth/login/oauth2/code/github`, right when the API is reached directly |
| `BUILDBRUH_AUTH_SUCCESS_URL` | Where the browser goes after a successful sign-in | `/home` |
| `BUILDBRUH_AUTH_FAILURE_URL` | Where it goes after a failed or cancelled sign-in | `/login?error` |
| `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GITHUB_AUTHORIZATION_URI` | GitHub's authorization address, to point the API at a mock identity provider | GitHub's |
| `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GITHUB_TOKEN_URI` | GitHub's token address, likewise | GitHub's |
| `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GITHUB_USER_INFO_URI` | GitHub's user address, likewise | GitHub's |
| `BUILDBRUH_AUTH_GITHUB_ORGANISATIONS_URI` | GitHub's address for the user's organisations, likewise | `https://api.github.com/user/orgs` |
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_SCOPE` | The scopes asked of GitHub. Set it to `read:user,read:org` so that private organisation memberships are listed | Spring's GitHub default `read:user`: public memberships only |

The two return addresses are relative by default: the browser resolves them against the address it used, which is the
UI's when it runs behind the UI image or `npm start`.

```shell
docker run -d -p 8080:8080 ... \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_CLIENT_ID=<client id> \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_CLIENT_SECRET=<client secret> \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_REDIRECT_URI=https://bruh.example.com/api/auth/login/oauth2/code/github \
  ghcr.io/esistegalaber/build-bruh-api:latest
```

**Organisations.** Right after the sign-in the API reads the user's GitHub organisations once (GitHub's first page:
at most 30, more is not supported) and `GET /api/auth/user` lists them with login and avatar URL, sorted by login
ignoring case. Set `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_SCOPE=read:user,read:org` to have private
memberships listed too (users who signed in before are asked to consent again); without it, Spring's default scope
`read:user` applies and only public memberships are listed. The list is what GitHub said at sign-in: changes there
show after the next sign-in. If GitHub's answer can't be read, the sign-in still succeeds with an empty list and the
API logs a warning (`GitHub organisations not read: <HTTP status or exception class>`). Organisations that restrict
OAuth app access stay hidden until an owner approves the app.

The sign-in state and the signed-in user live in an HTTP session (cookie `JSESSIONID`) that Spring Session JDBC keeps in
PostgreSQL (the tables `spring_session` and `spring_session_attributes`, created by Flyway): sessions survive a restart
and any API instance on the same database accepts the cookie. A session expires after 30 minutes without a request;
deleting its row signs the user out. Sessions are stored as serialized Java objects, so an upgrade that changes the
stored classes can cost users one sign-in.

## Sign in with GitLab.com

The same sign-in works with GitLab.com: a browser that opens `/api/auth/oauth2/authorization/gitlab` is sent to
GitLab and back, and `GET /api/auth/user` answers `provider: "gitlab"` with the GitLab username as login. The
user's Solo-Team is their personal namespace, and their other Teams are the top-level groups they are a member of
(any access level, at most 30, read once at sign-in; one request, `GET /api/v4/groups`). A group's login is its
path. GitLab user ids and group ids are separate id spaces, so the Solo-Team takes the id of the user's namespace
(`GET /api/v4/namespaces/<username>`), which shares the groups' id space. Only GitLab.com is supported: the API
reads the namespace on the same host as the groups address.

Sign-in is on only when a GitLab client ID is set. Without it the API starts, GitHub sign-in is unaffected, and
`/api/auth/oauth2/authorization/gitlab` answers `404`. GitHub and GitLab can both be on.

**Register your own GitLab application** (GitLab: User settings, Applications, Add new application) as a
confidential application with the scope **`read_api`** (reading the groups needs it; `read_user` doesn't list
them), and set its **Redirect URI** to the address your browser sees, plus the callback path
`/api/auth/login/oauth2/code/gitlab` (the same table as for GitHub, with `gitlab` at the end).

GitLab is no built-in provider of Spring Boot, so the registration needs the grant type and the scope as well as
the client:

| Environment variable | Meaning | Default |
|---|---|---|
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITLAB_CLIENT_ID` | The application's ID. Setting it turns GitLab sign-in on | unset: sign-in off |
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITLAB_CLIENT_SECRET` | The application's secret | |
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITLAB_AUTHORIZATION_GRANT_TYPE` | Set it to `authorization_code` | |
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITLAB_SCOPE` | Set it to `read_api` | |
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITLAB_REDIRECT_URI` | The Redirect URI registered at GitLab, e.g. `https://bruh.example.com/api/auth/login/oauth2/code/gitlab` | |
| `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GITLAB_AUTHORIZATION_URI`, `..._TOKEN_URI`, `..._USER_INFO_URI` | GitLab's addresses, to point the API at a mock identity provider | GitLab.com's |
| `BUILDBRUH_AUTH_GITLAB_GROUPS_URI` | GitLab's address for the user's groups, likewise (the namespace is asked on the same host) | `https://gitlab.com/api/v4/groups` |

```shell
docker run -d -p 8080:8080 ... \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITLAB_CLIENT_ID=<application id> \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITLAB_CLIENT_SECRET=<secret> \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITLAB_AUTHORIZATION_GRANT_TYPE=authorization_code \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITLAB_SCOPE=read_api \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITLAB_REDIRECT_URI=https://bruh.example.com/api/auth/login/oauth2/code/gitlab \
  ghcr.io/esistegalaber/build-bruh-api:latest
```

If GitLab's groups answer can't be read, the sign-in still succeeds with the Solo-Team only, no membership is
removed, and the API logs a warning (`GitLab groups not read: <HTTP status or exception class>`). If the namespace
can't be read, the sign-in fails and the browser goes to the failure address. A group the user left is dropped at
their next sign-in.

## Sign in with Bitbucket Cloud

The same sign-in works with Bitbucket Cloud: a browser that opens `/api/auth/oauth2/authorization/bitbucket` is sent
to Bitbucket and back, and `GET /api/auth/user` answers `provider: "bitbucket"` with the display name and the avatar
of the Bitbucket user. Bitbucket's user and workspace ids are UUIDs (with their braces, as Bitbucket returns them), so
the provider ids of users and Teams are text. The user's other Teams are the workspaces they can access (at most 30,
read once at sign-in; one request, `GET /2.0/user/workspaces?pagelen=30`); a workspace's login is its slug. The
user's Solo-Team is their personal workspace (`is_personal`) if the list has one, and is not listed twice; its login,
and the user's, is the workspace's slug, else the Bitbucket nickname. The Solo-Team's id is the user's UUID. A workspace
whose slug equals the Solo-Team's login ignoring case is left out of the Teams, and the API logs a warning that names
it.

Sign-in is on only when a Bitbucket client ID is set. Without it the API starts, GitHub and GitLab sign-in are
unaffected, and `/api/auth/oauth2/authorization/bitbucket` answers `404`. All three can be on.

**Register your own OAuth consumer** (Bitbucket: Workspace settings, OAuth consumers, Add consumer) with the
permission **Account: Read** (the scope `account`; reading the workspaces needs it), and set its **Callback URL** to
the address your browser sees, plus the callback path `/api/auth/login/oauth2/code/bitbucket` (the same table as for
GitHub, with `bitbucket` at the end). Bitbucket is no built-in provider of Spring Boot, so the registration needs the
grant type and the scope as well as the client:

| Environment variable | Meaning | Default |
|---|---|---|
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_BITBUCKET_CLIENT_ID` | The consumer's key. Setting it turns Bitbucket sign-in on | unset: sign-in off |
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_BITBUCKET_CLIENT_SECRET` | The consumer's secret | |
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_BITBUCKET_AUTHORIZATION_GRANT_TYPE` | Set it to `authorization_code` | |
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_BITBUCKET_SCOPE` | Set it to `account` | |
| `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_BITBUCKET_REDIRECT_URI` | The Callback URL registered at Bitbucket, e.g. `https://bruh.example.com/api/auth/login/oauth2/code/bitbucket` | |
| `SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_BITBUCKET_AUTHORIZATION_URI`, `..._TOKEN_URI`, `..._USER_INFO_URI` | Bitbucket's addresses, to point the API at a mock identity provider | Bitbucket Cloud's |
| `BUILDBRUH_AUTH_BITBUCKET_WORKSPACES_URI` | Bitbucket's address for the user's workspaces, likewise | `https://api.bitbucket.org/2.0/user/workspaces` |

```shell
docker run -d -p 8080:8080 ... \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_BITBUCKET_CLIENT_ID=<consumer key> \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_BITBUCKET_CLIENT_SECRET=<secret> \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_BITBUCKET_AUTHORIZATION_GRANT_TYPE=authorization_code \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_BITBUCKET_SCOPE=account \
  -e SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_BITBUCKET_REDIRECT_URI=https://bruh.example.com/api/auth/login/oauth2/code/bitbucket \
  ghcr.io/esistegalaber/build-bruh-api:latest
```

If Bitbucket's workspaces answer can't be read, the sign-in still succeeds with the Solo-Team only (named by the
nickname), no membership is removed, and the API logs a warning (`Bitbucket workspaces not read: <HTTP status or
exception class>`). A workspace the user left is dropped at their next sign-in.

## Releases

Create a GitHub release with a new tag `vX.Y.Z` on a commit of `main`. CI builds, tests and checks that commit and
publishes the image as `X.Y.Z`, `X.Y` and `latest` (pre-releases such as `v1.0.0-rc1` don't get `latest`). The
version comes from the tag only: `pom.xml` stays at `1.0-SNAPSHOT` and is never bumped. Each release run (a tag, a push to `main` or a hand-started run on `main`) also registers its build in Build Bruh, with the image reference as `artifact`.

## License

build-bruh-api is licensed under the [MIT License](LICENSE) from the release after `v0.9.0` on. Releases `v0.6.0` to `v0.9.0` stay under AGPL-3.0-only, and releases up to `v0.5.0` under Apache 2.0.

The API contract lives in [build-bruh-contract](https://github.com/esistegalaber/build-bruh-contract), which says under which licence it is published.
