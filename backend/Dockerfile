# --- Stage 1: Build stage ---
FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# Cache dependencies
COPY pom.xml .
RUN mvn -B dependency:resolve dependency:resolve-plugins

# Copy source code and build
COPY src ./src
RUN mvn -B clean package -DskipTests

# --- Stage 2: Lightweight Production run stage ---
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Set timezone in the runtime container
RUN apk add --no-cache tzdata
ENV TZ=Asia/Kolkata

# Create non-root user
RUN addgroup -S spring && adduser -S spring -G spring

# Copy the built jar (using wildcard to avoid version bump breakage)
COPY --from=builder --chown=spring:spring /app/target/*.jar app.jar

USER spring:spring

EXPOSE 8080

# Configure JVM limits for low-RAM containers (Render 512MB)
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]