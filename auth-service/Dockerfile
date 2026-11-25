
# Build stage
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy Maven project
COPY pom.xml .
COPY auth-service/pom.xml auth-service/pom.xml

# Copy source code
COPY auth-service/src auth-service/src

# Build Auth Service
RUN mvn -f auth-service/pom.xml clean package -Dmaven.test.skip=true

# Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/auth-service/target/*.jar app.jar

EXPOSE 8086

ENTRYPOINT ["java", "-jar", "app.jar"]
