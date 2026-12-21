# Lizyea Bank API

A REST backend for a simple banking system built with Spring Boot 4 and Java 21. It handles user registration and JWT-based login, bank accounts with multiple currencies, and transfers between accounts. Transaction events are published to RabbitMQ and processed asynchronously. The whole stack runs in Docker Compose.

## Live Demo

The API is deployed at **https://lizyea-bank-api.onrender.com**. Swagger UI is available at https://lizyea-bank-api.onrender.com/swagger-ui/index.html.

The app runs on Render's free tier, which sleeps after a period of inactivity. The first request after a pause can take up to a minute while the service wakes up.

Try it with curl:

```bash
BASE=https://lizyea-bank-api.onrender.com

# 1. Register a user
curl -X POST $BASE/auth/register -H "Content-Type: application/json" \
  -d '{"email":"you@example.com","password":"YourPassword123"}'

# 2. Log in and copy the token from the response
curl -X POST $BASE/auth/login -H "Content-Type: application/json" \
  -d '{"email":"you@example.com","password":"YourPassword123"}'

# 3. Create a USD account (replace <token> with the value from step 2)
curl -X POST $BASE/accounts -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" -d '{"currency":"USD"}'
```

Accounts are private to the user who created them. Requests for another user's account return `404`.

## Tech Stack

- **Framework:** Spring Boot 4.0.5 (Spring Web MVC)
- **Language:** Java 21
- **Database:** MySQL 8.0, accessed through Spring Data JPA / Hibernate
- **Messaging:** RabbitMQ (Spring AMQP)
- **Security:** Spring Security with JWT authentication (jjwt 0.12.6)
- **API documentation:** SpringDoc OpenAPI 2.8.8 (Swagger UI)
- **Testing:** JUnit 5, Spring Boot Test, Spring Security Test, H2 in-memory database
- **Containerization:** Docker, Docker Compose

## Prerequisites

- JDK 21
- Docker and Docker Compose (for the full stack)
- Maven is optional, because the project includes the Maven wrapper (`./mvnw`)

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/IllyaKozlinets/Lizyea-Bank-API.git
cd Lizyea-Bank-API
```

### 2. Build the JAR (only needed for running without Docker)

```bash
./mvnw clean package
```

This compiles the code, runs the tests, and produces `target/Lizyea-0.0.1-SNAPSHOT.jar`. To skip the tests, add `-DskipTests`.

### 3. Run with Docker Compose (recommended)

Create a `.env` file in the project root with the database password and the JWT signing secret:

```env
DB_PASSWORD=your_strong_password
JWT_SECRET=replace_with_a_random_string_of_at_least_64_bytes
```

Generate a suitable secret with `openssl rand -base64 64`. The app will not start without `JWT_SECRET`.

Then start everything:

```bash
docker compose up -d --build
```

This starts four containers:

| Service   | Purpose                        | Host port(s)        |
|-----------|--------------------------------|---------------------|
| `app`     | The Spring Boot API            | 8080                |
| `db`      | MySQL 8.0 (database `myapp`)   | 3307 (maps to 3306) |
| `rabbitmq`| RabbitMQ with management UI    | 5672, 15672         |
| `redis`   | Redis 7 (see note below)       | 6379                |

The RabbitMQ management UI is at http://localhost:15672 (default login `guest` / `guest`).

### 4. Run locally without Docker

The app reads its database and RabbitMQ settings from environment variables. Start MySQL and RabbitMQ first (for example, `docker compose up -d db rabbitmq`), then set these variables and run the JAR:

```bash
export SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/myapp
export SPRING_DATASOURCE_USERNAME=root
export SPRING_DATASOURCE_PASSWORD=your_password
export SPRING_RABBITMQ_HOST=localhost
export JWT_SECRET=$(openssl rand -base64 64)
java -jar target/Lizyea-0.0.1-SNAPSHOT.jar
```

RabbitMQ must be running for the transfer flow to work, so start it with `docker compose up -d rabbitmq`.

## Access Points

- **API base URL:** http://localhost:8080
- **Swagger UI:** http://localhost:8080/swagger-ui/index.html
- **OpenAPI spec:** http://localhost:8080/v3/api-docs

## Authentication

Public endpoints are `/auth/**` and the Swagger UI. Every other endpoint requires a JWT.

1. Register with `POST /auth/register`.
2. Log in with `POST /auth/login` to receive a token.
3. Send the token on each request:

```http
Authorization: Bearer <token>
```

The logged-in user is identified from the token. Account endpoints and transfers only work on accounts that belong to that user. Requests for another user's account return `404`.

## API Endpoints

| Method | Endpoint                   | Description                     | Auth required |
|--------|----------------------------|---------------------------------|---------------|
| POST   | `/auth/register`           | Register a new user             | No            |
| POST   | `/auth/login`              | Obtain a JWT token              | No            |
| GET    | `/accounts`                | List the current user's accounts| Yes           |
| POST   | `/accounts`                | Create an account for the current user | Yes    |
| GET    | `/accounts/{id}`           | Get an account by id            | Yes           |
| PUT    | `/accounts/{id}/currency`  | Change an account's currency    | Yes           |
| DELETE | `/accounts/{id}`           | Delete an account               | Yes           |
| POST   | `/api/transfers`           | Transfer from one of your accounts to any account | Yes |

Full request and response schemas are in Swagger UI.

## Architecture

- **Controller layer:** REST endpoints (`AuthController`, `AccountController`, `TransactionController`)
- **Service layer:** business logic for accounts, transactions, authentication, and user lookup
- **Repository layer:** Spring Data JPA repositories for users, accounts, and transactions
- **Messaging:** `TransactionService` publishes a `TransactionCreatedEvent` to a RabbitMQ queue, and `TransactionEventConsumer` processes it asynchronously
- **Security:** `JwtAuthenticationFilter` validates tokens on each request; `SecurityConfig` defines public and protected routes
- **Error handling:** `GlobalExceptionHandler` returns consistent error responses

## Running Tests

```bash
./mvnw test
```

The tests use the H2 in-memory database (`src/test/resources/application.properties`). They cover the authentication, account, transaction, and customer user services, including checks that users cannot access or move money from other users' accounts.

## Deployment

The app runs as a Docker container and needs two external services: a MySQL database and a RabbitMQ broker. Set these environment variables on the hosting platform:

| Variable | Example |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://<host>:<port>/<database>` |
| `SPRING_DATASOURCE_USERNAME` | database user |
| `SPRING_DATASOURCE_PASSWORD` | database password |
| `SPRING_RABBITMQ_HOST` | broker host |
| `SPRING_RABBITMQ_PORT` | `5671` for a TLS broker |
| `SPRING_RABBITMQ_USERNAME` | broker user |
| `SPRING_RABBITMQ_PASSWORD` | broker password |
| `SPRING_RABBITMQ_VIRTUAL_HOST` | broker virtual host |
| `SPRING_RABBITMQ_SSL_ENABLED` | `true` for a TLS broker |
| `JWT_SECRET` | random string of at least 64 bytes |

The Dockerfile builds the JAR inside Docker, so the host only needs to build the image from the repository. The hosting platform provides `PORT`, which the app uses automatically.

## Known Issues and Notes

- **The schema is managed by Hibernate.** `spring.jpa.hibernate.ddl-auto=update` creates and updates tables on startup. Flyway is not used. For a production system, versioned migrations would be the better approach.
- **Redis is not used yet.** The Redis container is defined in Docker Compose, but no code connects to it.

## What I Learned

- Building REST APIs with Spring Boot and Spring Security
- Securing endpoints with JWT authentication and a custom filter
- Designing a JPA data layer and working with MySQL
- Publishing and consuming asynchronous events with RabbitMQ
- Writing unit and integration tests for service-layer logic
- Containerizing a multi-service application with Docker Compose
