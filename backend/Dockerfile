# Step 1: build the jar. The tests run in CI, not here.
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
# The cache keeps downloaded libraries between builds
RUN --mount=type=cache,target=/root/.m2 sh ./mvnw -B -ntp -q package -DskipTests

# Step 2: a small image with only Java and the jar, running as a normal user
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN adduser -D fundflow
COPY --from=build /app/target/fundflow-*.jar app.jar
USER fundflow
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
