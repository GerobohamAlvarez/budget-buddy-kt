# Informe del MVP (2026-12-23)

El MVP de [PLAN.md](PLAN.md) está implementado: etapas 0 a 8, 9b y, de la 10, T10.1, T10.5, T10.6 y T10.7.

## Arrancarlo

```bash
docker compose up --build -d
```

Abre <http://localhost:8081>. Los datos quedan en el volumen `db-data`.

## Hecho

| Etapa | Commits |
| --- | --- |
| 0 — Base | `55fc1bd`, `ed448bc`, `9a172ec`, `4f9ff44` |
| 1 — Usuarios | `c59cbd9` |
| 2 — Persistencia | `fe5a1db` |
| 3 — Cuentas, categorías y transacciones | `fe5a1db`, `84d47f1` |
| 4 y 10 — Dashboard, evolución, previsión y exportación | `6b64c10`, `debca64`, `bb26b0e` |
| 5 — Recurrentes | `b6349d5`, `debca64`, `bb26b0e` |
| 6 — Calidad de uso: transferencias, archivar, contraseña y OpenAPI | `b6349d5`, `f61c1b0`, `debca64`, `bb26b0e` |
| 7 — Presupuestos | `52b3090`, `debca64`, `bb26b0e` |
| 8 — Importar | `b6349d5`, `debca64`, `bb26b0e` |
| 9b — MCP | `f61c1b0`, `debca64`, `bb26b0e` |
| Retoques, README y documentación | `cc3b2fa` |

Varios commits juntan más de una tarea, así que son más grandes de lo que pedía el plan.

## Comprobado

- `./gradlew build`: correcto, 223 pruebas y ninguna fallida ni omitida.
- `docker compose up --build` con las imágenes de producción: correcto, 6 min 27 s; los tres contenedores quedan en marcha.
- Recorrido completo sobre esas imágenes: los 25 pasos pasan, y las cifras cuadran con las calculadas a mano.
- El recorrido final se hizo con un Edge sin ventana, manejado con ratón y teclado, y no con el navegador integrado: su
  panel se cerraba y lo estabas usando.

Pasos del recorrido: registro, tema, cuentas (crear, archivar con y sin saldo, recuperar), importar 24 movimientos,
reimportar (24 duplicados), reglas, presupuestos, recurrentes, transferencia, dashboard, editar, cambiar de mes,
borrar una categoría pasando sus transacciones a otra, exportar, cambiar la contraseña, cerrar sesión y entrar,
inglés, tema oscuro, tokens y MCP.

| | |
| --- | --- |
| ![Dashboard](img/09-dashboard.png) | ![Gráficas](img/10-dashboard-graficas.png) |
| ![Transacciones](img/08-transacciones.png) | ![Importar](img/03-importar.png) |
| ![Recurrentes](img/06-recurrentes.png) | ![Presupuestos](img/05-presupuestos.png) |
| ![Oscuro e inglés](img/14-dashboard-oscuro.png) | ![Asistentes](img/15-asistentes.png) |

## Sin comprobar

- **Claude Code real contra el MCP** (T9b.5): necesita tu inicio de sesión. El protocolo sí está probado. Pasos en
  [BLOCKED.md](BLOCKED.md).
- El puente de Claude Desktop del README está escrito pero no probado.
- Solo se ha probado en Edge y en pantalla de escritorio, no en móvil.

## Decisiones

Están en [DECISIONS.md](DECISIONS.md). Las que más se notan al usarla:

- Los recibos pendientes no cuentan en saldos hasta confirmarlos.
- Al importar, cada fila necesita categoría.
- En diciembre la previsión apunta al diciembre siguiente.
- `RecurringTransaction` se llama `Recurrence` por el límite de nombres de Kordon.

Lo que Kordon podría generar está en [kordon-feedback.md](kordon-feedback.md).

## Después del MVP

T10.4 (historial de cambios de una transacción) e inversiones, cuando se replanteen.

La base de datos local tiene usuarios de prueba (`…@example.com`) de estos recorridos.
