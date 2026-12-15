# syntax=docker/dockerfile:1
FROM eclipse-temurin:17-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle lombok.config ./
COPY gradle/ gradle/
COPY src/ src/
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon -q bootJar

FROM eclipse-temurin:17-jre
RUN useradd --system --uid 1001 app
ADD --checksum=sha256:da44154cea128257779c8a782b9651fd7c0c6aa177cd3810f9a867ac8509555d --chmod=444 https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v2.34.0/opentelemetry-javaagent.jar /opt/opentelemetry-javaagent.jar
ENV JAVA_TOOL_OPTIONS="-javaagent:/opt/opentelemetry-javaagent.jar"
ENV OTEL_SDK_DISABLED=true
COPY --from=build /workspace/build/libs/payment-gateway-challenge-java-0.0.1-SNAPSHOT.jar /app/app.jar
ARG REVISION=unknown
LABEL org.opencontainers.image.revision=$REVISION
USER app
EXPOSE 8090
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
