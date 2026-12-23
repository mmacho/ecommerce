# syntax=docker/dockerfile:1
# Multi-stage build tuned for a small free-tier JVM.
# Build context = repository root (see infra/docker-compose.yml).

FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# Dependency layer: copied first so source changes do not invalidate the Maven cache.
COPY apps/backend/.mvn .mvn
COPY apps/backend/mvnw apps/backend/mvnw.cmd ./
COPY apps/backend/pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp -q dependency:go-offline || true

COPY apps/backend/src src
RUN ./mvnw -B -ntp -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /workspace/target/shopstack-backend-*.jar app.jar
USER app

EXPOSE 8080
# Small-RAM friendly: percentage-based heap, serial GC and C1-only JIT for fast startup.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-jar", "app.jar"]
