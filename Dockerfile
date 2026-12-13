FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build

COPY pom.xml .
COPY helpdesk-domain/pom.xml helpdesk-domain/pom.xml
COPY helpdesk-app/pom.xml helpdesk-app/pom.xml

COPY helpdesk-domain/src helpdesk-domain/src
COPY helpdesk-app/src helpdesk-app/src

RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre

WORKDIR /app

RUN groupadd --gid 10001 appgroup \
    && useradd --uid 10001 --gid 10001 \
    --no-create-home appuser

COPY --from=build --chown=10001:10001 \
    /build/helpdesk-app/target/helpdesk-app-1.0-SNAPSHOT.jar \
    /app/app.jar

USER 10001:10001

ENV SPRING_PROFILES_ACTIVE=prod

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
