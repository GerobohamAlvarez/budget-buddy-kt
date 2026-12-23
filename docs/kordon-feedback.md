# Lo escrito a mano que Kordon podría generar

| Qué | Veces | Plantilla que lo evitaría |
| --- | --- | --- |
| Buses en proceso (`InProcessCommandBus`, `InProcessQueryBus`, `InProcessEventBus`) | 1 | Implementaciones en `platform` al crear el proyecto |
| `InMemoryEventStore` con `Mutex` y tests de contrato del event store | 1 | Igual, con `EventStoreContract` como test base reutilizable |
| Bootstrap sin `TODO()`: `Backend` con buses, store y módulos, separado de `main` | 1 | `Application.kt` conectado a esas implementaciones |
| Modelo compartido (`UserId`, `Money`, `Currency`) | 3 | `kordon add value-object --shared` |
| Servidor Ktor: errores con `code`, logs, CORS, JWT, configuración por entorno | 1 | `kordon add http` |

Las líneas que `kordon add context` inserta en `Application.kt` van ahora en `Backend.kt`: los marcadores
`imports` y `modules` se han movido y habrá que añadir los contextos nuevos a mano.

## Fallos encontrados en lo generado

- Todos los módulos `events` producen `events-<versión>.jar`. Al empaquetar la app (`installDist`), Gradle falla por
  duplicados. Hace falta `base { archivesName = "<contexto>-events" }` en su `build.gradle.kts`.
- El script de `settings.gradle.kts` recorre `contexts/`, donde Gradle crea `contexts/build`: no falla, pero hay que
  tenerlo en cuenta en cualquier otro recorrido.
- `kordon add aggregate` crea siempre su propio id: con un id compartido (`UserId` en `shared-kernel`) hay que borrarlo.
