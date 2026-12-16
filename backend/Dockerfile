FROM eclipse-temurin:27-jdk AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src/main src/main
RUN --mount=type=cache,target=/root/.m2 sh mvnw -B -DskipTests package

FROM eclipse-temurin:27-jre
WORKDIR /app
COPY --from=build /build/target/*.jar /app/api.jar
USER 10001:10001
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=65.0", "-jar", "/app/api.jar"]
