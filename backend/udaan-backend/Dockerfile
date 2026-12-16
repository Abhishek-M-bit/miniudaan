# Stage 1: Build Spring Boot executable JAR
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests

# Stage 2: Minimal non-root Java 21 runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S udaan && adduser -S udaan -G udaan \
    && mkdir -p /var/lib/udaan/uploads/portfolio \
    && chown -R udaan:udaan /var/lib/udaan /app

COPY --from=build --chown=udaan:udaan /app/target/*.jar app.jar

USER udaan
EXPOSE 8080

ENV UDAAN_UPLOAD_DIR=/var/lib/udaan/uploads/portfolio
ENV UDAAN_STORAGE_PROVIDER=local

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget -qO- http://localhost:8080/api/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
