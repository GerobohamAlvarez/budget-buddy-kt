# Inversiones — borrador, fuera del MVP

Aparcado el 2026-12-23 para replantearlo. **No se implementa nada de este documento** hasta que se decida y se
vuelva a pasar a `PLAN.md`. Lo que sigue es el diseño tal como estaba al sacarlo del plan.

## Decisiones que había

| Tema | Decisión |
| --- | --- |
| Monedas | Cuentas y transacciones siempre en la moneda base del usuario. Solo los activos de inversión pueden cotizar en otra moneda (EUR y USD): cada operación guarda su tipo de cambio, y la valoración usa el tipo de cambio actual introducido a mano. Todo se muestra en la moneda base |
| Inversiones | Renta variable: acciones, ETF y fondos. Cada cartera está ligada a una cuenta de tipo inversión (la del bróker): comprar (importe más comisiones) resta de su saldo; vender y cobrar dividendos netos suma. **Plusvalías por FIFO por usuario e ISIN**, no por cartera: los lotes del mismo ISIN en varios brókers forman una sola cola por fecha de compra, como exige Hacienda para valores homogéneos; el coste medio se muestra solo como dato. La cantidad sí se lleva por cartera: no se puede vender en una cartera más de lo que hay en ella. Si se vende con pérdidas y hay recompra del mismo ISIN dentro del plazo legal, se muestra un aviso, sin calcular el ajuste fiscal. Un traspaso entre fondos no genera plusvalía: los lotes pasan al fondo destino con su fecha y su coste. Los movimientos que las inversiones generan en la cuenta del bróker no cuentan como gasto ni ingreso del mes y no se editan desde Transacciones |
| Precios de inversión | Introducidos a mano (valor liquidativo o cotización, con su fecha); la app avisa si un precio tiene más de 7 días. Se leen a través de un puerto `PriceSource` en `investments`, con una sola implementación, la manual: un proveedor automático se podrá añadir después sin tocar el dominio. Ninguna API externa ni clave en el MVP |

## Inversiones (`investments`)

Solo registra lo que el usuario hizo en su broker; nunca ejecuta operaciones.

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| I1 | Cartera ligada a la cuenta del bróker; activos con nombre, ISIN, ticker opcional, tipo (acción, ETF, fondo) y moneda (EUR o USD) | P1 |
| I2 | Registrar compra y venta (fecha, cantidad con decimales, precio, comisiones, tipo de cambio si es USD) y traspaso entre fondos | P1 |
| I3 | Precio actual a mano por activo, con fecha; aviso si tiene más de 7 días. Tipo de cambio USD/EUR actual a mano | P1 |
| I4 | Posiciones: cantidad, coste (FIFO), valor, plusvalía latente y rentabilidad, en la moneda base; total de la cartera | P1 |
| I5 | Plusvalías y minusvalías realizadas por año, venta a venta con los lotes FIFO que consume, para la declaración de la renta. Aviso en las ventas con pérdidas si hay recompra del mismo ISIN dentro del plazo legal, antes o después de la venta | P1 |
| I6 | Dividendos: bruto, retención en origen, retención en España y neto cobrado; total por año | P1 |
| I7 | Reparto de la cartera por activo y por moneda (gráfico) y evolución del valor | P2 |
| I8 | Importar operaciones desde el CSV del bróker con el importador de X1 (asignación de columnas guardada; plantilla para MyInvestor si hay un archivo de ejemplo en `docs/samples/`) | P2 |

## Etapa 9 — Inversiones (I1–I8)

**T9.1 Dominio.** `Portfolio` (cartera y su cuenta), `Asset` y `Holding`, uno por usuario e ISIN, con la cola
única de lotes FIFO y la cantidad por cartera. `RecordBuy`, `RecordSell`, `RecordFundTransfer`,
`RecordDividend`, `UpdatePrice`, `UpdateExchangeRate`. Un traspaso toca dos `Holding`: sale del origen con sus
lotes en el evento y un event handler los incorpora al destino. Los eventos de compra, venta y traspaso llevan
el coste que añaden o consumen, porque lo usan `ledger` y `reporting`. Importes intermedios y cantidades con
`BigDecimal` en value objects; tests de FIFO con ventas parciales, varios lotes, el mismo ISIN en dos carteras,
traspasos y USD.

**T9.2 Precios.** Puerto `PriceSource` con la implementación manual.

**T9.3 Conexión con las cuentas.** Solo por eventos. `ledger` reacciona a compras, ventas y dividendos y
registra el movimiento en la cuenta del bróker, en la moneda base y de forma idempotente (repetir un evento no
duplica el movimiento). `investments` mantiene, con los eventos de `ledger`, un read model de cuentas para
comprobar que la cartera se liga a una cuenta de tipo inversión del mismo usuario.

**T9.4 Read models.** `Holdings`, `RealizedGains` (por año, con el aviso de recompra) y `Dividends` (por año).
El plazo de recompra es de dos meses para acciones y ETF cotizados; el de los fondos se comprueba en una fuente
oficial antes de implementarlo y se anota en `docs/DECISIONS.md`.

**T9.5 Front.** Pantalla de inversiones (posiciones, operaciones, plusvalías, dividendos) y patrimonio neto en
el dashboard (D5). El coste y la plusvalía se muestran por ISIN; por cartera, solo cantidad y valor.

**T9.6 Reparto y evolución (I7).**

**T9.7 Importar operaciones del bróker (I8).** Solo CSV. Si no hay archivo de ejemplo de MyInvestor en
`docs/samples/`, solo la asignación de columnas genérica, y se anota en `docs/BLOCKED.md` que falta la plantilla.

Prueba en el navegador: dos carteras con el mismo ISIN, comprar en ambas, vender parte en una y comprobar los
lotes consumidos, el saldo de la cuenta del bróker y que el gasto del mes no cambia; registrar un dividendo y un
traspaso; vender con pérdidas y recomprar para ver el aviso.

## Qué más habría que cambiar en el plan al retomarlo

- Crear el contexto con `kordon add context investments` y añadir la pantalla al menú.
- **D5:** el patrimonio neto pasa a ser cuentas más inversiones.
- **D7:** la previsión pasa a calcularse sobre el capital (saldo de las cuentas más coste FIFO de las posiciones
  abiertas), para que invertir no parezca gastar. `reporting` tendría que escuchar los eventos de `investments`.
- **MCP:** herramienta de lectura `get_holdings`; nunca herramientas que operen sobre inversiones.
- **Después:** proveedor automático de precios e importación desde Excel.
