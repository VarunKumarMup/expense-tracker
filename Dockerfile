# Multi-stage build: compile with a full JDK, then ship only a slim JRE + the jar.
# (Railway doesn't need this — its Nixpacks builder handles the build — but a
# Dockerfile makes the app portable to any container host and is nice to show.)

# ---- Build stage: produce the single runnable "fat" jar ----
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app

# Copy the Maven wrapper + pom first so downloaded dependencies become their own
# cached layer — they're only re-fetched when pom.xml actually changes.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

# Now copy the source and build the jar.
COPY src/ src/
RUN ./mvnw -B -q -DskipTests clean package

# ---- Run stage: a slim JRE image with just the jar ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/expense-tracker-0.0.1-SNAPSHOT.jar app.jar

# The app reads $PORT at runtime (see application.yml), defaulting to 8080.
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
