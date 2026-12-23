# Decisiones

## T0.1 — UI web con Compose `wasmJs` (2026-12-23)

Se mantiene Compose Multiplatform `wasmJs` (Compose 1.13.0, Kotlin 2.5.0). Resultado de la prueba:

- (a) `runComposeUiTest` funciona en `desktop`.
- (b) En el navegador se ve bien y responde a ratón y teclado, con tildes. Los campos de texto deben ser
  `singleLine`: si no, el tabulador escribe en el campo en vez de pasar al siguiente.
- (c) El árbol de accesibilidad expone textos, campos (`role=textbox`) y botones (`role=button`) dentro del
  shadow root de `compose-component`, así que las pruebas en el navegador pueden leerlos además de capturar.

## Gradle

- Un solo build para backend, `api` y `frontend`: comparten catálogo de versiones y el módulo `api`.
- Builds en paralelo, con caché de salidas y de configuración, y 6 procesos como máximo.

## T0.7 — Front

- Los textos son una interfaz Kotlin (`Texts`) con una implementación por idioma: si falta una traducción no compila.
- La página actual va en la dirección (`#/transactions?...`): recargar y los botones atrás y adelante funcionan.
- Inter y Space Grotesk (licencia OFL, en `frontend/licenses`) van dentro de la app: no se pide nada a internet.
- La maqueta dice «Dashboard» en español; se mantiene.

## T0.8 — Docker

- El backend se empaqueta con `installDist` (scripts y jars) en vez de un fat jar: evita un plugin más y el
  problema de fusionar ficheros `META-INF/services`. Se arranca igual, con un solo contenedor.
- Los puertos se publican solo en `127.0.0.1`: es una app local.
