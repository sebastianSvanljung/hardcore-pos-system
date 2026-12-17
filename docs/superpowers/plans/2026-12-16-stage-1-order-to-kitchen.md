# Stage 1: Order to Kitchen Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** An order entered on the till is saved and appears on the kitchen screen without a page refresh, where it can be marked ready.

**Architecture:** A Spring Boot server owns prices and orders in PostgreSQL and announces changes over STOMP after each commit. One React app serves `/till` and `/kitchen`; the Vite dev server forwards `/api` and `/ws` to the server.

**Tech Stack:** Java 21, Spring Boot 4.2.0, Maven wrapper, Flyway, PostgreSQL 18 in Docker, React 19 + TypeScript + Vite 8, `@stomp/stompjs` 7, Jest 30 with `@swc/jest`, Playwright, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-16-stage-1-order-to-kitchen-design.md`

## Global Constraints

- Readable names, no single-letter names, no clever tricks. No `any` in TypeScript; use `unknown`.
- Money is a whole number of minor units everywhere. Convert to decimals only for display.
- Secrets come from `.env` (never committed). The README names the settings.
- PostgreSQL is published on host port 5433.
- Java package: `com.hardcorepos`.
- Spring Boot 4 uses new names (`spring-boot-starter-webmvc`, Jackson 3 under `tools.jackson`, `AutoConfigureMockMvc` under `org.springframework.boot.webmvc.test.autoconfigure`). Trust the compiler over memory.
- Docker Desktop must be running for backend tests and end-to-end tests.

## Changes agreed 2026-12-17

- Table service. Task 3 starts by adding an optional `tableNumber` (`V4__add_table_number.sql`, `Integer`, 1 or higher) to the order, its response and the same-order comparison. The till (Task 4) has a table number field and fits a phone screen. Kitchen cards (Task 5) show the table.
- One installation per restaurant. Staff login and menu editing follow Task 6, each with its own design.

## How each task ends

One branch and one pull request per task, branched from the latest `main`.

1. Run all tests for the task.
2. Walk the user through the key lines and where a bug would hide.
3. Ask before committing, again before pushing and opening the pull request, and again before merging.
4. No AI trailer in commit messages. CI must be green before the merge is offered.

## Review Focus

1. The server saves an order but the reply is lost, and staff change the basket before sending again: the new items must not silently vanish (Tasks 2 and 4).
2. The same order arrives twice at the same moment: one order, no error (Task 2).
3. The till page is reloaded while a send is unconfirmed: the order is still there to retry (Task 4).
4. An order arrives while the kitchen screen is still loading after a reconnect: it is shown (Task 5).
5. The kitchen screen loses its connection: it says so, so an empty screen is not read as "no orders" (Task 5).

---

### Task 1: Backend, database, menu and CI

**Files:**
- Create: `compose.yaml`, `.github/workflows/ci.yml`
- Create: `backend/` (generated), `backend/src/main/resources/db/migration/V1__menu.sql`
- Create: `backend/src/main/java/com/hardcorepos/menu/{MenuItem,MenuItemRepository,MenuController}.java`
- Modify: `backend/src/main/resources/application.properties`, `backend/src/test/java/com/hardcorepos/TestcontainersConfiguration.java`
- Test: `backend/src/test/java/com/hardcorepos/menu/MenuApiTest.java`

**Interfaces:**
- Produces: `GET /api/menu-items` returning `[{"id":1,"name":"Latte","priceMinor":350}]`, active items ordered by id.
- Produces: `MenuItem { Integer id; String name; int priceMinor; boolean active }`, `MenuItemRepository extends JpaRepository<MenuItem, Integer>`, public `TestcontainersConfiguration` using image `postgres:18`.

- [ ] **Step 1: Generate the project**

Download into the scratchpad and unzip into a new `backend/` folder:

```
https://start.spring.io/starter.zip?type=maven-project&language=java&javaVersion=21&groupId=com.hardcorepos&artifactId=backend&name=backend&packageName=com.hardcorepos&dependencies=web,data-jpa,validation,websocket,flyway,postgresql,testcontainers
```

Keep the generated `.gitignore` and `.gitattributes`. Make `TestcontainersConfiguration` public and pin its image to `postgres:18`.

- [ ] **Step 2: Add the database**

`compose.yaml`: service `database`, image `postgres:18`, ports `5433:5432`, database and user `pos`, password `${POSTGRES_PASSWORD}`, volume at `/var/lib/postgresql`, healthcheck `pg_isready -U pos -d pos`.

`application.properties`: `spring.config.import=optional:file:../.env[.properties]`, datasource `jdbc:postgresql://localhost:5433/pos`, user `pos`, password `${POSTGRES_PASSWORD:}`, `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.open-in-view=false`.

- [ ] **Step 3: Write the failing test**

`MenuApiTest` with `@SpringBootTest`, `@AutoConfigureMockMvc`, `@Import(TestcontainersConfiguration.class)`:

```java
@Test
void listsActiveMenuItems() throws Exception {
    mockMvc.perform(get("/api/menu-items"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(4))
            .andExpect(jsonPath("$[0].name").value("Latte"))
            .andExpect(jsonPath("$[0].priceMinor").value(350));
}
```

- [ ] **Step 4: Run it and see it fail**

Run in `backend/`: `.\mvnw.cmd test`. Expected: FAIL, status 404.

- [ ] **Step 5: Implement**

`V1__menu.sql`: table `menu_item (id integer primary key, name text not null, price_minor integer not null check (price_minor >= 0), active boolean not null default true)`. Rows: 1 Latte 350, 2 Cappuccino 320, 3 Tea 250, 4 Muffin 250. Then the entity, repository and controller.

- [ ] **Step 6: Run the tests**

Expected: PASS.

- [ ] **Step 7: Add CI**

`ci.yml`, triggered on `pull_request` and on `push` to `main`, `permissions: contents: read`. Job `backend`: `actions/checkout@v7`, `actions/setup-java@v6` (temurin, 21, maven cache), then `./mvnw -B verify` in `backend/`.

- [ ] **Step 8: Finish the task**

Include the spec and this plan. Before committing run `git update-index --chmod=+x backend/mvnw` after staging, or CI on Linux cannot run it. Commit message: `Add backend, database, menu endpoint and CI`.

---

### Task 2: Create an order

**Files:**
- Create: `backend/src/main/resources/db/migration/V3__orders.sql`
- Create in `backend/src/main/java/com/hardcorepos/order/`: `CustomerOrder`, `OrderLine`, `OrderStatus`, `OrderRepository`, `NewOrderRequest`, `NewOrderLine`, `OrderResponse`, `OrderService`, `OrderController`, `UnknownMenuItemException`, `OrderConflictException`
- Test: `backend/src/test/java/com/hardcorepos/order/CreateOrderTest.java`

**Interfaces:**
- Consumes: `MenuItemRepository`, `TestcontainersConfiguration`.
- Produces:
  - `record NewOrderRequest(UUID id, String ticketLabel, List<NewOrderLine> lines)`, `record NewOrderLine(int menuItemId, int quantity)`
  - `record OrderResponse(UUID id, String ticketLabel, OrderStatus status, Instant createdAt, int totalMinor, List<Line> lines)`, `Line(int menuItemId, String itemName, int unitPriceMinor, int quantity)`
  - `enum OrderStatus { NEW, READY }`
  - `OrderService.create(NewOrderRequest request)` returning `record CreateResult(OrderResponse order, boolean created)`
  - `POST /api/orders`: 201 created, 200 same order already saved, 409 same id with a different label or lines, 400 invalid.

- [ ] **Step 1: Write the failing tests**

Same annotations as `MenuApiTest`; `@BeforeEach` calls `orderRepository.deleteAll()`. Helper `orderJson(UUID id, String label, String lines)`; `TWO_LATTES_ONE_MUFFIN = [{"menuItemId":1,"quantity":2},{"menuItemId":4,"quantity":1}]`.

| Test | Sends | Asserts |
|---|---|---|
| `savesOrderWithMenuPrices` | the three items, label `A-57`, plus an extra `"unitPriceMinor":1` on a line | 201, `totalMinor` 1010, `status` NEW, first line `unitPriceMinor` 380 |
| `sendingAgainReturnsTheSavedOrder` | same body twice | 201 then 200, repository count 1 |
| `refusesSameIdWithDifferentLines` | same id, second body has one Tea | 409, saved total still 1010 |
| `simultaneousSendsSaveOneOrder` | two threads call `orderService.create` together through a `CountDownLatch`, repeated 20 times with new ids | neither throws, exactly one result has `created` true, count matches |
| `rejectsInvalidOrders` (parameterized) | no lines; quantity 0; quantity 100; label `57`; missing id | 400, count 0 |
| `rejectsUnknownAndInactiveItems` | item 999; item 3 after `update menu_item set active = false where id = 3` (restore afterwards) | 400, count 0 |

- [ ] **Step 2: Run them and see them fail**

`.\mvnw.cmd test`. Expected: compilation failure or 404.

- [ ] **Step 3: Implement**

`V3__orders.sql`: `customer_order (id uuid primary key, ticket_label text not null, status text not null, created_at timestamptz not null)`; `order_line (id bigint generated always as identity primary key, order_id uuid not null references customer_order(id) on delete cascade, menu_item_id integer not null references menu_item(id), item_name text not null, unit_price_minor integer not null, quantity integer not null check (quantity >= 1))`.

Validation: id required, label matches `^[A-Z]-\d{1,6}$`, 1 to 50 lines, quantity at least 1 and at most `orders.max-quantity-per-line` (default 99, checked in `OrderService`).

Two traps to design around:
- The id is assigned by the till, so a plain `save` would update an existing row. `CustomerOrder` implements `Persistable<UUID>` so a new object is always inserted.
- `create` inserts inside a `TransactionTemplate` and catches `DataIntegrityViolationException` outside it, then reads the saved order and compares. Do not rely on `@Transactional` on a method called from the same class.

- [ ] **Step 4: Run the tests**

Expected: PASS.

- [ ] **Step 5: Finish the task.** Commit message: `Add order creation with server pricing`.

---

### Task 3: Open orders, ready, and live announcements

**Files:**
- Create: `order/{OrderChanged,OrderAnnouncer,OrderNotFoundException}.java`, `config/WebSocketConfig.java`
- Modify: `order/OrderService.java`, `order/OrderController.java`, `order/OrderRepository.java`
- Test: `backend/src/test/java/com/hardcorepos/order/OrderFlowTest.java`

**Interfaces:**
- Consumes: `OrderService.create`, `OrderResponse`, `OrderStatus`.
- Produces:
  - `GET /api/orders?status=NEW` returning orders oldest first
  - `POST /api/orders/{id}/ready` returning the order; 404 if unknown; repeating it is a no-op
  - STOMP endpoint `/ws`, topic `/topic/orders`, message body = `OrderResponse` JSON

- [ ] **Step 1: Write the failing tests**

`@MockitoBean SimpMessagingTemplate messagingTemplate`.

| Test | Asserts |
|---|---|
| `listsOpenOrdersOldestFirst` | two orders come back in creation order with their lines |
| `markingReadyRemovesOrderFromOpenList` | ready returns `status` READY; open list is empty |
| `markingReadyTwiceAnnouncesOnce` | both calls 200; one READY announcement |
| `markingUnknownOrderReturns404` | 404 |
| `announcesOnlyNewlySavedOrders` | create, then resend and one rejected order: `convertAndSend("/topic/orders", order)` called exactly once |
| `doesNotAnnounceWhenTheTransactionRollsBack` | publish `OrderChanged` inside a `TransactionTemplate` marked rollback-only: never called |

- [ ] **Step 2: Run them and see them fail.**

- [ ] **Step 3: Implement**

`record OrderChanged(OrderResponse order)` published inside the transaction; `OrderAnnouncer` handles it with `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`. `findByStatusOrderByCreatedAtAsc` uses `@EntityGraph(attributePaths = "lines")`. `WebSocketConfig`: endpoint `/ws`, simple broker on `/topic` with 10 s heartbeats and a task scheduler, `setPreservePublishOrder(true)`.

- [ ] **Step 4: Run the tests.** Expected: PASS.

- [ ] **Step 5: Finish the task.** Commit message: `Add open orders, ready action and live announcements`.

---

### Task 4: Frontend and till page

**Files:**
- Create: `frontend/` (generated), `jest.config.cjs`, `jest.setup.ts`, `.oxlintrc.json`
- Create in `frontend/src/`: `api/types.ts`, `api/client.ts`, `money.ts`, `till/ticketLabel.ts`, `till/pendingOrder.ts`, `till/TillPage.tsx`, `App.tsx`
- Modify: `vite.config.ts`, `tsconfig.app.json`, `.github/workflows/ci.yml`
- Test: `src/api/client.test.ts`, `src/till/ticketLabel.test.ts`, `src/till/TillPage.test.tsx`

**Interfaces:**
- Consumes: `GET /api/menu-items`, `POST /api/orders`.
- Produces:
  - Types `MenuItem`, `NewOrder`, `Order` matching the server JSON
  - `fetchMenuItems(): Promise<MenuItem[]>`, `sendOrder(order: NewOrder): Promise<Order>`, `fetchOpenOrders(): Promise<Order[]>`, `markOrderReady(orderId: string): Promise<Order>`
  - `class OrderRejectedError extends Error` for 400 and 409; every other failure is a plain `Error`. Requests time out after 10 s.
  - `formatMoney(minor: number): string` (`950` gives `"9.50"`)
  - `nextTicketLabel(): string`, using `localStorage` keys `till.code` (default `A`) and `till.nextTicketNumber`

- [ ] **Step 1: Set up**

`npm create vite@latest frontend -- --template react-ts --no-interactive`, then delete the demo content. Dev dependencies: `jest jest-environment-jsdom @swc/core @swc/jest @types/jest @testing-library/react @testing-library/dom @testing-library/jest-dom @testing-library/user-event oxlint`; dependency `@stomp/stompjs`.

`jest.config.cjs`: jsdom, roots `src`, `@swc/jest` with the automatic React runtime. `jest.setup.ts`: load jest-dom and give `crypto.randomUUID` from `node:crypto`. Lint rule `typescript/no-explicit-any: error`. Scripts `test`, `lint`, `build` (`tsc -b && vite build`, which type-checks the tests).

Vite proxy, object form with `changeOrigin: false` (the string form rewrites the host and the WebSocket origin check then fails):

```ts
proxy: {
  '/api': { target: 'http://localhost:8080', changeOrigin: false },
  '/ws': { target: 'ws://localhost:8080', ws: true, changeOrigin: false },
}
```

`App` shows the kitchen page when the path is `/kitchen`, otherwise the till. No router.

- [ ] **Step 2: Write the failing tests**

`client.test.ts` (`@jest-environment node`, `fetch` mocked): 400 and 409 reject with `OrderRejectedError`; 500 and a network error reject with a non-`OrderRejectedError`; 200 and 201 resolve with the order.

`ticketLabel.test.ts`: from empty storage returns `A-1` then `A-2`; with `till.code` = `B` returns `B-3` next.

`TillPage.test.tsx`, mocking `fetchMenuItems` and `sendOrder` but keeping the real `OrderRejectedError`; menu is Latte 350 and Muffin 250:

| Test | Asserts |
|---|---|
| `shows lines and total` | Latte twice, Muffin once: `2 x Latte`, `Total 9.50` |
| `cannot send an empty basket` | `Send order` disabled |
| `stops at the restaurant's limit` | with a limit of 3, four clicks show `3 x Latte`; the till reads the limit from `GET /api/settings` (`{"maxQuantityPerLine":99}`), added in this task |
| `shows the server total after sending` | status reads `A-1 sent. Total 7.00`; basket empty |
| `retries with the same id and label` | first send rejects with `Error`: alert says not sent; `Retry` calls `sendOrder` with an argument equal to the first |
| `locks the basket while a send is unconfirmed` | menu buttons disabled after that failure |
| `keeps an unconfirmed order across a reload` | unmount, render again: `Retry` and the lines are there |
| `unlocks the basket when the server rejects` | `OrderRejectedError`: message shown, menu buttons enabled, no `Retry` |

- [ ] **Step 3: Run them and see them fail.** `npm test` in `frontend/`.

- [ ] **Step 4: Implement**

The id (`crypto.randomUUID()`) and label are assigned once, when `Send order` is first pressed, and stored with the lines under `till.pendingOrder` until the server confirms or rejects. The send button is disabled while a request is in flight.

- [ ] **Step 5: Run `npm test`, `npm run lint`, `npm run build`.** Expected: all pass.

- [ ] **Step 6: Add the CI job `frontend`:** `actions/setup-node@v7` with Node 22, then `npm ci`, `npm run lint`, `npm test`, `npm run build`.

- [ ] **Step 7: Finish the task.** Commit message: `Add till page`.

---

### Task 5: Kitchen screen

**Files:**
- Create in `frontend/src/kitchen/`: `orderFeed.ts`, `useKitchenOrders.ts`, `KitchenPage.tsx`
- Modify: `frontend/src/App.tsx`
- Test: `frontend/src/kitchen/KitchenPage.test.tsx`

**Interfaces:**
- Consumes: `Order`, `fetchOpenOrders`, `markOrderReady`, STOMP `/ws` and `/topic/orders`.
- Produces: `connectOrderFeed(handlers: OrderFeedHandlers): () => void`, where `OrderFeedHandlers = { onConnect(): void; onDisconnect(): void; onOrder(order: Order): void }` and the return value closes the connection.

- [ ] **Step 1: Write the failing tests**

Mock `connectOrderFeed` to capture the handlers; mock `fetchOpenOrders` and `markOrderReady`.

| Test | Asserts |
|---|---|
| `shows open orders after connecting` | ticket and `2 x Latte` shown |
| `adds new orders and removes ready ones` | feed NEW adds a card, feed READY removes it |
| `keeps an order that arrives while loading` | `onOrder` before `fetchOpenOrders` resolves: both cards shown |
| `drops orders marked ready while disconnected` | reconnect returns an empty list: card gone |
| `warns while disconnected` | alert after `onDisconnect`, and before the first connect |
| `Ready marks the order` | calls `markOrderReady(id)`, card removed |
| `keeps the card when Ready fails` | card stays, alert shown |

- [ ] **Step 2: Run them and see them fail.**

- [ ] **Step 3: Implement**

`orderFeed.ts` wraps the STOMP client with `reconnectDelay` 2000 and 10 s heartbeats. In `useKitchenOrders`, on each connect: hold incoming messages while `fetchOpenOrders` runs, replace the list with the result, then apply the held messages in order. If the fetch fails, show the warning and retry.

- [ ] **Step 4: Run `npm test`, `npm run lint`, `npm run build`.** Expected: all pass.

- [ ] **Step 5: Finish the task.** Commit message: `Add kitchen screen`.

---

### Task 6: End-to-end test and how to run it

**Files:**
- Create: `frontend/e2e/order-to-kitchen.spec.ts`, `frontend/playwright.config.ts`
- Modify: `.github/workflows/ci.yml`, `README.md`

**Interfaces:**
- Consumes: both pages and the running server.

- [ ] **Step 1: Configure Playwright**

Install `@playwright/test` and Chromium. `testDir: 'e2e'`, `baseURL` `http://localhost:5173`, two `webServer` entries: the backend (`mvnw.cmd spring-boot:run` on Windows, `./mvnw spring-boot:run` elsewhere, waiting for `http://localhost:8080/api/menu-items`, 180 s) and `npm run dev`. `reuseExistingServer` unless in CI.

- [ ] **Step 2: Write the test**

Open `/kitchen` in one page. In a second, set `till.nextTicketNumber` to `Date.now() % 1000000` so the label is unique, open `/till`, click Latte, send.

```ts
const card = kitchen.getByRole('article').filter({ hasText: ticketLabel });
await expect(card).toContainText('1 x Latte');
await card.getByRole('button', { name: 'Ready' }).click();
await expect(card).toHaveCount(0);
```

The kitchen page is never reloaded.

- [ ] **Step 3: Run it**

`docker compose up -d --wait`, then `npx playwright test`. Expected: 1 passed. Then stop the announcement in `OrderAnnouncer` temporarily and confirm the test fails, so it is known to test the live update.

- [ ] **Step 4: Add the CI job `end-to-end`**

Java and Node set up as above; write `.env` with `POSTGRES_PASSWORD=ci-${{ github.run_id }}`; `docker compose up -d --wait`; `npm ci`; `npx playwright install --with-deps chromium`; `npx playwright test`.

- [ ] **Step 5: Update the README**

Create `.env` in the project root containing `POSTGRES_PASSWORD=` followed by a password you choose, then three commands: `docker compose up -d --wait`, `.\mvnw.cmd spring-boot:run` in `backend/`, `npm run dev` in `frontend/`. Say that stage 1 has no login and must not be put online.

- [ ] **Step 6: Finish the task.** Commit message: `Add end-to-end test and run instructions`.
