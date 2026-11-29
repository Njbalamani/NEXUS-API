FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml ./
COPY .mvn ./.mvn
COPY backend ./backend
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S nexus && adduser -S nexus -G nexus
COPY --from=build /app/backend/app/target/nexusapi.jar /app/nexusapi.jar
USER nexus
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx512m", "-Xss512k", "-XX:+UseSerialGC", "-XX:MaxMetaspaceSize=256m", "-jar", "/app/nexusapi.jar"]
