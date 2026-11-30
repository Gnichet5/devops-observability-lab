# Stage 1: Build, testes e download verificado do OpenTelemetry Java Agent
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

ARG OTEL_AGENT_VERSION=2.34.0
ARG OTEL_AGENT_SHA256=da44154cea128257779c8a782b9651fd7c0c6aa177cd3810f9a867ac8509555d

RUN wget -qO /tmp/opentelemetry-javaagent.jar \
    "https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v${OTEL_AGENT_VERSION}/opentelemetry-javaagent.jar" \
    && echo "${OTEL_AGENT_SHA256}  /tmp/opentelemetry-javaagent.jar" | sha256sum -c -

# Copia pom.xml primeiro para aproveitar cache de dependencias
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Copia codigo-fonte, executa testes automatizados e gera o JAR executavel
COPY src ./src
RUN mvn -B clean package

# Stage 2: Runtime enxuto com JRE 21 e usuario nao-root
FROM eclipse-temurin:21.0.6_7-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=builder /build/target/orders-api.jar /app/app.jar
COPY --from=builder /tmp/opentelemetry-javaagent.jar /app/opentelemetry-javaagent.jar
RUN chown appuser:appgroup /app/app.jar /app/opentelemetry-javaagent.jar

USER appuser:appgroup

EXPOSE 8080

ENTRYPOINT ["java", "-javaagent:/app/opentelemetry-javaagent.jar", "-jar", "/app/app.jar"]
