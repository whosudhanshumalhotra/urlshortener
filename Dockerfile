FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY . .
RUN sh gradlew bootJar --no-daemon

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd -r app
USER app
COPY --from=build /app/build/libs/app.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]
