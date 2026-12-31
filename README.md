# FoodieHub v2.1.0 — Java 8 / Tomcat 9 backend

FoodieHub is a responsive food ordering project with a Java backend, MySQL persistence, Razorpay payment verification and WebSocket order updates.

## Stack
- Java 8
- Spring Boot 2.7.18 (last Spring Boot 2.x line; plan ongoing security maintenance)
- Maven WAR packaging
- Apache Tomcat 9
- MySQL 8
- Spring Security + BCrypt + JWT
- Spring Data JPA
- WebSocket / STOMP
- Razorpay Checkout and server-side signature verification

## Backend features in this branch
- Customer registration and login; passwords are stored as BCrypt hashes.
- JWT bearer-token authentication.
- Database-backed menu, customer accounts and orders.
- Server-side item price calculation when an order is created.
- Razorpay order creation, payment-signature verification and signed webhook handling for captured-payment events.
- Order status events over WebSocket.
- Delivery partner assignment and GPS coordinate update endpoint.
- Seed data for 115 menu dishes on first startup when the menu table is empty.
- Frontend API helper at `src/main/webapp/assets/js/foodiehub-api.js` (available as `window.FoodieHubApi`).

## Important integration status
The storefront now uses backend registration/login, server-priced order creation with server-validated coupons, Razorpay Checkout/signature verification, backend order history and authenticated WebSocket status/location updates. The cart and wishlist remain browser-local. A delivery-partner GPS portal is available at `/delivery.html`; restaurant/admin operations UI and production deployment hardening are still outstanding. Real payments remain disabled until merchant keys and webhook settings are configured.

This branch is an integration foundation, not a production-certified food delivery platform. Before accepting customers, complete restaurant/admin workflows, payment webhook deployment/testing, database migrations/backups, HTTPS, rate limiting, monitoring and security review. The delivery GPS portal requires HTTPS (or localhost) because browsers restrict geolocation on ordinary HTTP pages.

## 1. Create the MySQL database
Run the SQL in `src/main/resources/db/foodiehub-setup.sql` using a MySQL administrator. Change the example database password before running it.

Set these environment variables on the Tomcat/Jenkins runtime. Never commit actual values:
- `DB_URL` — for example `jdbc:mysql://127.0.0.1:3306/foodiehub?useSSL=true&serverTimezone=UTC`
- `DB_USERNAME`
- `DB_PASSWORD`
- `DB_DDL_AUTO` — use `update` for initial development; after reviewed schema migrations, use `validate`
- `JWT_SECRET` — a cryptographically random secret of at least 32 characters
- `JWT_EXPIRATION_MS` — optional, defaults to 86400000
- `CORS_ALLOWED_ORIGINS` — comma-separated allowed origins; default includes the supplied Tomcat host and localhost. Set your HTTPS domain here when you add one.
- `RAZORPAY_KEY_ID`
- `RAZORPAY_KEY_SECRET`
- `RAZORPAY_WEBHOOK_SECRET` — optional until Razorpay webhook is configured

The application intentionally fails to start if `JWT_SECRET` is missing or shorter than 32 characters. Use `.env.example` as a checklist only; Tomcat does not automatically load it. Set the values in the Tomcat service environment (for example, `CATALINA_BASE/bin/setenv.sh` on Linux or the Windows service environment), then restart Tomcat. Keep the real `.env` file out of Git.

## 2. Build
Use Java 8 and Maven:

```bash
mvn clean package
```

Output: `target/webapp.war`

Deploy the WAR to Tomcat 9 with context path `/webapp`. The frontend is served at `/webapp/`; APIs are served under `/webapp/api`.

## 3. Jenkins
- Build command: `mvn clean package`
- WAR/EAR pattern: `target/*.war`
- Context path: `/webapp`
- Container: Tomcat 9.x Remote
- Set database, JWT and payment environment variables securely on the Tomcat host.
- Do not store passwords, JWT secrets or Razorpay secrets in Jenkinsfiles or Git.

A GitHub Actions Maven build is included in `.github/workflows/maven.yml`.

## 4. API reference
All protected endpoints require `Authorization: Bearer <token>`.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Create customer account |
| POST | `/api/auth/login` | Login and receive JWT |
| GET | `/api/auth/me` | Current account |
| GET | `/api/menu` | Active menu |
| POST | `/api/orders` | Place an order |
| GET | `/api/orders/my` | Customer order history |
| GET | `/api/orders/{orderCode}` | Order details |
| POST | `/api/payments/razorpay/order` | Create Razorpay payment order |
| POST | `/api/payments/razorpay/verify` | Verify payment signature |
| POST | `/api/payments/razorpay/webhook` | Verify Razorpay webhook signature |
| PATCH | `/api/orders/{orderCode}/status` | Update status (ADMIN/RESTAURANT role) |
| PATCH | `/api/orders/{orderCode}/assign` | Assign delivery partner (ADMIN role) |
| PATCH | `/api/orders/{orderCode}/location` | Send GPS update (assigned DELIVERY role) |
| GET | `/api/health` | Health check |

WebSocket STOMP endpoint: `/ws`; subscribe to `/topic/orders/{orderCode}` for status/location events. STOMP CONNECT requires the customer's JWT; SUBSCRIBE authorization checks that the user owns the order, is its assigned delivery partner, or has a trusted staff role. Client SEND messages are rejected so customers cannot spoof order events.

Delivery partner portal: `/delivery.html`. A provisioned `ROLE_DELIVERY` account signs in, enters the order code assigned by an administrator, grants GPS permission and shares location updates every five seconds while the page remains open. The customer tracking view receives these updates and links to the latest map coordinates.

## 5. Provision staff roles
Public registration always creates `ROLE_CUSTOMER`. Staff accounts must be created and assigned `ROLE_ADMIN`, `ROLE_RESTAURANT` or `ROLE_DELIVERY` only through a controlled administrator process. Public registration cannot choose a role.

## 6. Razorpay setup
Create a Razorpay account and configure test keys first. Set the webhook URL to:

`https://YOUR_DOMAIN/webapp/api/payments/razorpay/webhook`

Configure the webhook secret and subscribe to `payment.captured`. Enable automatic capture in Razorpay, then test successful, failed, duplicate and mismatched payment scenarios before going live. The storefront checkout calls `FoodieHubApi.pay(orderCode, customer)`. Use Razorpay test mode first and configure automatic capture; the backend confirms the captured status, order ID and amount before marking an order paid.

## 7. Live delivery tracking
The delivery endpoint accepts latitude/longitude from the authenticated delivery account assigned to the order. A delivery-partner mobile app or GPS-enabled driver interface still needs to send these updates periodically. Customers can consume order events over STOMP/WebSocket. No real rider network or map provider is connected yet.

## Version
2.1.0
