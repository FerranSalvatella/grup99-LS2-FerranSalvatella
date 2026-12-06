FROM maven:3.9-amazoncorretto-21 AS build
WORKDIR /app
COPY backend/ backend/
COPY frontend/ frontend/
WORKDIR /app/backend
RUN mvn -Pprod -DskipTests package

FROM amazoncorretto:21
WORKDIR /app
COPY --from=build /app/backend/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
