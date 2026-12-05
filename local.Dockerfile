# Local shortcut image: packs the jar you already built (./mvnw package) instead of compiling from source.
# Usually through ./mvnw package -Plocal-image -DskipTests, or by hand: docker build -f local.Dockerfile -t ghcr.io/esistegalaber/build-bruh-api:local .
# Native architecture, a plain JRE with a shell; nothing here is meant for production.
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY target/build-bruh-api-*.jar application.jar
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/application.jar"]
