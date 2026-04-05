FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package

FROM eclipse-temurin:21-jre
COPY --from=build /home/app/target/*.jar /app/app.jar

EXPOSE 50051
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
