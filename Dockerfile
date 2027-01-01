FROM eclipse-temurin:21-jre

LABEL org.opencontainers.image.source="https://github.com/NoteAlone/NoteAlone_BE"

RUN useradd --system --no-create-home app

WORKDIR /app
COPY build/libs/*.jar app.jar

USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
