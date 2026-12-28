# syntax=docker/dockerfile:1
# Multi-stage build tuned for a small free-tier JVM.
# Build context = repository root (see infra/docker-compose.yml).

FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
WORKDIR /workspace

# Dependency layer: copied first so source changes do not invalidate the Maven cache.
COPY apps/backend/.mvn .mvn
COPY apps/backend/mvnw apps/backend/mvnw.cmd ./
COPY apps/backend/pom.xml ./
COPY apps/backend/config config
COPY apps/backend/owasp-suppressions.xml ./
COPY config/pmd/ruleset.xml /config/pmd/ruleset.xml
RUN --mount=type=cache,target=/root/.m2 chmod +x mvnw && ./mvnw -B -ntp -q dependency:go-offline || true

COPY apps/backend/src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp -DskipTests package

FROM eclipse-temurin:25.0.5.1_2-jre-noble AS runtime
WORKDIR /app

LABEL org.opencontainers.image.title="shopstack-backend" \
      org.opencontainers.image.source="https://github.com/mmacho/ecommerce" \
      org.opencontainers.image.description="ShopStack backend (Spring Boot modular monolith)"

RUN groupadd --system app && useradd --system --gid app --home /app --shell /usr/sbin/nologin app
COPY --from=build --chown=app:app /workspace/target/shopstack-backend-*.jar app.jar
USER app

EXPOSE 8080
# Small-RAM friendly: percentage-based heap, serial GC and C1-only JIT for fast startup.
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD ["bash", "-c", "exec 3<>/dev/tcp/127.0.0.1/8080 && printf 'GET /actuator/health HTTP/1.1\\r\\nHost: localhost\\r\\nConnection: close\\r\\n\\r\\n' >&3 && grep -q 'UP' <&3"]
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-jar", "app.jar"]
