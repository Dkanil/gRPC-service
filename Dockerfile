FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre
COPY --from=build /app/target/gRPC-service-1.0-SNAPSHOT.jar /app/app.jar

EXPOSE 50051
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
