# ---------- Stage 1: build ----------
# Builds inside Docker: whoever clones the project does not need Java or Maven installed.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copy only the pom first: if dependencies did not change, Docker reuses this cached layer.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- Stage 2: runtime ----------
# Final image contains only the JRE (much smaller than the build image).
FROM eclipse-temurin:21-jre
WORKDIR /app

# Do not run as root inside the container.
RUN useradd --system --uid 1001 spring
USER spring

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
