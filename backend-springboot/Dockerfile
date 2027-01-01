# ==============================================================================
# TRENDVEX Spring Boot Backend — Production Multi-Stage Dockerfile (Render)
# ==============================================================================

FROM maven:3.9.9-eclipse-temurin-17-alpine AS builder
WORKDIR /build

# Copy pom.xml first to leverage Docker layer caching for dependencies
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Copy source & run full Maven test suite during build before packaging JAR
COPY src ./src
RUN mvn -B clean test package

# ==============================================================================
# Runtime Stage — Minimal Java 17 JRE (non-root, Render PORT & /var/data ready)
# ==============================================================================
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S trendvex \
    && adduser -S trendvex -G trendvex \
    && SECRETS_GRP=$(getent group 1000 | cut -d: -f1) \
    && if [ -z "$SECRETS_GRP" ]; then addgroup -g 1000 rendersecrets && SECRETS_GRP=rendersecrets; fi \
    && addgroup trendvex "$SECRETS_GRP" \
    && mkdir -p /var/data /etc/secrets \
    && chown -R trendvex:trendvex /app /var/data

COPY --from=builder --chown=trendvex:trendvex /build/target/trendvex-backend-1.0.0.jar /app/app.jar

USER trendvex

ENV HOST=0.0.0.0
ENV PORT=8000

EXPOSE 8000

# Bind 0.0.0.0 and honor Render's injected PORT variable
ENTRYPOINT ["sh", "-c", "exec java -Dserver.address=0.0.0.0 -Dserver.port=${PORT:-8000} -jar /app/app.jar"]
