# 1. korak: build jar-a (testovi se vrte lokalno / u CI-ju, ne ovdje)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY . .
RUN sh mvnw -q package -DskipTests

# 2. korak: samo Java runtime + jar
FROM eclipse-temurin:21-jre
COPY --from=build /app/target/*.jar app.jar
CMD ["java", "-jar", "app.jar"]
