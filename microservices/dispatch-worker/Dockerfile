FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,id=algadispatch-gradle,target=/root/.gradle,sharing=locked chmod +x gradlew && ./gradlew :microservices:dispatch-worker:bootJar --no-daemon

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /workspace/microservices/dispatch-worker/build/libs/dispatch-worker-0.0.1-SNAPSHOT.jar app.jar
COPY config/healthcheck.sh /app/healthcheck.sh
EXPOSE 8082
HEALTHCHECK --interval=5s --timeout=3s --start-period=90s --retries=24 CMD bash /app/healthcheck.sh ${PORT:-8082}
ENTRYPOINT ["java", "-jar", "app.jar"]
