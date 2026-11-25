
# Build stage
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy Maven project
COPY pom.xml .
COPY customer-issue-service/pom.xml customer-issue-service/pom.xml

# Copy source code
COPY customer-issue-service/src customer-issue-service/src

# Build Customer Issue Service
RUN mvn -f customer-issue-service/pom.xml clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/customer-issue-service/target/*.jar app.jar

EXPOSE 8084

ENTRYPOINT ["java", "-jar", "app.jar"]
