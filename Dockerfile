FROM gradle:9.3.1-jdk21 AS build
WORKDIR /src
COPY . .
RUN gradle bootJar --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/build/libs/*.jar app.jar
USER 65532:65532
ENTRYPOINT ["java", "-jar", "app.jar"]
