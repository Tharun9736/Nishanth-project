FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/scholarship-guide-0.0.1-SNAPSHOT.jar app.jar
ENV DEMO_ENABLED=false \
    COOKIE_SECURE=true \
    OTP_MAX_PER_HOUR=5 \
    MAIL_ENABLED=true
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-XX:+UseSerialGC", "-jar", "/app/app.jar"]
