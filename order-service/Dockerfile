FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn package -DskipTests -q

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN addgroup --system paystock && adduser --system --ingroup paystock paystock --no-create-home 2>/dev/null || true
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
COPY --from=build /app/target/*.jar app.jar
USER paystock
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
