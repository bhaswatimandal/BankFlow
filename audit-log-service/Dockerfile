
# Build stage
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy Maven project
COPY pom.xml .
COPY audit-log-service/pom.xml audit-log-service/pom.xml

# Copy source code
COPY audit-log-service/src audit-log-service/src

# Build Audit Log Service
RUN mvn -f audit-log-service/pom.xml clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/audit-log-service/target/*.jar app.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "app.jar"]
