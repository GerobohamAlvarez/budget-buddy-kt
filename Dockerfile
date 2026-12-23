# syntax=docker/dockerfile:1
# Both images of the application: `backend` and `frontend`. Each build keeps its Gradle home in a cache.
FROM eclipse-temurin:21-jdk AS sources
WORKDIR /src
COPY . .
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew

FROM sources AS backend-build
RUN --mount=type=cache,id=gradle-backend,target=/root/.gradle ./gradlew :app:installDist --no-daemon -q

FROM sources AS frontend-build
RUN --mount=type=cache,id=gradle-frontend,target=/root/.gradle ./gradlew :frontend:wasmJsBrowserDistribution --no-daemon -q

FROM eclipse-temurin:21-jre-alpine AS backend
RUN adduser -S -D app
USER app
COPY --from=backend-build /src/app/build/install/app /app
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --retries=5 CMD wget -qO- http://127.0.0.1:8080/health || exit 1
CMD ["/app/bin/app"]

FROM nginx:1.29-alpine AS frontend
COPY docker/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=frontend-build /src/frontend/build/dist/wasmJs/productionExecutable /usr/share/nginx/html
HEALTHCHECK --interval=10s --timeout=3s --retries=5 CMD wget -qO- http://127.0.0.1/ >/dev/null || exit 1
