# Learning guide

Read it with the code open. Package root: `src/main/java/com/kafkaworking/project`.

## 1. The project in one paragraph
An order system built with Spring Boot 4, Kafka (KRaft) and PostgreSQL. A customer places an order, stock is held, a UPI payment is requested, and the order completes or fails depending on the result. The steps talk through Kafka events (a choreography-based saga). It is **one application**, not microservices. The UPI gateway is a **mock**: no money moves.

## 2. The flow

```
React -> API gateway (8090) -> backend (8089)
POST /orders/place ── stock check, then order PENDING + outbox row ──> orders-placed
orders-placed    -> Inventory holds stock ──> orders-reserved      (or orders-failed: OUT_OF_STOCK)
orders-reserved  -> Payment creates UPI request ──> orders-awaiting-payment
customer pays    -> gateway calls POST /payments/webhook
   SUCCESS ──> orders-paid   -> order COMPLETED, notification sent
   FAILED  ──> orders-failed -> order PAYMENT_FAILED, stock released
   no answer in 5 minutes ──> orders-failed -> order PAYMENT_EXPIRED, stock released
```

Order status: `PENDING -> AWAITING_PAYMENT -> COMPLETED / PAYMENT_FAILED / PAYMENT_EXPIRED / OUT_OF_STOCK`
Payment status: `CREATED -> SUCCESS / FAILED / EXPIRED`, and `EXPIRED -> REFUNDED` if money arrives late.

## 3. What was changed, and why

| Before | After | Why it matters |
|---|---|---|
| Out of stock only printed a message | Order fails with a reason | A saga needs a path for every failure |
| Read stock, then save it | One `UPDATE ... WHERE stockCount >= quantity` | Two consumers can no longer oversell |
| Repeated event deducted stock again | `StockReservation` row per order | Kafka can deliver a message more than once |
| Client sent the total price | Server calculates it | Never trust the client with money |
| Sent to Kafka inside the transaction | Commit first, then send and wait | Consumers never see data that was rolled back |
| Payment approved instantly by a limit check | UPI request, callback, expiry, refund | Real payments are asynchronous |
| Payment first, then stock | Stock first, then payment | Customers are not charged for missing items |
| Events sent directly after saving | Transactional outbox | Events survive a Kafka outage |
| Status checks scattered | State machine in `OrderStatus` | Allowed changes are in one place |
| Out-of-stock orders were created | Early check with `OrderValidator` | Immediate answer to the customer |
| Some topics not declared | All declared with 12 partitions | Matches consumer concurrency |
| One bad message could loop | `ErrorHandlingDeserializer` and dead-letter topic | The partition keeps moving |
| Entities used as request bodies | Request DTOs with validation | A client cannot overwrite records by sending an id |
| `System.out`, field `@Autowired`, `Double` | SLF4J, constructor injection, `BigDecimal` | Standard practice; exact money values |

Also: springdoc 3.0.3 for Boot 4, new Jackson serializers, settings from environment variables, PostgreSQL in Docker Compose.
Removed: `orders-completed` and the mock bank limit.

## 4. Where everything is

| File | What to learn from it |
|---|---|
| `service/OrderService` | Creates orders; status only moves forward |
| `service/InventoryService` | Hold and release stock |
| `service/PaymentService` | Payment request, callback, expiry, refund |
| `service/EventPublisher` | Send and wait for Kafka to confirm |
| `outbox/Outbox`, `OutboxRelay` | Save events with the data, send them afterwards |
| `validation/OrderValidator`, `StockValidator` | Rules checked before an order is created |
| `entity/OrderStatus` | The order state machine |
| `api-gateway/` (separate app) | Routing, circuit breaker, fallback |
| `security/` | Tokens, URL rules, order ownership, first admin |
| `controller/AuthController` | Register, login, current user |
| `service/NotificationService` | Simple consumers |
| `service/KafkaService` | Producer for the user-activity endpoint |
| `service/ThroughputMonitor` | `@Scheduled` and `AtomicInteger` |
| `gateway/PaymentGateway`, `MockUpiGateway` | Interface so a real provider can be plugged in |
| `gateway/WebhookSignature` | HMAC verification |
| `controller/PaymentController` | Checkout and webhook endpoints |
| `controller/MockUpiController` | Imitates the customer; local only |
| `controller/ApiExceptionHandler` | Consistent error responses |
| `repository/PaymentRepository` | Conditional status change |
| `config/KafkaConfig` | Topics, retries, dead letters |
| `resources/application.yml` | All settings |

## 5. Concepts to understand

- **Topic, partition, key:** the order id is the key, so one order's messages in a topic share a partition and stay in order.
- **Consumer group:** each group gets every message once between its members. Inventory and the order service both read `orders-failed` because they are in different groups.
- **At-least-once delivery:** duplicates happen, so consumers must be idempotent.
- **Saga and compensation:** no single transaction spans the flow; a failure is undone by another step (release stock, refund).
- **No order across topics:** `orders-paid` may be handled before `orders-awaiting-payment`, so `updateStatus` never reopens a finished order.
- **Transactional outbox:** the data change and its event are saved in one transaction; `OutboxRelay` sends the event later. Nothing is lost if Kafka is down, but an event can be sent twice.
- **State machine:** `OrderStatus.next()` lists allowed changes, applied by one conditional update.
- **API gateway:** one entry point for clients, forwarding `/api/**` to the backend.
- **Circuit breaker:** after repeated failures it stops calling the backend and answers 503 at once, then tries again after 10 seconds.
- **Race condition:** the callback and the expiry job can act at the same moment. `changeStatus` lets only one win.
- **Webhook security:** signature over the raw body, then an amount check.

## 6. Try it yourself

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

Use the ids returned by your own database. Then try: `result=FAILED`, waiting 5 minutes (or set `PAYMENT_EXPIRY=30s`), and a quantity larger than the stock. Watch the log each time.

## Login and authorization

```
register / login -> password checked against a BCrypt hash -> signed token (JWT, 2 hours)
every request    -> Authorization: Bearer <token> -> signature checked -> user id -> role and its permissions read from the database
```

- **Authentication** is who you are (the token). **Authorization** is what you may do (the role's permissions and ownership).
- `security/SecurityConfig` holds the URL rules; `security/OrderAccess` checks that an order is yours.
- **Role master (dynamic roles):** roles are rows in `test_role`, permissions per role in `test_role_permission`. Permissions are an enum in code, because each one protects particular APIs.
- URL rules check permissions (`hasAuthority`), never role names, so a new role needs no code change.
- `ADMIN` always has every permission; `CUSTOMER` has none. Both are locked.
- No privilege escalation: you can only grant permissions you hold, and only an admin can give or remove `ADMIN`.
- A role that still has users cannot be deleted.
- The token only says who you are. Permissions are read from the database on each request, so changes work at once. The cost is a few queries per request.
- Nobody can change their own role assignment, so one admin always remains.
- The user id comes from the token, never from the request body.
- Someone else's order returns 404, so order ids cannot be probed.
- Registration has no role field, so nobody can make themselves admin.

### Sales and stock

- A product has a `price` and an optional `salePrice`. The server charges `sellingPrice`; the order keeps the total it was placed with.
- Editing a product never writes the stock number. Restock adds with one `UPDATE`, so it cannot undo a reservation made at the same moment.
- Hibernate `ddl-auto` added the role column but would not remove its old check rule on role names; `docker/upgrade-roles.sql` does. This is why real projects use Flyway.
- No server session, so no CSRF risk from cookies and any backend copy could verify a token.
- The token is in `localStorage`: simple, but readable by injected script. An HttpOnly cookie plus CSRF protection is the stricter choice.

## Frontend (React + Vite)

| File in `frontend/src` | What to learn from it |
|---|---|
| `App.jsx` | Routes and the navigation bar |
| `auth.jsx` | Login state with context; `Protected` routes |
| `api.js` | All backend calls, sends the token, signs out on 401 |
| `usePolling.js` | A custom hook that reloads data |
| `pages/` | Home, shop, product, login, my orders, order, admin, not found |
| `components/OrderTracker`, `UpiCheckout` | Order steps; QR code and mock payment |
| `styles.css` | Animations, dark mode, phone layout, reduced motion |

Routes: `/`, `/shop`, `/sale`, `/manage`, `/admin/roles`, `/admin/masters/roles`, `/product/:id`, `/login`, `/register`, `/orders`, `/orders/:id`, `/admin`.

Hiding a page in React is only convenience; the backend enforces the rules.

**Why polling?** It is the simplest way to show asynchronous progress. Server-Sent Events or WebSockets would push updates instead.
The proxy exists only in development; a deployment needs a reverse proxy or CORS configuration, and must serve `index.html` for every page route.

## 7. Interview questions

**Why UPI with a webhook?** The customer approves in another app, so the result arrives later.
**What if the webhook comes twice?** The status changes only from `CREATED`; so a repeat writes no new events.
**Why check stock twice?** The early check can be stale; the conditional update is the guarantee.
**Why the outbox?** A database and Kafka cannot share a simple transaction.
**Where is the circuit breaker, and why there?** In the gateway, around the only network call to another service of ours.
**What if it never comes?** The request expires and stock is released.
**What if money arrives after expiry?** It is refunded.
**How do you know the webhook is genuine?** HMAC-SHA256 signature with a shared secret.
**How do you prevent overselling?** A conditional update in the database.
**Why JWT instead of sessions?** The server stores nothing per login. The cost: a token cannot be revoked before it expires.
**How are passwords stored?** As BCrypt hashes, which are salted and deliberately slow.
**401 or 403?** 401: not logged in or bad token. 403: logged in but not allowed.
**Can a user give themselves a role?** No. Changing roles needs `MANAGE_USERS`, never works on yourself, and the token carries no role.
**Role or permission?** A permission is one thing the code allows; a role is a named set of them that an admin edits at run time.
**How do you remove access immediately?** Permissions are looked up on every request.
**How would you take real UPI payments?** See [UPI and going live](upi-and-going-live.md).
**Is it production ready?** No. See below.

## 8. Known limits (say these honestly)

1. The gateway is a mock. A real one needs its own API, signature format and status query.
2. The outbox relay supports one backend instance only, and sent rows are never cleaned up.
3. The circuit breaker is not around the payment provider, because the mock makes no network call. Add one with a real gateway.
4. A real system should ask the gateway for the status before expiring a payment.
5. Login has no rate limit, email check, password reset or token revocation (logout only forgets the token in the browser). The default JWT secret, admin password and webhook secret are public, and the mock endpoint lets customers mark their own orders paid. Change them and set `PAYMENT_MOCK_ENABLED=false` outside local use. Port 8089 is also still reachable directly.
6. No database migrations, and no unique constraint on one payment per order.
7. Dead-lettered messages leave orders unfinished.

## 9. Practice exercises
1. Delete sent outbox rows after a week.
2. Limit failed login attempts.
3. Add the unique constraint with Flyway.
4. Add rate limiting to the gateway.
