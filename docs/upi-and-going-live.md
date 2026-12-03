# UPI, and what it takes to go live

## 1. How a UPI payment works

| Party | Role |
|---|---|
| Customer and UPI app | Approves with their UPI PIN |
| Customer's bank | Debits the money |
| NPCI | Runs the UPI switch between banks |
| Merchant's bank | Receives the money |
| Payment gateway (Razorpay, Cashfree, PhonePe and others) | Gives the merchant an API, callbacks and settlement |

The merchant never sees the UPI PIN.

**Ways to ask for money**

- **Intent:** a link opens the UPI app on the same phone.
- **QR:** the customer scans with their phone.
- **Collect:** the merchant sends a request to the customer's UPI ID. This is being phased out for merchant payments: gateway documentation puts it at 28 February 2026, with some exceptions. Check the current NPCI and gateway rules.

This project builds a `upi://pay` link and shows it as a QR code, so it follows the intent and QR style.

## 2. What this project does, and what a real gateway needs

| Step | Here (mock) | Real |
|---|---|---|
| Create payment | `MockUpiGateway` invents an id and link | Server calls the gateway to create an order or QR |
| Customer pays | A button imitates it | Their UPI app |
| Result | Signed webhook, `X-Signature` | The gateway's own header and format (Razorpay: `X-Razorpay-Signature`, HMAC-SHA256 of the raw body) |
| Duplicate callbacks | Ignored: status changes once | The same, plus store the event id |
| No callback | Expires after 5 minutes | Ask the gateway for the status first, then expire |
| Late money | Marked refunded | Call the refund API and track the refund until done |
| End of day | Nothing | Reconcile gateway reports with your records |

**Never** mark an order paid because the browser says so. Only the verified webhook or a server-side status check counts.

## 3. Steps to add a real gateway (test mode first)

1. Create a test account with one gateway and read its current UPI and webhook documentation.
2. Write a class implementing `PaymentGateway` that calls it. Keep the mock for local work.
3. Keep keys in environment variables, never in Git.
4. Change the webhook check to the gateway's signature format.
5. Give the gateway a public HTTPS webhook address (a tunnel while developing).
6. Add a status check before expiry, and a circuit breaker and timeouts around gateway calls.
7. Make refunds retryable.

Live payments also need a registered business, KYC with the gateway, published refund, privacy and terms pages, and tax invoices. Confirm the current requirements with the gateway.

## 4. Going live: what is missing

**Must have before real customers**

| Area | Missing |
|---|---|
| Payments | A real gateway, status check, reconciliation |
| Secrets | New JWT secret, admin password and webhook secret; mock endpoint off |
| Transport | HTTPS; backend reachable only through the gateway |
| Login | Rate limit, email verification, password reset, token revocation |
| Database | Flyway migrations (replacing `ddl-auto`), unique constraints, backups |
| Failures | A screen or job for dead-lettered messages, so no order stays unfinished |
| Orders | Delivery address, cart, invoice, cancel and refund |

**Needed to run it reliably**

- Docker images, a CI pipeline and a hosting environment.
- Kafka with 3 or more brokers and replication factor 3.
- Metrics, central logs, tracing and alerts.
- Integration tests with Testcontainers, and load tests.
- Outbox relay safe for several instances, and cleanup of sent rows.

**Good to have**

- Product photos, categories, sale start and end times.
- Server-Sent Events instead of polling for live order status.
- Email or SMS notifications.
- A record of who changed prices and roles.

## 5. Suggested order of work

1. Flyway, so database changes are safe.
2. A real gateway in test mode.
3. Login protection and secrets.
4. Docker and CI.
5. Monitoring.
6. Cart and addresses.

## 6. Sources

- [Cashfree: UPI Collect deprecation](https://www.cashfree.com/docs/payments/manage/payment-methods/upi-collect)
- [Razorpay: payment webhooks](https://razorpay.com/docs/webhooks/payments.md)
- [Razorpay: validate and test webhooks](https://razorpay.com/docs/webhooks/validate-test.md)

These are gateway documents, not NPCI circulars, and rules change. Check them again before building.
