# Build stage
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

# Run stage — minimal JRE with busybox for healthcheck
FROM eclipse-temurin:17-jre-alpine
ARG PROFILE=docker
ARG APP_VERSION=0.0.1-SNAPSHOT

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app
COPY --from=build /build/target/backend-*.jar /app/app.jar

RUN mkdir -p /app/images && chown -R appuser:appgroup /app
USER appuser

EXPOSE 8088

ENV JAVA_OPTS="-Xms256m -Xmx512m"
ENV SPRING_PROFILES_ACTIVE=${PROFILE}

HEALTHCHECK --interval=30s --timeout=10s --retries=3 \
  CMD wget -q --spider http://localhost:8088/api/v1/public/categories || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar --spring.profiles.active=$SPRING_PROFILES_ACTIVE"]
