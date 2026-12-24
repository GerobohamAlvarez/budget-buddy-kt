# Budget Buddy

A personal finance app that runs on your own computer: accounts, categories, income, expenses and transfers,
recurring bills, monthly budgets, savings goals, investment funds, bank statement import and a forecast for the end of the
year. In Spanish and English, light and dark, on a computer or in a window the size of a phone. An assistant such as Claude or Codex can use it through MCP.

![Dashboard](docs/img/09-dashboard.png)

<img src="docs/img/16-movil-dashboard.png" width="240" alt="Dashboard on a phone"> <img src="docs/img/18-movil-transacciones.png" width="240" alt="Transactions on a phone"> <img src="docs/img/17-movil-nueva.png" width="240" alt="New transaction on a phone">

## Investment funds

Record the orders your broker has already settled and load the price of each fund from a CSV, or write it by hand. The app
works out what each purchase has left (the oldest units are sold first), what the funds are worth, the money that is still
waiting in the investment account, and what the sales of each year gained. Buying a fund is not an expense: it stays in your net worth. Nothing connects to
a broker or places orders, and for now every fund is in euros.

![Investments](docs/img/20-inversiones.png)

## Install it on Windows

`./gradlew :desktop:packageMsi` leaves an installer in `desktop/build/compose/binaries/main/msi`. It has everything inside
(Java and Postgres too), needs no administrator, and runs the whole app in the computer, without a server.

- **Your data** are in `%LOCALAPPDATA%\BudgetBuddyData`, apart from the program: updating or uninstalling keeps them.
- **Backups**: one each day and another before each update. See them, choose their folder or restore one in *Perfil → Copias
  de seguridad*. They are not encrypted. Keep them in another disk if you want them to survive this one.
- **Update**: raise `desktopVersion` in `gradle.properties`, build the installer and run it. If the app is open it closes
  by itself; open it again when the installer ends.
- **Closing the window** leaves the app next to the clock, for the assistants and the backups.

To bring the data of the Docker version, make a backup of it and choose the file in *Restaurar desde un archivo*:

```bash
docker compose exec backend /app/bin/app backup /tmp/backup.zip
docker compose cp backend:/tmp/backup.zip backup.zip
```

## Run it with Docker

You need Docker. Copy `.env.example` to `.env`, change both values and start it:

```bash
docker compose up --build -d
```

Open <http://localhost:8081>. The API is in <http://localhost:8080/api>, described in
<http://localhost:8080/api/openapi.json>. The data stays in the `db-data` volume; every port is only open to this
computer.

## Connect an assistant (MCP)

Create a token in *Perfil → Asistentes (MCP)*. It is shown only once, and can be revoked there. With a read-only token
the assistant only sees the tools that read; no tool deletes. The same page lists what assistants have called.

The page gives the text to copy for each assistant, with its token. In the app for Windows the address is
`http://127.0.0.1:47600/mcp`, and the app has to be open.

Claude Code:

```bash
claude mcp add --transport http budget-buddy http://localhost:8080/mcp --header "Authorization: Bearer <token>"
```

Claude Desktop starts local programs instead of calling an address, so it needs a bridge (and Node.js). In its
`claude_desktop_config.json`:

```json
{
  "mcpServers": {
    "budget-buddy": {
      "command": "npx",
      "args": ["-y", "mcp-remote", "http://localhost:8080/mcp", "--header", "Authorization:${AUTH}"],
      "env": { "AUTH": "Bearer <token>" }
    }
  }
}
```

Codex, in the terminal, the editor or its app: at the end of `.codex/config.toml`, in your user folder:

```toml
[mcp_servers.budget-buddy]
url = "http://localhost:8080/mcp"
http_headers = { "Authorization" = "Bearer <token>" }
```

## Develop

JDK 21. Docker must be running: the API tests use a real Postgres.

```bash
./gradlew spotlessApply
./gradlew build
```

To try a change without building the images from scratch:

```bash
./gradlew :frontend:wasmJsBrowserDevelopmentExecutableDistribution :app:installDist
docker compose -f docker-compose.yml -f docker-compose.dev.yml up --build -d
```

| Context | What it does |
| --- | --- |
| `identity` | Users, sessions, preferences and personal tokens |
| `ledger` | Accounts, categories, transactions, transfers, recurring ones, rules and import |
| `budgeting` | Monthly budgets, savings goals and their progress |
| `investments` | Funds, their orders and prices, and what each purchase has left |
| `reporting` | Read only: summary, evolution, comparison with the average and forecast |

`frontend` is Compose Multiplatform for the browser, and `api` has the types and the client it shares with the server.
Decisions are in [docs/DECISIONS.md](docs/DECISIONS.md) and the plan in [docs/PLAN.md](docs/PLAN.md).

# How the code is organized

## Overview

A Domain-Driven Design + CQRS + Event Sourcing project in pure Kotlin, scaffolded with
[Kordon](#working-with-kordon). Production code depends only on the Kotlin stdlib and kotlinx-coroutines:
no frameworks, no annotations, no reflection. Kordon generates the structure and the repetitive code;
you write the business rules. Kordon is not a dependency of this project: everything it generated is
yours to read and change.

## Structure

```text
budget-buddy-kt/
├── app/              # HTTP API, MCP server and read models; builds the context modules; no domain
├── api/              # types and client of the API, shared by server and frontend
├── frontend/         # web app, Compose Multiplatform
├── desktop/          # app for Windows: window, backend and Postgres in one installer
├── shared-kernel/    # DDD, CQRS and event abstractions, and the business model shared by contexts
│   └── src/testFixtures/   # test kit: in-memory infrastructure and base test classes
├── platform/         # buses, Postgres event store, projections, sessions, daily job; no domain
├── contexts/         # one Gradle module per bounded context
├── gradle/libs.versions.toml
└── kordon.yaml       # project settings read by Kordon
```

| Module | Contains | Depends on |
| --- | --- | --- |
| `app` | `Application.kt`: the bootstrap | `shared-kernel`, `platform`, every context |
| `shared-kernel` | Abstractions of DDD, CQRS and events, and the shared business model | stdlib, kotlinx-coroutines |
| `platform` | Cross-cutting infrastructure | `shared-kernel` |
| `contexts/<name>` | A bounded context | `shared-kernel`, its own `events` module, other contexts' `events` modules |
| `contexts/<name>/events` | The events the context publishes | `shared-kernel` |

A bounded context in `contexts/<name>/` has two Gradle modules:

```text
contexts/<name>/
├── events/        # module :contexts:<name>:events
│                  #   ids of aggregates and entities, sealed event interfaces, events,
│                  #   and the value objects those events carry
└── src/main/kotlin/com/budgetbuddy/<name>/
    ├── domain/          # aggregate, entity, valueobject, repository, error
    ├── application/     # command, query, handler
    ├── infrastructure/  # persistence
    └── module/          # <Name>Module.kt: how its repositories and handlers are wired
```

| Layer | Contains |
| --- | --- |
| `events` | Ids, events and the value objects they use; no logic. Other contexts may depend on it |
| `domain` | Aggregates, entities, value objects, repository interfaces and business errors |
| `application` | Commands, queries and their handlers, and event handlers |
| `infrastructure` | Repository implementations on the event store |
| `module` | The context module: the only place where its handlers are registered |

Packages start at `com.budgetbuddy`.

## How a command flows

1. The caller creates the command, generating any new id itself (`OrderId()`), and sends it to the `CommandBus`.
2. The bus finds the `CommandHandler` registered for that command type in a context module.
3. The handler loads the aggregate from its repository, or creates a new one.
4. The aggregate checks its business rules. If one fails, it returns `Outcome.Failure` with a business error
   and nothing is stored. Otherwise it records a domain event, and `apply` changes its state.
5. The handler saves the aggregate: the repository appends the new events to the aggregate's stream in the
   `EventStore`, which fails with `ConcurrencyConflict` if someone else changed it first.
6. The event store delivers the stored events to the `EventBus`, which calls every `EventHandler`
   subscribed to them, in this context or in another one: read models, emails, other contexts.

Queries go the same way through the `QueryBus` to a `QueryHandler`, which reads and never changes anything.

## Rules, with examples

**The domain depends on nothing external.**

```kotlin
// ✅ domain only uses the shared kernel and its own types
import com.example.myapp.sharedkernel.domain.AggregateRoot

// ❌ domain importing infrastructure or a framework
import com.example.myapp.example.infrastructure.persistence.EventSourcedOrderRepository
import jakarta.persistence.Entity
```

**The state of an aggregate changes only by applying events.**

```kotlin
// ✅ the business method checks the rules and records an event; apply changes the state
fun place(items: List<Item>): Outcome<OrderError, Unit> {
    if (items.isEmpty()) return Outcome.Failure(OrderError.EmptyOrder)
    record(OrderPlaced(id, items))
    return Outcome.Success(Unit)
}

// ❌ changing the state directly: the change is never stored and is lost on reload
fun place(items: List<Item>) {
    status = OrderStatus.PLACED
}
```

**Business errors with `Outcome`; technical failures with exceptions.**

```kotlin
// ✅ an expected business rule
return Outcome.Failure(OrderError.AlreadyPlaced)

// ❌ a business rule as an exception: callers are not forced to handle it
throw IllegalStateException("Order already placed")

// ❌ a technical failure wrapped in Outcome, or runCatching (it swallows cancellation)
runCatching { eventStore.append(streamId, version, events) }
```

**Command handlers never call external systems.**

```kotlin
// ✅ react to the stored event in an event handler
class SendConfirmationEmailHandler(private val mailer: Mailer) : EventHandler<OrderPlaced> { … }

// ❌ side effects inside a command handler: a retried command would send it twice
mailer.send(confirmation)
orderRepository.save(order)
```

**Contexts do not know each other.**

```kotlin
// ✅ billing reacts to an event from orders' events module
import com.example.myapp.orders.events.OrderPlaced
class IssueInvoiceOnOrderPlacedHandler : EventHandler<OrderPlaced> { … }

// ❌ billing importing anything else from orders
import com.example.myapp.orders.domain.aggregate.Order
```

**Ids are generated by whoever sends the command.**

```kotlin
// ✅
val orderId = OrderId()
commandBus.dispatch(CreateOrderCommand(orderId))

// ❌ expecting the command to return the new id: commands return no data
val orderId = commandBus.dispatch(CreateOrderCommand())
```

**Handlers are registered in the module of their context.**

```kotlin
// ✅ in ExampleModule, above its marker
CreateOrderHandler(orderRepository),
// kordon:command-handlers

// ❌ registering handlers directly in Application.kt
commandBus.register(CreateOrderHandler(repository))
```

## Working with Kordon

| Command | Alias | What it does |
| --- | --- | --- |
| `kordon add context <name>` | `kordon a ctx` | Adds a bounded context with its events module |
| `kordon add aggregate <Name>` | `kordon a agg` | Adds an aggregate with its id, events, repository, creation command and tests |
| `kordon add entity <Name>` | `kordon a ent` | Adds an entity inside an aggregate; its id goes to the events module |
| `kordon add value-object <Name>` | `kordon a vo` | Adds a value object; with `--in-events`, in the events module |
| `kordon add command <Name>` | `kordon a cmd` | Adds a command, its handler and its test |
| `kordon add query <Name>` | `kordon a qry` | Adds a query, its handler and its test |
| `kordon add event <Name>` | `kordon a evt` | Adds a domain event to an aggregate |
| `kordon add event-handler <Name>` | `kordon a evh` | Adds an event handler for an event of its own context or of another one |
| `kordon list` | — | Lists the bounded contexts and their aggregates |
| `kordon --version` | — | Shows the version of Kordon |

| Flag | Short | Use |
| --- | --- | --- |
| `--context` | `-c` | Target context; inferred inside `contexts/<name>/` |
| `--aggregate` | `-a` | Aggregate the element belongs to |
| `--no-aggregate` | — | `add command` only: the command belongs to no aggregate and gets its own error type |
| `--event` | — | `add event-handler` only: the event it reacts to |
| `--event-context` | — | `add event-handler` only: the context of the event (default: its own context) |
| `--in-events` / `--no-in-events` | — | `add value-object` only: whether an event uses it, so it goes to the events module |
| `--dry-run` | `-d` | Shows the files it would create and the lines it would insert, without writing |
| `--yes` | `-y` | Skips the final confirmation |
| `--no-input` | — | Never asks questions: a missing value is an error that says how to give it |

In a terminal, Kordon asks for whatever is missing and, at the end, prints the equivalent command with
every flag. Run a command with `--dry-run` first if you are unsure what it will create. Kordon never
overwrites a file: if any file it would create exists, it writes nothing.

If an event needs a value object created without `--in-events`, move it to the events module.

Events in the events module are a contract with other contexts and with the stored history: add fields
only with a default value; never rename or remove a field or an event.

Kordon only edits its own files, by inserting lines above `// kordon:<name>` markers: `kordon:imports`,
`kordon:modules`, `kordon:repositories`, `kordon:command-handlers`, `kordon:query-handlers`,
`kordon:event-handlers`, `kordon:apply` and `kordon:dependencies`. Keep the markers where they are: without
them, Kordon prints the line as a manual step instead of inserting it.

Every point left for you to complete is marked `TODO(kordon)`: search for it to list what is pending.

## Testing

The test kit lives in the test fixtures of `shared-kernel`: an in-memory event store and buses, a fixed
clock, and one base class per level:

| Base class | Tests |
| --- | --- |
| `AggregateTest` | An aggregate: given events, when an action, then events or a `Failure` |
| `CommandHandlerTest`, `QueryHandlerTest`, `EventHandlerTest` | One handler with in-memory infrastructure |
| `ContextTest` | The whole context module, with its handlers registered on in-memory buses |
| `ArchitectureTest` | The rules of layers and dependencies, with Konsist |

Every module has an architecture test, and every context a test that fails when a command or a query has
no handler registered in its module. When one of them fails, fix the code, never the test.

## Formatting

```bash
./gradlew spotlessApply
./gradlew build
```

`spotlessApply` formats the code with ktlint (rules in `.editorconfig`). Run it before building: the build
fails on unformatted code.

## kordon.yaml

`kordon.yaml` holds the project settings and its bounded contexts, and Kordon reads it to find the project.
Kordon manages it and rewrites it whole: comments added by hand are lost.
