FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build

COPY pom.xml .
COPY helpdesk-domain/pom.xml helpdesk-domain/pom.xml
COPY helpdesk-app/pom.xml helpdesk-app/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY ticket-service/pom.xml ticket-service/pom.xml
COPY analytics-service/pom.xml analytics-service/pom.xml
COPY notification-service/pom.xml notification-service/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml

COPY helpdesk-domain/src helpdesk-domain/src
COPY helpdesk-app/src helpdesk-app/src

RUN mvn -B -ntp -pl helpdesk-app -am -DskipTests package

FROM eclipse-temurin:21-jre

WORKDIR /app

RUN groupadd -g 10001 appuser && \
    useradd -u 10001 -g appuser -M appuser

COPY --from=build /build/helpdesk-app/target/helpdesk-app-1.0-SNAPSHOT.jar /app/app.jar

USER 10001:10001

ENV SPRING_PROFILES_ACTIVE=prod

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
