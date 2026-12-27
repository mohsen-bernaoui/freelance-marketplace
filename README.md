# Worklane: a freelance services marketplace

[![CI](https://github.com/mohsen-bernaoui/freelance-marketplace/actions/workflows/ci.yml/badge.svg)](https://github.com/mohsen-bernaoui/freelance-marketplace/actions/workflows/ci.yml)

Freelancers list services at a fixed price. Buyers order, pay, follow the work and review it. Eight
Spring Boot applications and a Node.js payment service behind one gateway, with an Angular front end
and Keycloak sign-in.

![Browsing services](docs/screenshots/home.png)

| | |
| --- | --- |
| ![An order with its messages and history](docs/screenshots/order.png) | ![The seller's desk](docs/screenshots/selling.png) |
| ![Orders and whose turn it is](docs/screenshots/orders.png) | ![A listing with its reviews](docs/screenshots/listing.png) |

## Run it

You need Docker with about 6 GB free.

```bash
docker compose up --build --wait
```

Open <http://localhost:4400>. The first build takes several minutes. Demo data is created through the
real APIs once everything has started.

| Sign in as | Password | To see |
| --- | --- | --- |
| `sami`, `lina` | `demo` | Buying: order, pay, review, complain |
| `nadia` | `demo` | Selling on the free plan (three live listings) |
| `karim` | `demo` | Selling on the Pro plan |
| `admin` | `demo` | Categories and the complaint queue |

Keycloak's console is at <http://localhost:8181> (`admin` / `admin`) and the Eureka dashboard at
<http://localhost:8761>. Stop and wipe everything with `docker compose down -v`.

**These passwords and client secrets are for your own machine.** The stack runs Keycloak in
development mode over plain HTTP and is not meant to be put on the internet as it is.

## What it does

- Public search by text and category, sorted by date or price, with ratings on every result.
- An order moves through payment, acceptance, delivery, changes and completion. Each side sees only
  the moves it can make, and a sentence saying whose turn it is.
- A message thread on every order. New replies appear without reloading, and admins can read it when
  they look into a complaint.
- Test-card payments. A declined card can be retried; a paid order that is cancelled or declined is
  refunded.
- Pro plans that lift the three-listing limit of the free plan and add a badge.
- One review per completed order, by its buyer. Complaints from either side, answered by an admin.

## How it is put together

```mermaid
flowchart LR
  Browser[Angular app] --> Nginx
  Browser -. sign in .-> Keycloak
  Nginx --> Gateway[Spring Cloud Gateway]
  Gateway --> Category & Listing & Order & Subscription & Review & Complaint
  Gateway --> Payments[Payments, Node.js]
  Category & Listing & Order & Subscription & Review & Complaint --> MySQL[(MySQL, one database each)]
  Payments --> Mongo[(MongoDB)]
  Payments -- paid --> Order
  Payments -- plan bought --> Subscription
  Order -- refund --> Payments
```

Every service registers with Eureka and finds the others by name.

| Part | Built with |
| --- | --- |
| Services, gateway, registry | Java 17, Spring Boot 4.2, Spring Cloud 2026.0, Spring Security, JPA, Flyway |
| Payments | Node.js 24, Express, Mongoose, optional Stripe test mode |
| Web | Angular 22, Angular Material, RxJS |
| Data and sign-in | MySQL 8.4, MongoDB 7, Keycloak 26 |
| Delivery | Docker Compose, GitHub Actions |

### Decisions worth a look

- **Every service checks the token itself** (signature, issuer and audience). Nothing is trusted for
  having come through the gateway.
- **Prices never come from the browser.** Orders copy them from the listing and the payment service
  reads them from the order or the plan.
- **No double charging.** Each purchase has a unique key in the database, so two requests at the same
  moment produce one charge. See `payment-service/src/checkout.js`.
- **Money and order state stay in step.** If the order service is down after a charge, the payment
  service retries. If the order was cancelled meanwhile, the money goes back.
- **Service-to-service calls** to `/internal` endpoints need a token with a `service` role, obtained
  with client credentials. The gateway has no route to them.
- **Order rules live in one place**, `OrderAction.java`: who may do what, from which state. The API
  tells the screen which buttons to show.

## Tests

| What | Command |
| --- | --- |
| Java services against a real MySQL (Testcontainers, needs Docker) | `./mvnw verify` |
| Payment service | `cd payment-service && npm ci && npm test` |
| Angular | `cd web && npm ci && npx ng test --watch=false` |
| Browser tests on the running stack, with accessibility scans | `cd e2e && npm ci && npx playwright install chromium && npx playwright test` |

## Optional: Stripe

Set `STRIPE_SECRET_KEY` to a Stripe **test** key before starting and the same screens charge through
Stripe's test mode. Without it a stand-in provider accepts the working test card and refuses the
other. The Stripe path has not been run against Stripe here.

## Background

This began in late 2023 as a university microservices project. This version is a 2026 rewrite: new
data model and rules, sign-in enforced in every service, a payment flow that cannot charge twice, a new
front end, demo data and tests.

## Known limits

- One MySQL server holds all the service databases.
- Listing results ask two other services for badges and ratings; there is no cache.
- No file uploads or seller payouts. Messages are fetched every ten seconds rather than pushed, and there are
  no notifications for them.
- A browser scan found no WCAG A or AA violations on the tested pages. It has not been checked with a
  screen reader.

## Licence

[MIT](LICENSE)
