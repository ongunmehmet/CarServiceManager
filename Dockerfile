FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace


COPY pom.xml .
RUN mvn -q -B dependency:go-offline

COPY src ./src

RUN mvn -q -B -DskipTests clean package


FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app

RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd -r -u 1001 appuser

COPY --from=build /workspace/target/*.jar app.jar
USER appuser

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]