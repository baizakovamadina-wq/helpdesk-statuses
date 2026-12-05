FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build

COPY pom.xml .

RUN mvn -B -ntp dependency:go-offline

COPY src ./src

RUN mvn -B -ntp -DskipTests package


FROM eclipse-temurin:21-jre

WORKDIR /app

RUN groupadd --gid 10001 appgroup \
    && useradd --uid 10001 --gid 10001 \
    --no-create-home appuser

COPY --from=build --chown=10001:10001 \
    /build/target/helpdesk-statuses-1.0-SNAPSHOT.jar \
    /app/app.jar

USER 10001:10001

ENV SPRING_PROFILES_ACTIVE=prod

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]