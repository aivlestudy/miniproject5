FROM eclipse-temurin:17-jdk AS build
WORKDIR /work
COPY gradle/ gradle/
COPY gradlew build.gradle settings.gradle ./
COPY src/ src/
RUN chmod +x gradlew && ./gradlew --no-daemon test --tests '*BookTest' bootJar \
    && cp build/libs/re_view-*-SNAPSHOT.jar /app.jar
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
