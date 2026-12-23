# Images for development, with what Gradle already built on this computer:
#   ./gradlew :app:installDist :frontend:wasmJsBrowserDevelopmentExecutableDistribution
#   docker compose -f docker-compose.yml -f docker-compose.dev.yml up --build -d
FROM eclipse-temurin:21-jre-alpine AS backend
RUN adduser -S -D app
USER app
COPY app/build/install/app/lib /app/lib
HEALTHCHECK --interval=3s --timeout=3s --start-period=30s --retries=5 CMD wget -qO- http://127.0.0.1:8080/health || exit 1
CMD ["java", "-cp", "/app/lib/*", "com.budgetbuddy.app.ApplicationKt"]

FROM nginx:1.29-alpine AS frontend
COPY docker/nginx.conf /etc/nginx/conf.d/default.conf
COPY frontend/build/dist/wasmJs/developmentExecutable /usr/share/nginx/html
