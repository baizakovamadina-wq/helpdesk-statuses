## Lab 4 вЂ” REST API and Configuration

In this lab, I added a REST API to the existing Helpdesk Ticket System using Spring Boot.

### Technologies

- Java 21
- Spring Boot 3.4.5
- PostgreSQL
- Flyway
- Maven
- Swagger / OpenAPI
- Spring Boot Actuator
- JUnit and Mockito

### REST API endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | /api/v1/tickets | Create a new ticket |
| GET | /api/v1/tickets/{id} | Find a ticket by UUID |

### HTTP response codes

- 201 вЂ” Ticket created
- 200 вЂ” Ticket found
- 400 вЂ” Invalid request
- 404 вЂ” Ticket not found
- 409 вЂ” Duplicate business key
- 415 вЂ” Unsupported content type
- 500 вЂ” Internal server error

All API errors contain a code, message and correlation ID.

### Configuration

The application has two profiles: dev and prod. The dev profile is used for local development. The prod profile uses environment variables for database credentials.

Downstream configuration is managed using ConfigurationProperties. The development URL is http://localhost:9090 with a timeout of 2 seconds.

### Swagger and Actuator

Swagger UI: http://localhost:8080/swagger-ui/index.html

Available monitoring endpoints:

- /actuator/health
- /actuator/info

Sensitive endpoints such as /actuator/env and /actuator/heapdump are not exposed.

### Testing

The project includes tests for ticket status transitions, database transactions, duplicate protection, REST API validation, error responses, correlation IDs and configuration properties.

To verify the project, run:

`mvn -q verify`---

## Lab 5 вЂ” Authentication and Authorization

### Project Description

In this lab, I added authentication and authorization
to the Helpdesk Ticket System using Spring Security
and JWT tokens.

I also created a web interface inspired by a real
service desk portal.

### Technologies

- Java 21
- Spring Boot 3.4.5
- Spring Security
- OAuth2 Resource Server
- JWT (HS256)
- PostgreSQL
- Flyway
- Maven
- HTML, CSS and JavaScript
- JUnit 5 and MockMvc

### Development Accounts

| Username | Password | Role |
|----------|----------|------|
| employee | employee123 | EMPLOYEE |
| admin | admin123 | ADMIN |

These accounts are available only in the dev profile.

Passwords are encoded using BCrypt through
DelegatingPasswordEncoder.

### JWT Authentication

The application generates a JWT after successful login.

- Algorithm: HS256
- Issuer: helpdesk-statuses
- Token lifetime: 15 minutes (900 seconds)
- Claims: subject, issuer, roles, issuedAt, expiresAt
- Authorization header: Bearer token

The production JWT secret is provided through
the CSS_JWT_SECRET environment variable.

### API Endpoints

| Method | Endpoint | Access |
|--------|----------|--------|
| POST | /api/v1/auth/login | Public (dev only) |
| GET | /actuator/health | Public |
| GET | /api/me | EMPLOYEE, ADMIN |
| POST | /api/v1/tickets | EMPLOYEE, ADMIN |
| GET | /api/v1/tickets/{id} | EMPLOYEE, ADMIN |
| POST | /api/v1/tickets/{id}/start | ADMIN only |

### Role Permissions

| Action | EMPLOYEE | ADMIN |
|--------|--------|--------|
| Create ticket | Allowed | Allowed |
| View ticket | Allowed | Allowed |
| Start ticket | Forbidden | Allowed |

Only ADMIN can change a ticket status
from OPEN to IN_PROGRESS.

Authorization is implemented in both the
SecurityFilterChain and the service layer
using @PreAuthorize.

### Error Handling

The application returns consistent JSON errors
with code, message and correlationId.

- 400 вЂ” Validation error
- 401 вЂ” Missing, invalid or expired token
- 403 вЂ” Insufficient permissions
- 404 вЂ” Ticket not found
- 409 вЂ” Duplicate ticket or invalid status transition

### Web Interface

The web interface is available at:

http://localhost:8080/

The portal includes:

- Login and logout
- Current username and role
- Token expiration countdown
- Ticket creation
- Ticket search by UUID
- Ticket status management
- Role permissions table
- API response panel

JWT tokens are stored only in JavaScript memory.
Tokens are not stored in localStorage or sessionStorage.
Logout removes the token from browser memory.

### Automated Tests

The following test classes were added:

- SecurityTest
- JwtServiceTest
- AuthenticationTest
- ServiceSecurityTest

The tests cover:

- Successful authentication
- Incorrect credentials
- Missing JWT
- Invalid JWT
- Expired JWT
- Invalid signature
- JWT claims and lifetime
- Role-based access control
- Service-level authorization
- Public health endpoint

### How to Run

1. Start PostgreSQL.
2. Configure CSS_DEV_DB_PASSWORD.
3. Run Application.java with the dev profile.
4. Open http://localhost:8080/

Swagger UI:

http://localhost:8080/swagger-ui/index.html

### Build and Verification

Run:

    mvn verify

Or use IntelliJ IDEA:

Maven > Lifecycle > verify

### Conclusion

In this lab, I learned how to protect REST API
endpoints using Spring Security and JWT.

I implemented authentication, role-based access
control and service-level authorization.

I also created a web interface to demonstrate
how different users have different permissions
inside the application.

## Downstream

The Helpdesk Statuses application sends a notification using `POST /notifications` after a ticket successfully transitions from `OPEN` to `IN_PROGRESS`.

The downstream notification is a side effect executed after the database transaction commits. It is not required for the status transition to succeed.

- If the downstream request succeeds, the ticket remains `IN_PROGRESS` and the API returns HTTP 200.
- If the downstream request times out or returns HTTP 429, 5xx, or another 4xx error, the ticket remains `IN_PROGRESS` and the API returns HTTP 200.
- The failure is logged with the correlation ID.
- A repeated start request for an already started ticket does not send another notification.
- The downstream POST is attempted only once.
- No read to retry.

The downstream URL and timeout are configured through `DownstreamProperties`. The development timeout is 2 seconds.

The application provides two observability signals: logs and in-process metrics. Public Actuator exposure is limited to health and info.


## Docker

Build the application image:

    docker build -t helpdesk-statuses:lab6 .

Run the application using the production profile:

    docker run -d --name helpdesk-lab6 -p 127.0.0.1:8080:8080 -e SPRING_PROFILES_ACTIVE=prod -e CSS_DB_URL -e CSS_DB_USER -e CSS_DB_PASSWORD -e CSS_DOWNSTREAM_URL -e CSS_JWT_SECRET helpdesk-statuses:lab6

Required environment variables:

- CSS_DB_URL
- CSS_DB_USER
- CSS_DB_PASSWORD
- CSS_DOWNSTREAM_URL
- CSS_JWT_SECRET

Configure these variables before starting the container.
Production secrets are not stored in the Docker image.
The application runs as a non-root user with UID 10001.

## Observability

- Incoming requests receive a correlation ID.
- Correlation IDs are propagated to downstream requests.
- Application logs include correlation IDs.
- Micrometer records HTTP client metrics internally.
- Public Actuator exposure is limited to health and info.

| Endpoint | Expected HTTP status |
| --- | --- |
| /actuator/health | 200 |
| /actuator/info | 200 |
| /actuator/env | 404 |
| /actuator/metrics | 404 |
| /actuator/heapdump | 404 |

## Continuous Integration

GitHub Actions automatically builds and tests the
application on push and pull requests.

The CI environment uses Java 21, Maven and PostgreSQL 16.

Verification command:

    mvn -B -ntp verify

CI verifies the application before deployment.

GitHub Actions:
https://github.com/baizakovamadina-wq/helpdesk-statuses/actions


Successful CI verification: https://github.com/baizakovamadina-wq/helpdesk-statuses/actions/runs/47511434943/job/145647363787

# Final Project - Corporate HelpDesk

## Product
Corporate IT Service Desk for employee requests and technical incidents.

Core business entity: Ticket.

## Production
Website: https://helpdesk-statuses.onrender.com/
Health: https://helpdesk-statuses.onrender.com/actuator/health

## Status Transitions

| From | To | Result |
|---|---|---|
| OPEN | IN_PROGRESS | Allowed |
| IN_PROGRESS | RESOLVED | Allowed |
| OPEN | RESOLVED | Forbidden |
| RESOLVED | IN_PROGRESS | Forbidden |

Forbidden transitions prevent inconsistent ticket states.

## Final Architecture

| Module | Responsibility |
|---|---|
| helpdesk-domain | Business rules |
| helpdesk-app | Modular monolith |
| api-gateway | Frontend and API routing |
| auth-service | Authentication and employees |
| ticket-service | Ticket management |
| analytics-service | Reporting |
| notification-service | Notification records |

Each business microservice owns an independent PostgreSQL database.

Services communicate through REST API requests.

## Final Features

- Corporate web portal
- JWT authentication and role-based authorization
- Employee account management
- Temporary passwords and password changes
- Ticket ownership verification
- Complete ticket lifecycle
- Administrator analytics
- Four independent microservices
- API Gateway
- Four PostgreSQL databases
- Docker Compose
- GitHub Actions CI/CD
- Public Render deployment

## Local Microservices

Configure the local .env file and required database volumes.

Start: docker compose up -d --build

Check: docker compose ps

Website: http://localhost:8090/

Stop: docker compose down

## Deployment

Render hosts the modular monolith with PostgreSQL.
The complete microservices architecture runs locally.

Production secrets are supplied through environment variables.

GitHub Actions runs Maven verification before triggering Render deployment through a repository secret.

## Limitations

- Analytics synchronization is eventually consistent.
- Notifications are recorded, not delivered by email.
- Notification delivery has no retry or outbox.
- Public deployment uses the modular monolith.

## Author

Madina Baizakova
CSS-3008 Corporate Development
Final Semester Project, December 2026


