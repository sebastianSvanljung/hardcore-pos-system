# Stage 1: an order from the till to the kitchen screen

Status: approved 2026-12-16; two rules marked "added in planning" await review. Date: 2026-12-16.

## Why

The product is a POS for a café that could be sold to real businesses and shown in job applications. Stage 1 builds the thinnest version that goes through every main layer once, so it can be run, understood and extended.

## What it does

1. Staff tap menu items on the till and send the order.
2. The server checks it, prices it and saves it.
3. The kitchen screen shows it without a page refresh.
4. The kitchen marks it ready, and it leaves the screen.

```
TILL (A)                                KITCHEN
+----------------+------------------+   +-----------+  +-----------+
| [Latte]        | Order A-57       |   | A-56      |  | A-57      |
| [Cappuccino]   | 2 x Latte   7.00 |   | 1 x Tea   |  | 2 x Latte |
| [Tea]          | 1 x Muffin  2.50 |   |           |  | 1 x Muffin|
| [Muffin]       | Total       9.50 |   | [ Ready ] |  | [ Ready ] |
|                | [ Send order ]   |   +-----------+  +-----------+
+----------------+------------------+
```

## Not in stage 1

Payments and the ledger, stock and recipes, offline syncing, login, menu editing, tax, owner dashboard, QR ordering, Python analytics, deployment, Redis, more than one location. The LLM feature is left out until the user asks for it.

Because there is no login, stage 1 runs on the developer's computer only and must not be put online.

## Assumptions to correct

- Table service (agreed 2026-12-17): waiting staff take orders. An order has a table number; a counter sale has none.
- One currency. The interface is in English.
- The menu is a small fixed list loaded by a database migration.

## Approaches to the build order

| Approach | Trade-off |
|---|---|
| A. One order through every layer (chosen) | Something works early; offline has to be allowed for in advance |
| B. Java core first, screens later | Cleaner backend learning; nothing to show for a long time |
| C. Offline till first | Tackles the hardest risk early; hardest place to start learning |

## Parts

- `backend/`: Java 21, Spring Boot, Maven wrapper, Flyway.
- `frontend/`: one React + TypeScript app with a till page and a kitchen page. One app keeps the setup small; it can be split later.
- PostgreSQL in Docker Compose, on host port 5433 because a local PostgreSQL 16 is installed.
- GitHub Actions runs all tests on every pull request.

## Data

| Table | Holds |
|---|---|
| `menu_item` | name, price in minor units (cents), active flag |
| `customer_order` | id (UUID), ticket label, optional table number, status `NEW` or `READY`, time created |
| `order_line` | order, menu item, item name and unit price as sold, quantity |

Money is always a whole number of minor units. An order line keeps the price it was sold at, so a later menu change does not rewrite history.

## Messages between screens and server

| Call | Effect |
|---|---|
| `GET /api/menu-items` | Active menu items |
| `POST /api/orders` | Create an order from an id, a ticket label and lines of item and quantity |
| `GET /api/orders?status=NEW` | Open orders |
| `POST /api/orders/{id}/ready` | Mark ready; repeating it changes nothing |
| WebSocket topic `/topic/orders` | Server announces created and changed orders |

## Rules that matter

- The server takes prices from the menu, never from the till.
- The till creates the order id. Sending the same id again returns the saved order instead of creating a second one.
- The till creates the ticket label from its till code and a counter it keeps (`A-57`), so two tills cannot produce the same label once offline selling arrives.
- A table number is 1 or higher. The same id with a different table is refused.
- An order needs at least one line. Quantity is at least 1 and at most the restaurant's limit, 99 unless it sets another. Unknown or inactive items are rejected.
- The server announces an order only after the database has saved it.
- The kitchen screen reloads the open orders every time it connects, so orders sent while it was disconnected are not lost.
- If sending fails, the till says so, keeps the basket and retries with the same id.
- Added in planning: until a send is confirmed, the basket is locked, and the server refuses the same id with different items. Otherwise items added after a lost reply would silently never reach the kitchen.
- Added in planning: the kitchen screen shows a warning while it is disconnected.

## Code and safety rules

- Readable names, no single-letter names, no clever tricks. No `any` in TypeScript.
- Secrets come from `.env`, which is not committed. The README names the settings it needs.
- Work happens on a branch and reaches `main` by pull request. Ask before every commit, push and merge.

## Tests

- Java: JUnit 5 with Testcontainers against a real PostgreSQL. Covers pricing, rejected input and sending an order twice.
- Frontend: Jest with React Testing Library. Covers the basket total and a failed send.
- End to end: one Playwright test in which an order sent on the till appears on the kitchen screen.

## Done when

- One command starts the database, and the backend and frontend each start with one more.
- An order appears on an open kitchen screen without a refresh.
- All tests pass locally and in CI.

## Left to the builder

Package layout, component breakdown, styling, how Spring Boot loads `.env`, and the Jest setup for TypeScript.
