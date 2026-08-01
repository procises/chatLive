FROM docker.m.daocloud.io/library/maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY eureka-server/pom.xml eureka-server/pom.xml
COPY gateway/pom.xml gateway/pom.xml
COPY chat-service/pom.xml chat-service/pom.xml
COPY maven-settings.xml .
RUN mvn -B -q -s maven-settings.xml -pl eureka-server -am dependency:go-offline -DskipTests
COPY eureka-server eureka-server
COPY gateway gateway
COPY chat-service chat-service
RUN mvn -B -q -s maven-settings.xml -pl eureka-server -am package -DskipTests

FROM docker.m.daocloud.io/library/eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/eureka-server/target/eureka-server.jar app.jar
EXPOSE 8761
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
