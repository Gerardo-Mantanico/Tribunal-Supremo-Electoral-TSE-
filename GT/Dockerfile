FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
# Dependencias primero: la capa se reutiliza mientras pom.xml no cambie.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline
COPY src/ src/
RUN ./mvnw -q -B -DskipTests package \
    && cp target/GT-*.jar app.jar

FROM eclipse-temurin:25-jre
ARG VERSION=dev
ARG REVISION=unknown
LABEL org.opencontainers.image.title="tse-backend" \
      org.opencontainers.image.description="Backend del sistema electoral TSE (Proyecto 1, Software Avanzado)" \
      org.opencontainers.image.version="${VERSION}" \
      org.opencontainers.image.revision="${REVISION}"
WORKDIR /app
# La aplicación corre con un usuario sin privilegios.
RUN groupadd --system app && useradd --system --gid app --no-create-home app
COPY --from=build --chown=app:app /workspace/app.jar app.jar
USER app
EXPOSE 8080
# Toda la configuración llega por variables de entorno (perfil, BD, RENAP, correo, MinIO, JWT).
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
