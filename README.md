# Micro-services

Spring Boot 4.2 / Spring Cloud 2026.0 microservices on Java 21.

```
                    ┌──────────────────┐
  client ──────────▶│ api-gateway :8080│
                    └────────┬─────────┘
           lb://user-service │ lb://product-service │ lb://order-service
        ┌────────────────────┼───────────────────────┐
        ▼                    ▼                       ▼
 user-service :8081   product-service :8082   order-service :8083 ──Feign──▶ user / product
        │                    │                       │
     user_db             product_db               order_db        (PostgreSQL)

 discovery-server :8761 (Eureka)  ◀── every service registers here
 config-server    :8888           ◀── every service pulls its config here
```

## Layout

```
micro-services/
├── pom.xml                      # aggregator: builds every module
├── docker-compose.yml           # whole stack + PostgreSQL
├── infrastructure/postgres/     # init.sql creates one DB per service
├── discovery-server/            # Eureka server
├── config-server/
│   └── src/main/resources/config/   # central config, one file per service
│       ├── application.yml          #   shared by all
│       ├── api-gateway.yml          #   gateway routes
│       ├── user-service.yml
│       ├── product-service.yml
│       └── order-service.yml
├── api-gateway/                 # Spring Cloud Gateway (WebFlux)
├── user-service/
├── product-service/
└── order-service/               # calls user + product via OpenFeign
```

Each business service is laid out the same way:

```
src/main/java/com/example/<service>/
├── controller/   REST endpoints
├── service/      business logic
├── repository/   Spring Data JPA
├── entity/       JPA entities
├── dto/          request/response records
├── exception/    errors → RFC 7807 ProblemDetail
└── client/       (order-service only) Feign clients for other services
```

Every service is a standalone Maven project with its own `mvnw` and `Dockerfile`, so it can be built and deployed on its own.

## Run

**Everything in Docker:**

```bash
docker compose up -d --build
```

**Locally (from the IDE or terminal).** Start PostgreSQL, then start the services in this order:

```bash
docker compose up -d postgres
./mvnw clean package -DskipTests
java -jar discovery-server/target/*.jar
java -jar config-server/target/*.jar
java -jar api-gateway/target/*.jar
java -jar user-service/target/*.jar
java -jar product-service/target/*.jar
java -jar order-service/target/*.jar
```

Eureka dashboard: http://localhost:8761

## Try it (through the gateway)

```bash
curl -X POST localhost:8080/api/users -H 'Content-Type: application/json' \
  -d '{"name":"Dara","email":"dara@example.com"}'

curl -X POST localhost:8080/api/products -H 'Content-Type: application/json' \
  -d '{"name":"Keyboard","description":"Mechanical","price":49.90,"stock":10}'

curl -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
  -d '{"userId":1,"productId":1,"quantity":2}'

curl localhost:8080/api/orders?userId=1
```

| Service         | Endpoints                                   |
|-----------------|---------------------------------------------|
| user-service    | `GET/POST /api/users`, `GET/PUT/DELETE /api/users/{id}` |
| product-service | `GET/POST /api/products`, `GET/PUT/DELETE /api/products/{id}` |
| order-service   | `GET /api/orders[?userId=]`, `GET /api/orders/{id}`, `POST /api/orders` |

## Adding a new service

1. Generate it at start.spring.io with *Web, Data JPA, PostgreSQL, Validation, Lombok, Actuator, Eureka Discovery Client, Config Client*.
2. Copy `application.yml` from an existing service and change the name and port.
3. Add `config-server/src/main/resources/config/<name>.yml` and a route in `api-gateway.yml`.
4. Add the database to `infrastructure/postgres/init.sql`, the module to `pom.xml`, and the service to `docker-compose.yml`.

## Before going to production

- Change `ddl-auto: update` to Flyway or Liquibase migrations.
- Move the config server from `native` to a `git` backend.
- Add security (for example OAuth2/JWT at the gateway), resilience (Resilience4j), and tracing.
# micro-services
