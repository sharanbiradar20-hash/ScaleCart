# Multi-stage build: Maven+JDK21 builds only this service (and common), runtime is a slim JRE running as non-root.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY . .
RUN mvn -q -pl notification-service -am -DskipTests package
FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* && useradd -r -u 10001 scalecart
WORKDIR /app
COPY --from=build /build/notification-service/target/notification-service-0.1.0-SNAPSHOT.jar app.jar
USER scalecart
EXPOSE 8086
HEALTHCHECK --interval=15s --timeout=5s --retries=5 CMD curl -f http://localhost:8086/actuator/health || exit 1
ENTRYPOINT ["java","-jar","app.jar"]
