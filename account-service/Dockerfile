
# Build stage
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy the Maven project
COPY pom.xml .
COPY account-service/pom.xml account-service/pom.xml

# Copy source code
COPY account-service/src account-service/src

# Build Account Service and required Maven modules
RUN mvn -f account-service/pom.xml clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/account-service/target/*.jar app.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "app.jar"]
