FROM maven:3.9.11-eclipse-temurin-17 AS build
WORKDIR /workspace

# Compose 构建上下文使用仓库根目录，复制全部代码用于多模块构建
COPY . .
RUN mvn -pl novel-compressor-service -am -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /workspace/novel-compressor-service/target/novel-compressor-service-0.0.1-SNAPSHOT.jar /app/app.jar

EXPOSE 8098
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
