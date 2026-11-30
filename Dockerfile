FROM eclipse-temurin:21-jre
ARG MODULE
WORKDIR /app
RUN install -d -o 10001 -g 10001 /app/state
COPY --chown=10001:10001 ${MODULE}/target/${MODULE}-1.0.0-SNAPSHOT.jar app.jar
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
