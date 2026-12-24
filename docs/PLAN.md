# Budget Buddy (Kotlin) — funcionalidades y plan de tareas

Documento de traspaso: está pensado para que otra sesión implemente el proyecto tarea a tarea sin
necesitar la conversación en la que se diseñó. Léelo entero antes de empezar.

## 1. Qué es

Aplicación personal de finanzas: gastos, ingresos y presupuestos, con usuarios y
autenticación. Rehace en Kotlin el Budget Buddy de Java (repositorio `budget-buddy`,
solo como referencia funcional: su `REQUISITOS.md`, `docs/MVP-Checklist.md` y el front de
`sp-budget-buddy/frontend`). No se copia código de allí.

Se levanta entero con:

```powershell
docker compose up --build
```

Sin instalador por ahora.

## Decisiones cerradas para el trabajo autónomo

Tomadas con el usuario el 2026-12-23. Prevalecen sobre cualquier otra parte de este documento.

| Tema | Decisión |
| --- | --- |
| Alcance | **El MVP** de la sección "Alcance del MVP", etapa a etapa en el orden de la sección 5. El resto de la etapa 10 queda para después del MVP. **Las inversiones** no son del MVP: pasaron al plan el 2026-12-24 y son la etapa 11. La antigua etapa 9c (OAuth y Keycloak) queda **fuera**: todo funciona en local |
| Front | Spike T0.1 primero. Si Compose `wasmJs` no se puede probar de forma fiable en el navegador, se cambia **sin preguntar** a Compose HTML (Kotlin/JS, con DOM), que sigue usando el módulo `api` |
| Serialización de eventos | kotlinx-serialization: plugin y `@Serializable` permitidos **solo en los módulos `events`** de este proyecto (no en `domain` ni `application`). Cada evento con `@SerialName("<contexto>.<Evento>.v1")` estable |
| Librerías | Sin preguntar, en su última versión estable y en el catálogo de versiones: Ktor (servidor y cliente), kotlinx-serialization, una librería de JWT, una de bcrypt, el driver de Postgres, Flyway, Testcontainers, una de CSV y el SDK oficial de Kotlin para MCP. Ninguna otra salvo que no haya alternativa razonable, y entonces se anota en `docs/DECISIONS.md` |
| Idiomas | Interfaz en español (por defecto) e inglés, con todos los textos traducidos desde la primera pantalla. Código, API, logs y `code` de error en inglés |
| Perfil | Nombre, idioma, moneda base (EUR por defecto), formato de fecha (`dd/MM/yyyy` por defecto), primer día de la semana (lunes) y tema claro u oscuro. La moneda base solo se puede cambiar mientras el usuario no tenga transacciones |
| Monedas | Cuentas y transacciones siempre en la moneda base del usuario |
| Recurrentes | Mensual (día del mes; si el mes no lo tiene, el último día), semanal (día de la semana) y anual. Una ocurrencia pendiente **no** cuenta en saldos, presupuestos ni dashboard hasta marcarla pagada; el dashboard muestra aparte lo pendiente del mes |
| Usuarios | Registro abierto y varios usuarios; cada uno ve solo sus datos. Hay tests de aislamiento en cada endpoint |
| Presupuestos | Límite mensual por categoría de gasto, vigente desde el mes en que se fija hasta que se cambia o se quita, sin arrastre. Si se borra la categoría, su presupuesto se elimina (`budgeting` reacciona a `CategoryDeleted`) |
| Login | Propio (etapa 1): contraseña con bcrypt y JWT. Sin Keycloak |
| MCP | Solo local: Claude Code por HTTP con token personal; Claude Desktop con un puente stdio a `localhost` documentado en el README |
| Kordon | No se modifica. Lo que falte se escribe a mano y se anota en `docs/kordon-feedback.md` |
| Git | `git init` en `budget-buddy-kt`, rama `main`, commits pequeños por tarea **sin línea `Co-Authored-By`**, sin remoto y sin push |
| Puertos | Front `8081`, backend `8080`, Postgres publicado en el host en `5433` (dentro de compose, `5432`) |
| Bloqueos | Si una tarea no sale tras varios intentos razonables: se anota en `docs/BLOCKED.md` (qué, por qué, qué se probó), se deja y se sigue con las que no dependan de ella. Una tarea a medias nunca se da por buena |
| Previsión | Regresión lineal simple (mínimos cuadrados) sobre el saldo total de las cuentas al cierre de cada uno de los últimos 12 meses; la pendiente es el ahorro mensual. El saldo inicial de cada cuenta se suma también a los meses del historial anteriores a su apertura, para que abrir una cuenta no parezca ahorro. Previsión = saldo de hoy + pendiente × meses que faltan hasta el 31/12 del año en curso (en diciembre, del año siguiente). Sin márgenes ni escenarios. Con menos de 3 meses de historial no se muestra |
| Reglas no descritas | Se elige la opción más conservadora y fácil de cambiar, y se anota en `docs/DECISIONS.md` con el motivo. No se para a preguntar |
| Informe | Al terminar (o al quedarse sin tareas posibles), `docs/NIGHTLY-REPORT.md`: tareas hechas con su commit, tareas bloqueadas, decisiones tomadas, resultado del último `build`, de los tests y de la prueba completa en el navegador, y cómo arrancarlo |

## Alcance del MVP

Un MVP completo y pulido antes de añadir nada más. Entra:

| Grupo | Ids |
| --- | --- |
| Usuarios, perfil, idiomas y tema | U1–U5, S5 |
| Cuentas | A1–A3 |
| Categorías | C1–C4 |
| Transacciones | T1–T4 |
| Recurrentes | R1–R4 |
| Presupuestos | B1–B3 |
| Dashboard y previsión | D1–D7 |
| Importar y exportar | X1–X3 |
| Asistente por MCP | M1–M5 |
| Transversal | S1–S4 |

Etapas del MVP, en orden: 0, 1, 2, 3, 4, 5, 6, 7, 8, 9b y, de la etapa 10, solo T10.1 (D4 y D5), T10.5 (X3), T10.7
(previsión) y T10.6 (prueba completa, la última). Quedan después del MVP: T10.4 (historial de cambios, T5) y las
inversiones (etapa 11).

"Potente" significa que cada funcionalidad del MVP está terminada de verdad: validaciones y mensajes de
error claros en los dos idiomas, estados vacíos y de carga, confirmación antes de borrar, filtros que se
mantienen al navegar, formularios usables con teclado, y la prueba completa en el navegador de la
definición de terminado. Mejor menos funciones bien hechas que más a medias.

## 2. Arquitectura y stack

| Parte | Elección |
| --- | --- |
| Backend | Kotlin/JVM 21, generado y ampliado con **Kordon** (DDD + CQRS + Event Sourcing). Contextos en `contexts/`, `shared-kernel`, `platform`, `app` |
| HTTP | Ktor en `app` (servidor), kotlinx-serialization, JWT `Bearer` |
| Persistencia | Postgres: event store JDBC y read models en tablas propias; migraciones SQL |
| Contrato de API | Módulo `api` Kotlin Multiplatform (`commonMain`): DTOs, códigos de error y cliente Ktor |
| Front | `frontend/`, Compose Multiplatform con target web (`wasmJs`) y `desktop` (JVM, solo para tests de UI); usa `api` |
| Arranque | `docker-compose.yml`: `db` (Postgres), `backend` (fat jar de `app`), `frontend` (nginx sirve el wasm y hace proxy de `/api` a `backend`) |

```text
budget-buddy-kt/
├── app/            # Ktor: middleware, rutas por contexto, wiring
├── api/            # KMP: DTOs + cliente, compartido por app y frontend
├── platform/       # buses, event store JDBC, scheduler, hash de contraseñas, JWT
├── shared-kernel/  # código base de Kordon + modelo compartido (UserId, Money, Currency)
├── contexts/
│   ├── identity/   # usuarios
│   ├── ledger/     # cuentas, categorías, transacciones, recurrentes, importación
│   ├── budgeting/  # presupuestos
│   ├── investments/ # fondos, órdenes y valores liquidativos (etapa 11)
│   └── reporting/  # solo lectura: dashboard e informes
├── frontend/       # Compose Multiplatform
├── docker-compose.yml
└── docs/
```

### Reglas

- Las reglas del `AGENTS.md` que genera Kordon se cumplen siempre (capas, `Outcome`, eventos en el módulo
  `events`, contextos solo a través de eventos, nada de `runCatching`).
- `contexts/` y `shared-kernel` solo usan stdlib y coroutines, con una excepción: kotlinx-serialization en
  los módulos `events`. Ktor, JWT, bcrypt, JDBC y Flyway solo en `app` y `platform`.
- La identidad (`UserId`) sale siempre del token, nunca del cuerpo de la petición. Todo dato pertenece a
  un usuario y ninguna query devuelve datos de otro.
- Importes: `Money(amountMinor: Long, currency: Currency)` (céntimos), nunca `Double`.
- Los commands no devuelven datos; los ids los genera el cliente (`UUID`).

### Kordon y lo que aún no genera

Kordon (repositorio `kordon-cli`) está instalado como `kordon` (JBang). Úsalo
para todo lo que genera (`kordon add context|aggregate|entity|value-object|command|query|event|
event-handler`), siempre con `--no-input`, y con `--dry-run` primero si hay dudas.

Hoy no genera: implementaciones de buses y event store, puertos, modelo compartido, read models,
contextos de solo lectura, jobs, Ktor, el módulo `api` ni persistencia JDBC (ver
`kordon-cli/docs/plan-siguiente-version.md`). En este proyecto **se escriben a mano**, siguiendo el
estilo de las plantillas de Kordon, y cada vez que algo escrito a mano se repita se anota en
`docs/kordon-feedback.md` (qué se hizo, cuántas veces, qué plantilla lo evitaría). Ese archivo alimenta
las fases del plan de Kordon. No se modifica Kordon desde este proyecto.

### Maqueta de la UI

> El aspecto (colores, letra, iconos y versión móvil) cambió el 2026-12-24: manda «Diseño nuevo» de
> `docs/DECISIONS.md`. Las pantallas y los textos siguen siendo los de esta maqueta.

La maqueta del front es la referencia de diseño de todas las pantallas del MVP:
https://claude.ai/artifact/CBeuhmkCMb8JVRrVRxHhuG (léela con la herramienta `read_artifact` o
`read_file` del servidor de artifacts; sus archivos están en `project/*.dc.html`).

- Pantallas: Dashboard, Transacciones (con el diálogo de nueva transacción), Cuentas, Categorías (con el
  diálogo de borrar y mover), Recurrentes, Presupuestos, Importar CSV, Perfil (preferencias, contraseña,
  tokens MCP y exportar), Login y Registro.
- Sigue su estructura, sus textos en español, su barra lateral, su logo (cuadrado azul con tres
  barras crecientes, la última dorada, y el nombre «Budget» en blanco y «Buddy» en dorado) y su paleta:
  fondo `#F3F6F9`, azul marino `#0B1F3A` (barra lateral y texto), azul `#1F5AA6` (acento,
  botones e ingresos), dorado `#E0A030` (detalles del logo y gráficos), gastos `#B54708`; Inter y Space
  Grotesk. Los datos son de ejemplo.
- La pantalla de Inversiones de esta maqueta no vale: la referencia es la de la etapa 11.
- Donde la maqueta y la sección 4 no coincidan, manda la sección 4; anota la diferencia en
  `docs/DECISIONS.md`. Lo que la maqueta no muestre (tema oscuro, inglés, estados vacíos y de carga) se
  diseña con el mismo estilo.

## 3. Definición de terminado

Una tarea solo está terminada cuando se cumple todo esto, y se comprueba de verdad, no se supone:

1. `./gradlew build` en verde (tests de Kordon, arquitectura, Spotless) en el backend y en `frontend`.
2. Tests nuevos:
   - **Dominio**: `AggregateTest` por cada regla, con su caso que falla.
   - **Aplicación**: `CommandHandlerTest` / `QueryHandlerTest` / `EventHandlerTest`.
   - **API**: tests de Ktor (`testApplication`) contra Postgres de verdad (Testcontainers) para cada
     endpoint: caso feliz, sin token (401), datos de otro usuario (404) y cada error de negocio con su
     `code`. En la etapa 1 aún no hay persistencia: sus tests de API corren en memoria y la T2.3 los pasa a
     Postgres.
   - **UI**: tests de Compose (`runComposeUiTest`) sobre el target `desktop` de las mismas pantallas,
     buscando por texto y `testTag`.
3. **Prueba completa en el navegador**: `docker compose up --build`, abrir `http://localhost:8081` en el
   navegador integrado y recorrer el flujo de la tarea como un usuario (registro, login, crear, editar,
   borrar, comprobar el resultado en las pantallas afectadas), con capturas. Si algo no se ve o no
   funciona, la tarea no está terminada.
4. README actualizado (qué hace, cómo probarlo) y commit pequeño, sin línea `Co-Authored-By`.

Al cerrar cada tarea se informa: qué se hizo, archivos, tests añadidos, resultado del build y de la prueba
en el navegador (con capturas), y lo anotado en `kordon-feedback.md`.

## 4. Funcionalidades

Prioridad: **P1** imprescindible para usarla a diario, **P2** muy útil, **P3** después.

### Usuarios y acceso (`identity`)

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| U1 | Registro con email y contraseña (política: 10+ caracteres, no la del email); email único | P1 |
| U2 | Login que devuelve un JWT (1 h); logout en el front borra el token | P1 |
| U3 | Rutas privadas en el front; 401 lleva al login | P1 |
| U4 | Cambio de contraseña (pide la actual) | P2 |
| U5 | Perfil con preferencias: nombre, idioma (es/en), moneda base, formato de fecha, primer día de la semana, tema. El front aplica idioma, formatos y tema al instante | P1 |

### Cuentas (`ledger`)

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| A1 | Crear cuenta: nombre, tipo (banco, efectivo, tarjeta, ahorro, inversión), moneda, saldo inicial | P1 |
| A2 | Listado de cuentas con su saldo actual | P1 |
| A3 | Renombrar y archivar (no borrar si tiene movimientos) | P2 |

### Categorías (`ledger`)

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| C1 | Crear categoría de gasto o ingreso, con color; sin duplicados por usuario, nombre y tipo | P1 |
| C2 | Listado filtrable por tipo; renombrar y cambiar color | P1 |
| C3 | Borrar: bloqueado si tiene transacciones, con opción de reasignarlas a otra categoría | P2 |
| C4 | Categorías por defecto al registrarse (Comida, Transporte, Vivienda, Ocio, Salario…) | P2 |

### Transacciones (`ledger`)

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| T1 | Registrar gasto o ingreso: cuenta, categoría, importe, fecha, descripción | P1 |
| T2 | Editar y borrar (son eventos: queda historial) | P1 |
| T3 | Listado por mes, ordenado por fecha, con filtros por cuenta, categoría, tipo y texto, paginado | P1 |
| T4 | Transferencia entre cuentas propias (no cuenta como gasto ni ingreso) | P2 |
| T5 | Historial de cambios de una transacción (de los eventos) | P3 |
| T6 | Deshacer después de confirmar, saltar o borrar | P2 |
| T7 | Cambiar la categoría de varias a la vez | P2 |
| T8 | Duplicar una transacción | P3 |
| T9 | Dividir una compra entre varias categorías | P2 |
| T10 | Buscar por texto en todos los meses | P2 |

### Recurrentes (`ledger`)

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| R1 | Crear recurrente mensual, semanal o anual (desde, hasta opcional) de gasto o ingreso | P1 |
| R2 | Un job diario genera las ocurrencias vencidas como transacciones pendientes | P1 |
| R3 | Marcar una ocurrencia como pagada o saltarla; editar y detener la recurrente | P1 |
| R4 | Vista del mes: recurrentes pagadas y pendientes | P2 |

### Presupuestos (`budgeting`)

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| B1 | Límite mensual por categoría (se repite cada mes hasta cambiarlo) | P2 |
| B2 | Progreso del mes por presupuesto (gastado / límite), actualizado con los eventos de `ledger` | P2 |
| B3 | Aviso al pasar el 80 % y el 100 % (en el dashboard) | P3 |
| B4 | Objetivos de ahorro con fecha: cuánto apartar cada mes; lo ahorrado a mano o el saldo de una cuenta | P2 |


### Dashboard e informes (`reporting`)

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| D1 | Resumen del mes: ingresos, gastos, balance; selector de mes | P1 |
| D2 | Gasto por categoría del mes (gráfico de donut) | P1 |
| D3 | Últimas transacciones | P1 |
| D4 | Evolución de 12 meses (ingresos frente a gastos) | P2 |
| D5 | Ahorro acumulado y patrimonio neto (suma de los saldos de las cuentas; desde la etapa 11, más el valor de los fondos) | P2 |
| D6 | Estados vacíos claros cuando no hay datos | P1 |
| D7 | Previsión a final de año: saldo previsto de las cuentas el 31/12 con una regresión lineal, y gráfico del histórico con la proyección | P1 |
| D8 | Gasto de cada categoría frente a su media y a los meses anteriores | P2 |

### Importar y exportar (`ledger`)

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| X1 | Importar CSV del banco: asignar columnas, vista previa, detección de duplicados | P2 |
| X2 | Reglas de categorización ("contiene MERCADONA" → Comida) aplicadas al importar; una nueva puede aplicarse a lo ya guardado | P2 |
| X3 | Exportar transacciones a CSV | P3 |
| X4 | Al importar, marcar una fila como transferencia a otra cuenta propia | P1 |
| X5 | Reconocer una fila ya importada aunque el movimiento se haya editado o borrado, y avisar de un posible duplicado | P1 |

### Inversiones (`investments`)

Solo fondos en euros. La app apunta lo que el usuario ya hizo; nunca ejecuta operaciones ni consulta APIs externas.

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| I1 | Fondos: nombre, ISIN y cuenta de inversión desde la que se paga | P1 |
| I2 | Registrar, corregir y borrar órdenes de compra y venta; no se pueden vender más participaciones de las que hay | P1 |
| I3 | NAV (valor liquidativo) a mano y desde CSV | P1 |
| I4 | Posición por fondo y total: participaciones, coste de lo que se mantiene (FIFO), valor, ganancia en euros y en %, y fecha del último NAV | P1 |
| I5 | Patrimonio en el dashboard: cuentas más fondos | P1 |
| I6 | Evolución del valor y del coste | P2 |
| I7 | Ganancias realizadas por año, venta a venta con sus lotes FIFO | P2 |

### Asistente por MCP (`app`)

Un servidor MCP (Model Context Protocol) para usar Budget Buddy desde Claude: preguntar por los gastos y
registrar movimientos hablando. Es otra puerta de entrada, como la API HTTP: cada herramienta MCP traduce
a un command o una query de los buses, con el `UserId` del token. Los contextos no cambian.

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| M1 | Servidor MCP por HTTP (streamable HTTP) dentro de `app`, en `/mcp`, con el SDK oficial de Kotlin | P2 |
| M2 | Tokens personales de acceso: crearlos y revocarlos desde el perfil, con alcance `read` o `read-write`; el MCP no acepta el JWT de sesión | P2 |
| M3 | Herramientas de lectura: `get_monthly_summary`, `list_transactions` (mes, categoría, texto), `get_spending_by_category`, `get_budget_status`, `list_accounts`, `list_categories`, `get_forecast`; en la etapa 11, `get_holdings` | P2 |
| M4 | Herramientas de escritura (solo con alcance `read-write`): `record_expense`, `record_income`, `categorize_transaction`, `mark_recurring_paid`. Nunca borrar | P2 |
| M5 | Registro de cada llamada MCP (herramienta, usuario, resultado) visible en el perfil | P3 |

### Transversal

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| S1 | Errores con `code` estable y mensaje traducible en el front | P1 |
| S2 | Logs de acceso y de errores con `userId` | P1 |
| S3 | `/health` y healthchecks en compose | P1 |
| S4 | OpenAPI de la API | P2 |
| S5 | Interfaz traducida (es por defecto, en) y tema claro y oscuro, según el perfil | P1 |

## 5. Tareas

Cada tarea es una unidad de trabajo con su commit (o varios pequeños) y cumple la definición de
terminado. Orden obligatorio salvo que se indique lo contrario.

### Etapa 0 — Base que arranca

**T0.1 Spike de UI web (antes que nada).** Compose Multiplatform `wasmJs` dibuja en un `<canvas>`, así que
el navegador no expone el texto en el DOM y la prueba en el navegador depende solo de capturas. Hacer una
pantalla de prueba (login falso con un campo y un botón) en `wasmJs` y en `desktop`, y comprobar:
(a) que `runComposeUiTest` funciona en `desktop`; (b) que en el navegador se puede usar con teclado y ratón
y se ve bien en capturas; (c) si el árbol de accesibilidad de Compose web permite leer textos. Informar
del resultado en `docs/DECISIONS.md`. Si (a) o (b) fallan, cambiar a Compose HTML para Kotlin/JS (con DOM)
sin preguntar, y repetir el spike con él.

**T0.2 Proyecto con Kordon.** La carpeta ya existe (contiene `docs/`), así que se usa `init` dentro de
ella, con el paquete base explícito (si no, sería `com.budgetbuddy.budgetbuddykt`):
`kordon init --group com.budgetbuddy --package com.budgetbuddy --contexts identity,ledger,budgeting,reporting --no-input -y`.
Comprobar `./gradlew build`. Commit (incluye `docs/`).

**T0.3 Platform en memoria y arranque.** A mano en `platform`: `InProcessCommandBus`, `InProcessQueryBus`,
`InProcessEventBus`, `InMemoryEventStore` (con `Mutex`), con tests de contrato. `Application.kt`
conectado, sin `TODO()`. Pasar `commandBus` a los módulos que lo necesiten. Anotar en
`kordon-feedback.md` (es la fase 1 del plan de Kordon).

**T0.4 Modelo compartido.** En `shared-kernel/domain`: `UserId`, `Currency` y `Money` con sus reglas
(misma moneda para sumar, sin negativos donde no toque) y tests.

**T0.5 Ktor y middleware.** Ktor en `app`: serialización, manejo de errores con `code`, CORS, logs con
`userId`, `/health`. Autenticación JWT `Bearer` que expone `UserId` a las rutas; rutas públicas
explícitas.

**T0.6 Módulo `api`.** Módulo KMP con un DTO de ejemplo y el cliente Ktor; `app` lo usa.

**T0.7 Front base.** `frontend/` con Compose Multiplatform (`wasmJs` + `desktop`): navegación, layout
(barra lateral como en la maqueta: Dashboard, Transacciones, Cuentas, Categorías, Recurrentes,
Presupuestos, Importar, y Perfil abajo),
almacenamiento del token, pantalla de login vacía. Usa el cliente de `api`. Desde aquí, todos los textos
salen de recursos traducidos (es, en) y el tema claro y oscuro funciona; formatos de importe y fecha en un
único sitio, según las preferencias.

**T0.8 Docker Compose.** `Dockerfile` del backend (fat jar), del front (build wasm + nginx con proxy
`/api`), `docker-compose.yml` con `db`, `backend`, `frontend`, healthchecks y `.env.example`. Hecho cuando
`docker compose up --build` muestra la pantalla de login en `http://localhost:8081` y `/api/health`
responde.

### Etapa 1 — Usuarios (U1–U3)

**T1.1 `identity` dominio y aplicación.** Aggregate `User` (`kordon add aggregate User -c identity`),
value objects `Email` y `PasswordHash`, puerto `PasswordHasher` (a mano en `application/port`),
`RegisterUser` con sus errores (`EmailAlreadyRegistered`, `WeakPassword`), query `VerifyCredentials`
(→ `UserId?`) sobre un read model `UserCredentials` (a mano). Unicidad del email con ese read model.

**T1.2 Hash y JWT.** `BcryptPasswordHasher` y emisor de JWT en `platform`; secreto desde variable de
entorno.

**T1.3 Endpoints.** `POST /api/auth/register` (201), `POST /api/auth/login` (token), `GET /api/me`.

**T1.4 Front.** Registro y login con validación de formulario, mensajes de error por `code`, rutas
privadas, logout.

**T1.5 Perfil y preferencias (U5, S5).** En `identity`: `UpdateProfile` y `ChangePreferences` (idioma,
moneda base, formato de fecha, primer día de la semana, tema) con sus eventos; la moneda base no cambia si
el usuario ya tiene transacciones (lo comprueba un read model que alimenta `ledger` más adelante; hasta
entonces, siempre se puede). Pantalla de perfil; el front aplica los cambios al instante.

Prueba en el navegador: registrar, login, ver la app, recargar (sigue dentro), logout, login con contraseña
mala (mensaje), registro con email repetido (mensaje), cambiar idioma a inglés y tema a oscuro (toda la
app cambia y se mantiene al recargar), y un segundo usuario no ve nada del primero.

### Etapa 2 — Persistencia (antes de seguir con más datos)

**T2.1 Event store JDBC.** `JdbcEventStore` en `platform` (tabla `events` con `stream_id`, `version`,
`position`, `type`, `data`, `occurred_on`; único `(stream_id, version)`), migraciones SQL al arrancar.
Serialización con kotlinx-serialization en los módulos `events` (ver decisiones), con un nombre estable
`@SerialName("<contexto>.<Evento>.v1")` por evento.

**T2.2 Read models en Postgres.** Implementaciones JDBC de los read models existentes; reconstrucción de
read models desde el event store al arrancar si su tabla está vacía.

**T2.3 Tests con Testcontainers.** Base de tests de API contra Postgres real; los tests de API de la
etapa 1 pasan a usarla.

Prueba en el navegador: registrar, `docker compose restart backend`, login sigue funcionando.

### Etapa 3 — Cuentas, categorías y transacciones (A1–A2, C1–C2, T1–T3, D6)

**T3.1 Cuentas.** Aggregate `Account`, `OpenAccount`; read model `AccountBalances` (saldo inicial más
transacciones); `GET/POST /api/accounts`; pantalla de cuentas.

**T3.2 Categorías.** Aggregate `Category`, `CreateCategory`, `RenameCategory`, `ChangeCategoryColor`;
read model `CategoryList`; endpoints; pantalla con filtro por tipo.

**T3.3 Transacciones.** Aggregate `Transaction`: `RecordTransaction`, `UpdateTransaction`,
`DeleteTransaction` con sus eventos; read model `TransactionList` (por usuario y mes, filtros, paginado);
endpoints; pantalla de listado con filtros y formulario de alta y edición.

Prueba en el navegador: crear dos cuentas, tres categorías, cinco transacciones en dos meses; filtrar;
editar una; borrar otra; comprobar saldos de las cuentas.

### Etapa 4 — Dashboard (D1–D3)

**T4.1 `reporting`.** Contexto de solo lectura (a mano lo que Kordon no hace): read model `MonthlySummary`
y `SpendingByCategory` alimentados por eventos de `ledger` (`implementation(project(":contexts:ledger:events"))`),
queries y endpoints.

**T4.2 Front.** Dashboard: tarjetas de resumen, donut por categoría, últimas transacciones, selector de
mes, estados vacíos.

Prueba en el navegador: con los datos de la etapa 3, cifras correctas; editar una transacción y ver el
cambio en el dashboard.

### Etapa 5 — Recurrentes (R1–R4)

**T5.1 Dominio.** Aggregate `RecurringTransaction`; `CreateRecurringTransaction`,
`UpdateRecurringTransaction` (solo afecta a las ocurrencias aún no generadas), `StopRecurringTransaction`;
`GenerateDueOccurrences` que, para cada vencimiento, registra una transacción pendiente (estado
`pending`/`paid` en `Transaction`, con `MarkTransactionPaid` y `SkipOccurrence`).

**T5.2 Job.** Scheduler con coroutines en `platform` y un job diario (a mano: anotar en feedback);
endpoint de administración para lanzarlo en pruebas.

**T5.3 Front.** Pantalla de recurrentes (crear, editar, detener) y vista del mes con pagadas y pendientes (R4).

Prueba en el navegador: crear una recurrente con día de hoy, lanzar el job, ver la pendiente, marcarla
pagada, ver el dashboard actualizado.

### Etapa 6 — Calidad de uso (A3, C3, C4, T4, U4, S4)

**T6.1** Archivar cuenta y renombrar. **T6.2** Borrar categoría con reasignación. **T6.3** Categorías por
defecto al registrarse (event handler de `ledger` sobre `UserRegistered`). **T6.4** Transferencias.
**T6.5** Cambio de contraseña. **T6.6** OpenAPI.

### Etapa 7 — Presupuestos (B1–B3)

**T7.1** Aggregate `Budget` en `budgeting`; `SetBudget`, `RemoveBudget`. **T7.2** Read model
`BudgetProgress` alimentado por eventos de `ledger`. **T7.3** Pantalla de presupuestos y avisos en el
dashboard.

### Etapa 8 — Importar (X1–X2)

**T8.1** Reglas de categorización (aggregate `CategorizationRule`). **T8.2** Importación CSV: subida,
asignación de columnas, vista previa con duplicados marcados, confirmación que registra las transacciones.
**T8.3** Pantalla de importación.

### Etapa 9b — Asistente por MCP (M1–M5)

Se puede adelantar en cuanto existan la etapa 4 (dashboard) y la 5: las herramientas solo usan commands y
queries que ya hay.

**T9b.1 Tokens personales.** En `identity`: aggregate `AccessToken` (`IssueAccessToken`, `RevokeAccessToken`,
alcance, se guarda solo su hash); endpoints y pantalla en el perfil, donde el token se muestra una sola vez.

**T9b.2 Servidor MCP.** En `app/.../mcp/`, con el SDK oficial de Kotlin para MCP (comprobar su versión y su
integración con Ktor antes de empezar). Autenticación con `Authorization: Bearer <token personal>`; el
alcance decide qué herramientas se listan. Una herramienta por archivo, que valida la entrada, despacha
por el bus y devuelve texto y datos estructurados; los errores de negocio vuelven como error de la
herramienta con su `code`.

**T9b.3 Herramientas.** Las de M3 y M4 (salvo `get_forecast`, que llega con la T10.7), cada una con su descripción clara para el modelo (qué hace, unidades,
formato de fechas y de importes).

**T9b.4 Registro de llamadas (M5).** Cada llamada guarda herramienta, usuario, fecha y resultado, sin el token ni
los argumentos; endpoint y listado en el perfil.

**T9b.5 Prueba.** Tests de cada herramienta contra Postgres real (con alcance `read`, una de escritura
falla). Prueba real: añadir el servidor a Claude Code con
`claude mcp add --transport http budget-buddy http://localhost:8080/mcp --header "Authorization: Bearer <token>"`,
preguntar el resumen del mes y registrar un gasto, y comprobar el gasto en el front del navegador.

Anotar en `kordon-feedback.md`: un adaptador MCP es otra puerta de entrada como `add endpoint`; candidato
a `kordon add mcp-tool`.

### Fuera de alcance: MCP con OAuth (antigua etapa 9c)

Solo haría falta para clientes que se conectan desde la nube (conectores de claude.ai, app móvil), lo que
exige publicar el servidor en internet con HTTPS. Mientras todo sea local no se hace. Si algún día se
quiere el móvil sin publicar, la vía es una red privada (Tailscale), no OAuth.

Si se retoma: un túnel gratuito con URL fija (Tailscale Funnel recomendado; Cloudflare Tunnel con dominio
propio; ngrok con su dominio gratuito) expone solo `/mcp`, los metadatos OAuth y el login de Keycloak, con
Keycloak solo para el MCP y la web con su login propio. Todo configurado con una variable `PUBLIC_URL`.

### Etapa 10 — Informes y pulido (D4, D5, D7, T5, X3)

**T10.1** Evolución de 12 meses (D4), y ahorro acumulado y patrimonio neto (D5). **T10.4** Historial de cambios de una transacción (T5). **T10.5**
Exportar CSV (X3). **T10.7** Previsión (D7) en `reporting`: read model con el saldo de cierre de cada mes,
alimentado por eventos de `ledger`, query
`GetYearEndForecast` y función pura de regresión con tests (saldos fijos, menos de 3 meses, diciembre,
cuenta abierta a mitad del historial);
widget del dashboard como en la maqueta; herramienta MCP `get_forecast`. **T10.6** Prueba completa del MVP entero en el navegador, de registro a importación y MCP, con
capturas en el informe.

### Etapa 11 — Inversiones (X4, X5, I1–I7)

Aprobada el 2026-12-24. Tres referencias, por orden de prioridad:

1. Esta etapa.
2. `docs/INVERSIONES.md`: el caso, las decisiones, las notas técnicas y lo que queda para más adelante. Su aviso de no
   implementar nada ya no se aplica a lo que recoge esta etapa.
3. El mockup, en el lienzo https://claude.ai/artifact/CRmFwThYpjugruv9wK5obA, bajo los títulos «Inversiones» e
   «Inversiones, tema claro» (archivos `project/Inversiones*.dc.html` y `project/Inv*.dc.html`). Sus importes son
   inventados. «Inversiones» va en el menú después de «Cuentas» y, en el móvil, dentro de «Más».

Reglas que no se negocian:

- Patrimonio = saldo de las cuentas (con el dinero en espera) + participaciones × último NAV. Comprar no lo cambia.
- Ni el envío a la cuenta de inversión, ni una orden, ni un cambio de NAV cuentan como gasto o ingreso.
- El precio de compra no se escribe: es importe cobrado ÷ participaciones. El NAV solo sirve para valorar.
- Participaciones y NAV son `BigDecimal` en value objects y conservan todos sus decimales; los importes siguen en `Money`.

**11a. Importación del banco (`ledger`).** Sirve por sí sola, sin inversiones.

**T11.1 Fila original y duplicados (X5).** Cada movimiento importado guarda cuenta, fecha, importe y descripción
originales (campos nuevos del evento, con valor por defecto). Con ellos se reconoce la fila aunque el movimiento se
edite, se borre o se divida. Dos filas iguales del mismo día son dos movimientos: se cuentan las repeticiones. Se
comprueba en la vista previa y otra vez al guardar. Lo importado antes de este cambio no tiene fila original y se
sigue comparando como hasta ahora. Si coincide el importe y la fecha difiere en pocos días, se avisa de un posible
duplicado y decide el usuario; cuántos días, en `docs/DECISIONS.md`.

**T11.2 Filas como transferencia (X4).** En la vista previa, una fila puede ir a otra cuenta propia en vez de a una
categoría, en los dos sentidos según su signo. Al guardar se registra como transferencia.

Prueba en el navegador: importar un extracto con un envío a la cuenta de inversión y ver que baja el banco, sube el
dinero en espera y no cambia el gasto del mes; importarlo otra vez y no se añade nada, tampoco tras editar un
movimiento y borrar otro.

**11b. Fondos y órdenes (I1, I2, I4).**

**T11.3 Contexto y fondos (I1).** `kordon add context investments`. Alta, edición y listado de fondos: ISIN con su dígito
de control, sin repetir por usuario. Un read model de cuentas, con los eventos de `ledger`, comprueba que la cuenta es
del mismo usuario y de tipo inversión. Migración, endpoints y tests de aislamiento entre usuarios.

**T11.4 Órdenes (I2).** Registrar, corregir y borrar compras y ventas ya liquidadas: fondo, fecha del cargo o abono,
importe y participaciones. No se puede vender más de lo que hay **en esa fecha**, y se rechaza corregir o borrar una
orden si deja sin participaciones a una venta posterior. Se avisa, sin bloquear, si ya hay una orden del fondo con la
misma fecha, importe y participaciones.

**T11.5 Dinero en espera (`ledger`).** `ledger` reacciona a las órdenes registradas, corregidas y borradas y ajusta la
cuenta de inversión de forma idempotente. Es un movimiento propio: ni gasto ni ingreso, y no se edita desde
Transacciones. Presupuestos, informes y exportación no lo cuentan como gasto.

**T11.6 Posición FIFO (I4).** Función pura que, con las órdenes de un usuario e ISIN, da los lotes que quedan, su coste
y lo realizado en cada venta. Los céntimos se reparten sin perder ninguno. Tests: venta parcial, venta que cruza
varios lotes, venta total, y corregir o borrar una orden anterior a una venta. Un fondo sin NAV muestra participaciones
y coste, y su valor sale como «sin valor», nunca como cero.

**11c. Valor liquidativo (I3).**

**T11.7 NAV a mano y desde CSV.** Un NAV es ISIN, fecha y valor; uno por fondo y día. Se puede escribir uno suelto,
corregirlo y borrarlo. En el CSV el ISIN es opcional: si no viene, se elige el fondo. La vista previa separa nuevos,
repetidos (se omiten) y cambiados (se actualizan), y se vuelve a comprobar al guardar. Un solo evento por carga, con
todos sus valores. Dos cambios de lectura respecto a `BankStatement`: los NAV se leen con todos sus decimales y sin
pasar por céntimos (`16,123` es dieciséis con ciento veintitrés), y las fechas admiten el mes en letras en español y en
inglés (`22-Dec-26`). La app propone las columnas y recuerda las elegidas.

**11d. Pantallas y patrimonio (I5, I6).**

**T11.8 Pantallas.** Las del mockup, en ordenador y móvil, claro y oscuro, español e inglés: Inversiones (valor,
ganancia sin vender, dinero en espera, evolución del valor y del coste, fondos y órdenes), un fondo (compra a compra y
sus valores), nueva orden y cargar valores. El mockup no dibuja, y hay que diseñar con el mismo estilo: alta y edición
de un fondo, corregir y borrar una orden (con confirmación), los avisos de orden repetida y de vender de más, y los
estados vacíos. La fecha del último NAV está siempre a la vista. El bloque «Ventas» no se muestra hasta T11.11.

**T11.9 Dashboard, previsión y MCP (I5, D5, D7, M3).** `reporting` escucha los eventos de `investments`. «Tu dinero» pasa a
ser cuentas más fondos, también en los meses anteriores (con el último NAV conocido al cierre de cada mes), con el
desglose debajo; sin fondos queda como hoy. La previsión se calcula sobre el saldo de las cuentas más el coste FIFO de
lo que se mantiene, para que invertir no parezca gastar. En MCP, una herramienta de lectura, `get_holdings`; ninguna
que cree órdenes.

**T11.10 Prueba completa.** En el navegador, con un usuario de prueba y nunca con el de demostración: importar un
extracto con un envío a la cuenta de inversión (no cuenta como gasto); apuntar una compra (cambian el dinero en espera y
las participaciones, no el gasto del mes ni el patrimonio salvo por el NAV); cargar NAV (valor y ganancia); corregir y
borrar una orden; repetir los dos ficheros (nada se duplica). Capturas, README y `docs/PROGRESS.md`.

**11e. Ventas del año (I7).**

**T11.11 Ganancias realizadas.** Pantalla «Ventas»: por año, venta a venta con sus lotes. **Antes de empezar, confirmar**
qué fecha cuenta como adquisición para Hacienda, la de ejecución o la de liquidación. Solo afecta a esta tarea; si es la
de ejecución, las órdenes necesitan un campo de fecha más, opcional en los eventos. **Decidido:** la de ejecución, y se guarda
también la de liquidación por si hubiera que cambiar (ver `docs/DECISIONS.md`).

Fuera de esta etapa: traspasos entre fondos, descarga automática del NAV, estimar los días sin NAV, importar órdenes,
otros formatos, acciones, ETF, dividendos y otras divisas (ver «Más adelante» en `docs/INVERSIONES.md`).

### Etapa 12 — App para Windows (W1–W8)

Aprobada el 2026-12-24. Toda la app en un ordenador, sin Docker, navegador ni servidor. La versión web sigue igual.

- **T12.1 App de escritorio (W1).** Módulo `desktop`: una ventana que arranca el backend y un Postgres propio, accesibles
  solo desde el ordenador. Los datos, en una carpeta del usuario separada del programa.
- **T12.2 Copias (W2).** Una al día, otra antes de actualizar y otra antes de restaurar. Restaurar es todo o nada.
  Carpeta a elegir. Si la base de datos no abre, se aparta (nunca se borra) y se vuelve a la última copia.
- **T12.3 Junto al reloj (W3).** Cerrar la ventana no cierra la app, y puede abrirse con el ordenador. Su menú tiene el
  estilo de la app: abrir, añadir un movimiento, hacer una copia y salir.
- **T12.4 Asistentes (W4).** Puerto fijo, y la conexión lista para copiar de Claude Code, Claude Desktop y Codex.
- **T12.5 Instalador (W5).** Un `.msi` por usuario, con Java y Postgres dentro. Instalar una versión nueva encima
  conserva los datos.
- **T12.6 Pasar los datos desde Docker (W6).** El backend escribe una copia con `backup <fichero>` y la app la restaura.

- **T12.7 Sin scroll.** En un ordenador ninguna página ni ventana emergente se mueve: lo que no cabe se reparte en
  pestañas, y lo que crece se desplaza dentro de su panel. La app se ajusta a la altura de su ventana.

- **T12.8 Que aguante.** Se cierra sola si se instala otra versión encima, y vuelve a arrancar su base de datos si se cae.

Fuera de esta etapa: que se actualice sola (hay que decidir dónde se publican las versiones) y un certificado para que
Windows no avise de «editor desconocido».

## 6. Cuándo parar

En modo autónomo no se para a preguntar: las decisiones abiertas se resuelven según la tabla de
"Decisiones cerradas" y lo no previsto se anota en `docs/DECISIONS.md`. Solo se para del todo si el
proyecto queda en un estado en que no compila y no se sabe recuperar; entonces se revierte al último commit
en verde, se anota en `docs/BLOCKED.md` y se escribe el informe.
