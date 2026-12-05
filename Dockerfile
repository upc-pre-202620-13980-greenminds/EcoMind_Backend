FROM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /app

COPY . .
RUN chmod +x mvnw && ./mvnw -B clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/target/ecomind-backend-*.jar app.jar

ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 10000

ENTRYPOINT ["java", "-jar", "app.jar"]