# AGENTS.md

DDD + CQRS + Event Sourcing project in pure Kotlin. Scaffolded with Kordon.

## Scaffolding
- Use `kordon add <element>` to create contexts, aggregates, entities, value objects,
  commands, queries, events and event handlers. Do not hand-write their skeletons.
- Run `kordon add ... --dry-run` first if unsure what will be created.
- Handlers are registered in the context module (`contexts/<name>/.../module/`),
  never in `app`. Keep the `// kordon:` markers.

## Using Kordon as an agent
- Always pass `--no-input`: Kordon then never asks; a missing or invalid value is an error on
  stderr that says how to give it. Fix the command and run it again.
- Run `kordon list` first to see the bounded contexts and their aggregates; use those names.
- Run with `--dry-run` to see the files it would create and the lines it would insert, then run
  it again without `--dry-run`. Kordon never overwrites a file: if one exists, it writes nothing.
- Give every value as a flag: `--context`, `--aggregate` (or `--no-aggregate` for a command of no
  aggregate), `--event` and `--event-context`, `--in-events` or `--no-in-events`.
- Then complete every `TODO(kordon)` it left, run `./gradlew spotlessApply` and `./gradlew build`.

## Where each file goes
`contexts/<name>/events/` (module `:contexts:<name>:events`, package `<base>.<name>.events`):
- Ids of aggregates and entities (`OrderId`), the sealed event interface of each aggregate
  (`OrderEvent`), its events (`OrderCreated`) and the value objects those events carry.
- Nothing else: no logic, and no import from the rest of its context.

`contexts/<name>/src/main/kotlin/<base>/<name>/`:
- `domain/aggregate/`: the aggregate (`Order`) and its business errors (`OrderError`).
- `domain/entity/`: entities inside an aggregate.
- `domain/valueobject/`: value objects that no event uses.
- `domain/repository/`: repository interfaces (`OrderRepository`).
- `domain/error/`: the error type of a command that belongs to no aggregate.
- `application/command/`, `application/query/`: commands, queries and query results.
- `application/handler/`: command, query and event handlers, always named `<Name>Handler`.
- `infrastructure/persistence/`: repositories on the event store (`EventSourcedOrderRepository`).
- `module/`: the context module, the only place where handlers are registered.

Tests mirror the same packages under `src/test/kotlin/`.

## Errors
- Business errors are a sealed interface in `domain`: `domain/aggregate/<Aggregate>Error.kt`, or
  `domain/error/<Command>Error.kt` for a command without an aggregate. Add a case for each rule.
- Business methods of an aggregate and command handlers return `Outcome<E, Unit>` with that type.
- Never throw for a business error, and never put a technical failure in the error type.

## Hard rules
- `domain` imports nothing from `application`, `infrastructure` or any framework.
- No framework annotations or dependencies (Spring, Ktor, JPA…) anywhere.
- Production code depends only on the Kotlin stdlib and kotlinx-coroutines.
- Business errors: return `Outcome<E, T>` with a sealed error type.
- Technical failures: throw; never wrap them in `Outcome`.
- Never use `runCatching` (it swallows `CancellationException`).
- Aggregates change state only by recording domain events.
- Query results and ports (`application/query`, `application/port`) carry nothing from `domain`; `app` only translates
  them, and takes from a domain only its errors.
- Command handlers never call external systems (email, payments, APIs);
  do it in an event handler that reacts to the stored event.
- Contexts never import each other. A context may depend only on another context's events
  module to react to its events. Value objects used inside events live in the events module.
- If an event needs a value object created without `--in-events`, move it to the events module.
- Events in the events module are a contract with other contexts and with the stored history:
  add fields only with a default value; never rename or remove a field or an event.

## Commands
- Format: `./gradlew spotlessApply` (run it before building)
- Build and test: `./gradlew build`
- Architecture and handler-completeness tests must pass — fix the code, not the test.
