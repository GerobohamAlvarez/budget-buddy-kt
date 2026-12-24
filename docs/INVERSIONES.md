# Inversiones — diseño, fuera del MVP

Aparcado el 2026-12-23 y replanteado el 2026-12-24 para reducirlo a lo necesario: fondos en euros, con órdenes
a mano y NAV desde CSV. **No se implementa nada de este documento** hasta que se pase a `PLAN.md`.

## El caso que cubre

El dinero pasa por tres sitios:

> **Banco** → **cuenta de inversión** (dinero en espera) → **fondo indexado**

| Paso | Qué ocurre | ¿Gasto o ingreso? |
| --- | --- | --- |
| Enviar dinero a la cuenta de inversión | Baja el banco, sube el dinero en espera | No, es una transferencia |
| Comprar el fondo | Baja el dinero en espera, suben las participaciones | No, es una compra |
| Cambia el NAV (valor liquidativo) | Cambia el valor del fondo | No, es ganancia o pérdida sin realizar |

**Patrimonio = saldo de las cuentas (incluido el dinero en espera) + participaciones × último NAV.** Comprar no lo
cambia.

Hoy hay un solo fondo, `IE000ZYRH0Q7` (iShares Developed World Index Fund, clase S, acumulación, EUR), en
MyInvestor. El diseño admite varios fondos y no depende de ninguna gestora ni de ningún bróker.

## Decisiones

| Tema | Decisión |
| --- | --- |
| Alcance | Solo fondos en euros. La app registra lo que el usuario ya hizo; nunca ejecuta operaciones |
| Datos | Todo se carga a mano o desde CSV. Ninguna API externa, clave ni descarga automática |
| Ficheros | Solo CSV. Si el origen da otro formato, lo convierte el usuario |
| Importaciones | Dos, independientes: banco y NAV. Se cargan en cualquier orden, y repetir un mes o un año no duplica nada |
| Órdenes | A mano, cuando ya están liquidadas: fecha del cargo, importe cobrado y participaciones |
| Dinero | Una orden mueve el dinero en espera, sin contar como gasto ni ingreso. No se importa el extracto de la cuenta de inversión: sus intereses y comisiones se apuntan a mano |
| Precio de compra | No se escribe: es importe cobrado ÷ participaciones. El NAV solo sirve para valorar, nunca para calcular lo pagado |
| Valor | Usa el último NAV cargado, con su fecha a la vista. No hace falta uno por día |
| Ventas | Por FIFO, por usuario e ISIN |
| Correcciones | Órdenes y NAV se pueden corregir y borrar |

## Las dos importaciones

| CSV | Columnas | Qué es la misma fila | Si ya existe |
| --- | --- | --- | --- |
| Banco | Fecha, descripción, importe | Cuenta, fecha, importe y descripción originales | Se omite |
| NAV | Fecha, valor; ISIN opcional | Fondo y fecha | Se omite; si cambió el valor, se actualiza |

En el banco se cuentan las repeticiones: dos filas iguales del mismo día son dos movimientos.

**Parte común:** leer el CSV, asignar columnas (la app las propone y las recuerda) y vista previa con filas nuevas,
repetidas y actualizadas. Los duplicados se comprueban al previsualizar y **otra vez al guardar**.

**Lectura de valores.** El lector actual (`BankStatement`) necesita dos cambios para los NAV:

- **Decimales:** `readAmount` lee céntimos y toma `16,123` por dieciséis mil ciento veintitrés. Los NAV necesitan su
  propia lectura, con todos sus decimales y sin pasar por céntimos.
- **Fechas:** aceptar el mes en letras, en inglés y español (`22-Dec-26`), como las da BlackRock.

### Banco

El importador ya existe (X1). Hoy compara cuenta, día e importe, también con las transferencias. Falta:

- **Marcar una fila como transferencia** a otra cuenta. Hoy todo lo importado es gasto o ingreso, así que enviar dinero
  a la cuenta de inversión contaría como gasto.
- **Guardar la fila original** con cada movimiento, para reconocerla aunque después se edite o se borre, y para
  distinguir dos compras del mismo importe el mismo día.
- **Avisar de un posible duplicado** si coincide el importe y la fecha difiere en pocos días: pasa con lo apuntado a
  mano y con los recurrentes.

### NAV

- Un NAV es siempre ISIN, fecha y valor, venga de donde venga. Si el fichero no trae el ISIN, se elige el fondo.
- También se puede escribir uno suelto.

## Órdenes a mano

- **Datos:** fondo, compra o venta, fecha del cargo o del abono, importe real y participaciones con sus decimales.
- **Solo liquidadas:** así no hay estados pendientes ni importes provisionales.
- **Posible repetida:** se avisa si el fondo ya tiene una orden con la misma fecha, importe y participaciones.
- **Control:** si el dinero en espera de la app no coincide con el del bróker, falta algo por apuntar.

**Por qué no se importan.** El fichero de MyInvestor trae fecha, ISIN, importe estimado, participaciones y estado. La fecha
es la de ejecución, no la de liquidación, y el importe no siempre es lo cobrado (200 € estimados, 199,40 € reales).
Deducir el importe con el NAV tampoco es fiable: en dos órdenes, el NAV del día no cuadraba y el de dos días hábiles
después solo encajaba de forma aproximada.

## Funcionalidades (`investments`)

| Id | Funcionalidad | Prio |
| --- | --- | --- |
| I1 | Fondos: nombre, ISIN y cuenta de inversión desde la que se paga | P1 |
| I2 | Registrar, corregir y borrar órdenes de compra y venta; no se pueden vender más participaciones de las que hay | P1 |
| I3 | NAV a mano y desde CSV | P1 |
| I4 | Posición por fondo y total: participaciones, coste de lo que se mantiene (FIFO), valor, ganancia en euros y en %, y fecha del último NAV | P1 |
| I5 | Patrimonio en el dashboard: cuentas más fondos | P1 |
| I6 | Evolución del valor y de lo aportado | P2 |
| I7 | Ganancias realizadas por año, venta a venta con sus lotes FIFO | P2 |

## Etapas

**1. Importación del banco (`ledger`).** Transferencias, fila original, comprobación al guardar y aviso de posible
duplicado. Sirve por sí sola, sin inversiones.

**2. Fondos y órdenes.** Contexto `investments`, creado con `kordon add context investments`. Participaciones y NAV con
`BigDecimal` en value objects. Tests de FIFO con ventas parciales y varios lotes, y de
corregir o borrar una orden anterior a una venta.

**3. NAV.** Carga a mano y desde CSV.

**4. Pantallas.** Inversiones (posiciones, órdenes, NAV y evolución) y patrimonio en el dashboard.

Prueba en el navegador: importar un extracto con un envío a la cuenta de inversión y comprobar que no cuenta como
gasto; apuntar una compra y comprobar el dinero en espera, las participaciones y que el gasto del mes no cambia;
cargar NAV y comprobar el valor y la ganancia; repetir los dos ficheros y comprobar que nada se duplica.

## Notas técnicas

- **Conexión con las cuentas:** solo por eventos. `ledger` reacciona a las órdenes registradas, corregidas y borradas, y
  ajusta la cuenta de inversión de forma idempotente. Es un movimiento propio, ni gasto ni ingreso, y no se edita
  desde Transacciones.
- **Cuenta de inversión:** `investments` mantiene, con los eventos de `ledger`, un read model de cuentas para comprobar
  que es del mismo usuario y de tipo inversión.
- **NAV como eventos:** los carga el usuario y pueden no estar en ningún otro sitio. Un evento por carga con todos sus
  valores, no uno por día: un histórico puede traer miles.
- **D5:** el patrimonio neto pasa a ser cuentas más fondos.
- **D7:** la previsión se calcula sobre el saldo de las cuentas más el coste FIFO de lo que se mantiene, para que
  invertir no parezca gastar. `reporting` tendría que escuchar los eventos de `investments`.
- **MCP:** una herramienta de lectura, `get_holdings`. Ninguna que cree órdenes.

## Por confirmar

- Qué fecha cuenta como adquisición para Hacienda, la de ejecución o la de liquidación, antes de hacer I7.

## Más adelante

- **Traspasos entre fondos.** Lo primero que hará falta con un segundo fondo: no generan plusvalía, y los lotes pasan al
  destino con su fecha y su coste. Registrarlos como venta y compra daría una ganancia que no existe.
- **Descarga automática del NAV.** La ficha de BlackRock enlaza un fichero con todo el histórico, sin clave. Probado el
  2026-12-24 con el fondo actual (producto 345277): 329 valores. Es XML con extensión `.xls`, no es una API
  documentada y no se han revisado sus condiciones de uso.
- **Estimar los días sin NAV** con un ETF del mismo índice y el cambio EUR/USD. Con el NAV de `IE00B4L5Y983` y el cambio
  del BCE, el error medio fue del 0,21 %, frente al 0,58 % de usar el NAV del día anterior. Para el precio en el
  momento, el candidato es URTH, que figura en el plan gratuito de Twelve Data; falta probarlo con una clave.
- **Importar órdenes**, si algún bróker da el importe cobrado y la fecha de liquidación.
- **Otros formatos** (`.xls`, `.xlsx`), acciones y ETF, dividendos, otras divisas y el aviso por recompra tras vender
  con pérdidas.
