FROM maven:3.9.9-eclipse-temurin-17-alpine AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn --batch-mode --no-transfer-progress -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /workspace/target/*.jar /app/app.jar
ENV HOME=/home/app
RUN mkdir -p "$HOME" && chown 10001:10001 "$HOME"
USER 10001
EXPOSE 8888
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
