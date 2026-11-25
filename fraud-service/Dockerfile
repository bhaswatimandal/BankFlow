
# Build stage
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy Maven project
COPY pom.xml .
COPY fraud-service/pom.xml fraud-service/pom.xml

# Copy source code
COPY fraud-service/src fraud-service/src

# Build Fraud Service
RUN mvn -f fraud-service/pom.xml clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/fraud-service/target/*.jar app.jar

EXPOSE 8087

ENTRYPOINT ["java", "-jar", "app.jar"]
