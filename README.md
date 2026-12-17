# Hardcore POS System

A point of sale system for cafés and restaurants with table service. Waiting staff take an order on a phone or tablet, and the kitchen sees it at once. Each restaurant runs its own installation, with its own menu and data.

**Status: early development.** The server can take orders. There are no screens yet, and there is no login, so it is not ready for real use.

## What works today

- A menu served from the database. For now it holds four sample items that restaurants cannot yet change.
- Saving an order, with an optional table number.
- Prices are set by the server from the menu, never by the device sending the order.
- Each order keeps the price it was sold at, even if the menu changes later.
- Sending the same order twice saves it once, for example after a lost reply.
- Invalid orders are refused: unknown or hidden items, and impossible quantities.

## What it will do

First version:

- An order screen for waiting staff, on a phone or tablet.
- A kitchen screen that updates without reloading.
- Staff login.
- A menu that each restaurant builds itself: its own items and prices, with no built-in dishes.
Later:

- Payments and one bill per table.
- Stock that counts down by ingredient.
- Taking orders while the internet is down.
- An overview for the owner, and sales forecasting.

## Built with

| Part | Technology | Status |
|---|---|---|
| Server | Java 21, Spring Boot 4 | In progress |
| Database | PostgreSQL 18, Flyway | In use |
| Screens | React, TypeScript | Planned |
| Analytics | Python, FastAPI | Planned |
| Tests and delivery | JUnit, Testcontainers, GitHub Actions | In use |

## Run it

You need Java 21 and Docker.

1. Create a file named `.env` in the project root:

   ```
   POSTGRES_PASSWORD=choose-a-password
   # optional: most of one item on a single order line (default 99)
   MAX_QUANTITY_PER_LINE=99
   ```

2. Start the database:

   ```
   docker compose up -d --wait
   ```

3. Start the server:

   ```
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

   On Linux or macOS, use `./mvnw spring-boot:run`.

4. Open <http://localhost:8080/api/menu-items> to see the menu.

## Test it

With Docker running:

```
cd backend
.\mvnw.cmd verify
```
