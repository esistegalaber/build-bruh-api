# syntax=docker/dockerfile:1

# Build stage: compiles the API from source (the endpoint interfaces are generated from the OpenAPI contract),
# so the image needs no prior ./mvnw package on the host. Temurin 25, like CI's setup-java and .sdkmanrc.
# Tests are skipped, and not even compiled (-Dmaven.test.skip=true): CI's build job runs them, and here they would need
# Docker-in-Docker for Testcontainers. -P!dsl drops the specs' build-bruh-dsl dependency, which GitHub Packages serves
# only with a token, so the image builds without credentials.
FROM eclipse-temurin:25-jdk@sha256:eb239215d8ac266fa3bee3a79b24274dcfb53ce7e762d24d2147685435b1aaec AS build
WORKDIR /build
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
# Release builds pass the git tag's version (VERSION=0.3.0); otherwise the pom's default 1.0-SNAPSHOT applies (#28)
ARG VERSION
# The cache mount keeps Maven's repository (and the wrapper's Maven) between builds without putting it in a layer
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp package -P!dsl -Dmaven.test.skip=true ${VERSION:+-Drevision=$VERSION} \
 && cp target/build-bruh-api-*.jar application.jar \
 && java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# Runtime stage: distroless Java 25, no shell, no package manager, JRE only. Pinned by digest; Dependabot updates it.
FROM gcr.io/distroless/java25-debian13:nonroot@sha256:4618e7a1a1f5177222985347e1ffd503076f6be5837b89c8fd02800bd8551bde
LABEL org.opencontainers.image.source="https://github.com/esistegalaber/build-bruh-api" \
      org.opencontainers.image.description="Build Bruh REST API: builds, build sets, servers and deployments" \
      org.opencontainers.image.licenses="AGPL-3.0-only"
WORKDIR /app
# One layer each, least to most often changed: a code change doesn't re-ship the dependencies
COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./
# distroless's nonroot user, numeric so that Kubernetes' runAsNonRoot can verify it
USER 65532:65532
# JVM memory follows the container's limit; override at run time with -e JAVA_TOOL_OPTIONS=...
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
# No database settings in the image: pass SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME and
# SPRING_DATASOURCE_PASSWORD at run time. Exec form, so the JVM is PID 1 and gets SIGTERM for a graceful shutdown.
ENTRYPOINT ["/usr/bin/java", "-jar", "/app/application.jar"]
