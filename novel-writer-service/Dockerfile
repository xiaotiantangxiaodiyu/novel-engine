FROM maven:3.9.11-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY . .
RUN mvn -pl novel-writer-service -am -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /workspace/novel-writer-service/target/novel-writer-service-0.0.1-SNAPSHOT.jar /app/app.jar

EXPOSE 8099
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
