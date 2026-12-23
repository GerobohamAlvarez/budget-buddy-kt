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
