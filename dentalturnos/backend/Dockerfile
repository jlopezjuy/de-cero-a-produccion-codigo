# syntax=docker/dockerfile:1
# Multi-stage: the JDK and Maven stay in the build stage; the final image has only a JRE and the jar.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY . .
# The cache mount keeps downloaded dependencies between builds without putting them in an image layer.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp -Pprod -DskipTests package \
 && cp target/dentalturnos-*.jar /app.jar

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 --no-create-home --shell /usr/sbin/nologin app
WORKDIR /app
COPY --from=build --chown=app:app /app.jar /app/app.jar
USER app
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -Duser.timezone=UTC"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
