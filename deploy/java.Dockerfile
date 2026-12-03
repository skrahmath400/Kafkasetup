# Runs a jar that was already built on this machine (used for the backend and the gateway)
FROM eclipse-temurin:17-jre-alpine
ARG JAR
WORKDIR /app
COPY ${JAR} app.jar
# Do not run as root
RUN adduser -D app
USER app
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "app.jar"]
