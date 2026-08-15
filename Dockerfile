# syntax=docker/dockerfile:1

# ---- Build stage ----
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -B dependency:go-offline

COPY src/ src/
RUN ./mvnw -B clean package -DskipTests

# ---- Runtime stage ----
FROM eclipse-temurin:17-jre-alpine AS runtime

RUN addgroup -S spring && adduser -S spring -G spring
WORKDIR /app
RUN mkdir logs && chown spring:spring logs
COPY --from=build /app/target/*.jar app.jar
RUN chown spring:spring app.jar
USER spring

ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8022

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
