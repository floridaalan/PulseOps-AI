# Multi-stage build for PulseOps AI Backend
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S pulseops && adduser -S pulseops -G pulseops
COPY --from=build /app/target/*.jar app.jar
RUN chown pulseops:pulseops app.jar

USER pulseops
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
