
# Build stage
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy the Maven project
COPY pom.xml .
COPY transaction-service/pom.xml transaction-service/pom.xml

# Copy source code
COPY transaction-service/src transaction-service/src

# Build Transaction Service
RUN mvn -f transaction-service/pom.xml clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/transaction-service/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
