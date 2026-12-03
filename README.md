# Kafkworking

An event-driven order system: Spring Boot 4, Kafka (KRaft) and PostgreSQL, using a choreographed saga.

## Order flow

```mermaid
flowchart TD
    A[Place order: PENDING] --> B((orders-placed)) --> C[Inventory holds stock]
    C -->|held| D((orders-reserved)) --> E[Payment creates UPI request] --> W[AWAITING_PAYMENT]
    C -->|not enough| F((orders-failed))
    W -->|webhook SUCCESS| P((orders-paid)) --> OK[COMPLETED and notification]
    W -->|webhook FAILED or expired| F
    F --> X[Order failed and stock released]
```

- UPI uses a mock gateway: no money moves.
- Events are saved in an outbox table with the data change, then sent to Kafka.
- The order id is the message key; consumers tolerate repeated events.
- A failing message is retried 3 times, then moved to a dead-letter topic (`<topic>-dlt`).

## Run

```bash
docker compose up -d kafka
./mvnw spring-boot:run
```

By default the app uses PostgreSQL on `localhost:5432`, schema `testing` (create it once with `CREATE SCHEMA testing;`).
To use the Docker database instead, run `docker compose up -d` and set
`DB_URL=jdbc:postgresql://localhost:5433/postgres?currentSchema=testing`.

Other settings: `DB_USERNAME`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`.

Swagger UI: http://localhost:8089/swagger-ui.html

## Login and roles

Roles come from the **Role master** page (`/admin/masters/roles`): create a role, tick its permissions, then give it to people under **User roles** (`/admin/roles`).

| Permission | Allows |
|---|---|
| `MANAGE_PRODUCTS` | Add products, restock, set sale prices |
| `VIEW_ALL_ORDERS` | See every customer's orders |
| `MANAGE_USERS` | See users and give them roles |
| `MANAGE_ROLES` | Create, change and delete roles |
| `VIEW_SYSTEM` | Use the Kafka test and monitoring APIs |

- `ADMIN` has every permission and `CUSTOMER` (given at sign-up) has none. Neither can be changed or deleted. `MANAGER` is a starting example.
- The first admin is created at startup: `admin@shop.local` / `admin12345`.
- Outside local use set `ADMIN_EMAIL`, `ADMIN_PASSWORD` and `JWT_SECRET` (32 characters or more) before the first start.

A database created before the role master needs `docker/upgrade-roles.sql` run once.

## Deploy with Docker

Runs the whole application on http://localhost:8088, separate from the development setup.

Create `.env.deploy` once (never commit it) with `DB_PASSWORD`, `JWT_SECRET` (32 characters or more), `PAYMENT_WEBHOOK_SECRET`, `ADMIN_EMAIL` and `ADMIN_PASSWORD`. Then:

```bash
./mvnw -q clean package -DskipTests
./mvnw -q -f api-gateway/pom.xml clean package -DskipTests
cd frontend && npm ci && npm run build && cd ..
docker compose --env-file .env.deploy -f docker-compose.deploy.yml up -d --build
```

| Task | Command (after `docker compose --env-file .env.deploy -f docker-compose.deploy.yml`) |
|---|---|
| Status | `ps` |
| Logs | `logs -f backend` |
| Stop, keep data | `down` |
| Delete data too | `down -v` |

Payments are still simulated. Do not open it to the internet without HTTPS.

## API gateway

Clients use port 8090, which forwards `/api/**` to the backend with a circuit breaker. In a second terminal:

```bash
./mvnw -f api-gateway/pom.xml spring-boot:run
```

## Frontend

With the backend and gateway running, in a third terminal (Node 22.12 or newer):

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173

## Try it

```bash
# Admin login, then add a product
curl -H "Content-Type: application/json" -d '{"email":"admin@shop.local","password":"admin12345"}' localhost:8089/api/v1/auth/login
ADMIN=<token from the reply>
curl -H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json" -d '{"name":"phone","price":100.50,"stockCount":5}' localhost:8089/api/v1/products/add

# A customer signs up, orders and pays
curl -H "Content-Type: application/json" -d '{"username":"sam","email":"sam@example.com","password":"password123"}' localhost:8089/api/v1/auth/register
TOKEN=<token from the reply>
curl -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{"productId":1,"quantity":1}' localhost:8089/api/v1/orders/place
curl -H "Authorization: Bearer $TOKEN" localhost:8089/api/v1/payments/order/1/checkout
curl -H "Authorization: Bearer $TOKEN" -X POST "localhost:8089/api/v1/mock-upi/1?result=SUCCESS"
curl -H "Authorization: Bearer $TOKEN" localhost:8089/api/v1/orders/1
```

Use the ids returned by your own database.

## More

The [learning guide](docs/learning-guide.md) explains the design, the changes and the known limits.
[UPI and going live](docs/upi-and-going-live.md) covers real payments and what is still missing.
Outside local use, also set `PAYMENT_WEBHOOK_SECRET` and `PAYMENT_MOCK_ENABLED=false`.
