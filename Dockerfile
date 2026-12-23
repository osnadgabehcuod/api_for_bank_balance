# Build the Spring Boot JAR
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src ./src
RUN mvn clean package -DskipTests

# Lightweight Production Runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Create a non-root user for container
RUN addgroup -S bankgroup && adduser -S bankuser -G bankgroup
USER bankuser

COPY --from=build /app/target/*.jar app.jar

# JVM container memory tuning
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
