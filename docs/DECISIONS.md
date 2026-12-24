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
- Inter (licencia OFL, en `frontend/licenses`) va dentro de la app: no se pide nada a internet.
- La maqueta dice «Dashboard» en español; se mantiene.

## Diseño nuevo (2026-12-24)

Sustituye al aspecto de la maqueta del plan; la estructura y los textos siguen siendo los suyos.

- Fondo negro o blanco, paneles grises y un botón principal en blanco o negro. El color queda para los datos: verde
  ingresos, ámbar aviso, rojo problema, y el de cada categoría. Una prueba exige contraste de 4,5 en los dos temas.
- El usuario elige un color y un icono por categoría; cada tema usa su propio tono de ese color. Las categorías que ya
  existían conservan su color.
- El icono y el total de cada día los da el servidor: el total es de todo el día aunque la página lo corte, y no suma
  transferencias ni pendientes.
- «Por confirmar» sustituye a «Pendiente del mes» en el dashboard, y «Balance de 12 meses» a «Ahorro acumulado».
- Por debajo de 1120 px la app usa una columna y una barra abajo: con el menú al lado, los paneles no caben. Los
  formularios ocupan toda la pantalla; las preguntas de borrado siguen siendo un cuadro.
- El dashboard enseña los 2 pendientes más antiguos y los 3 avisos peores, con «Ver todo» y el número si hay más.
- La cuenta que sale puesta es la de la última transacción guardada en ese navegador; si no hay, una de banco.
- En un navegador, Ktor lanza un `Error` cuando se pierde la conexión: el cliente de la API lo convierte en
  `ConnectionException` para que las pantallas lo muestren.
- Una fila que se puede pulsar no lleva un nombre propio: así un lector de pantalla lee también su importe.

## T0.8 — Docker

- El backend se empaqueta con `installDist` (scripts y jars) en vez de un fat jar: evita un plugin más y el
  problema de fusionar ficheros `META-INF/services`. Se arranca igual, con un solo contenedor.
- Los puertos se publican solo en `127.0.0.1`: es una app local.

- Calendario propio y mínimo (`Calendar.kt`) en vez de `kotlinx-datetime`: solo hacen falta cuatro funciones.

## Dinero, cuentas y transacciones

- El signo sale del tipo de la categoría: los importes se guardan siempre positivos.
- La moneda base se bloquea con la primera transacción; las transferencias no la bloquean.
- El saldo inicial se corrige editando la cuenta, no al importar: cambia el saldo y el patrimonio de todos los meses. El
  día de apertura no cambia, y una cuenta archivada tampoco.
- Convertir una transacción en transferencia, o al revés, borra una y crea la otra con otro id. La nueva hereda la línea
  del extracto, y la línea cuenta una sola vez, así que volver a importar el mismo fichero la sigue reconociendo. Una
  pendiente se confirma antes, porque una transferencia nunca está pendiente.
- Al cambiar la categoría de un movimiento, la app ofrece cambiar los demás con la misma descripción y crear la regla.
  No lo hace sola.
- Un periodo es un mes, este año, 12 meses, todo o dos fechas, y va en la dirección de la página. «12 meses» son meses
  de calendario: el actual y los once anteriores. Un periodo se compara con las mismas fechas del año anterior y, si son
  fechas sueltas, con los días de justo antes; de lo que no ha terminado, solo cuenta lo que ya ha pasado.
- `report_totals` guarda los totales por día. El patrimonio se dibuja por días hasta tres meses y por meses en adelante.
- Un asistente puede ordenar (categorías, reglas, transferencias, saldo inicial), pero sigue sin poder borrar.
  `categorize_transactions` admite `dryRun` para enseñar antes qué cambiaría.
- Qué día es «hoy» lo decide la zona horaria del servidor (`TZ`, por defecto `Europe/Madrid`).
- Una cuenta solo se archiva con saldo cero y sin recurrentes activas ni pendientes. Mientras está archivada, sus
  transacciones y transferencias no cambian.
- Al registrarse se crean 14 categorías en el idioma del usuario, con un event handler sobre `UserRegistered`. La
  maqueta además creaba una cuenta «Banco»; manda el plan: solo categorías.
- Borrar una categoría mueve sus transacciones, recurrentes y reglas a otra del mismo tipo.

## Recurrentes

- Kordon limita los nombres de aggregate a 18 caracteres: `RecurringTransaction` se llama `Recurrence`.
- Cada vencimiento es una transacción pendiente, que no cuenta en saldos ni informes hasta confirmarla.
- El trabajo diario corre al arrancar y al cambiar el día (lo mira cada 15 minutos). Crear o editar una recurrente ya
  genera lo que vence hoy. `POST /api/recurrences/generate` lo lanza solo para el usuario de la sesión.

## Presupuestos e informes

- Hay un presupuesto por categoría, desde el mes actual en adelante. Avisa desde el 80 % y al superarlo.
- Previsión: recta por mínimos cuadrados sobre los saldos de cierre de los últimos 12 meses cerrados, con 3 como
  mínimo. El saldo inicial de una cuenta cuenta en todos los meses, para que abrirla no parezca un ingreso. En
  diciembre se estima el diciembre siguiente.

## Importar y exportar

- Una fila solo se importa con categoría o con otra cuenta: la pone una regla o el usuario. Elegirla en una
  fila la pone también en las que tienen la misma descripción sin números.
- Cada movimiento importado guarda la línea del extracto (cuenta, fecha, importe y descripción). Es un duplicado si esa
  línea ya se importó, aunque el movimiento se haya editado, dividido o borrado, contando repeticiones.
- Lo que no viene de un extracto (a mano, recurrente o importado antes de guardar la línea) se compara por día e importe
  con signo. Si solo coincide el importe y hay hasta 3 días de diferencia, se avisa de una posible repetida: sigue
  marcada, porque quitar un movimiento real es peor que avisar de más, y se pueden quitar todas de una vez.
- Al guardar se vuelve a comprobar. Si alguna línea se importó mientras tanto, no se guarda ninguna. Una duplicada que
  el usuario marca a propósito sí se importa.
- Una fila puede ser una transferencia a otra cuenta, o desde ella si el importe es positivo. Al importar luego el
  extracto de la otra cuenta, ese movimiento ya cuenta como suyo. Las reglas solo ponen categorías, no transferencias.
- Gana la regla con el texto más largo. Las reglas nuevas se guardan después de importar, para que un fallo al
  crearlas no invite a importar otra vez.
- El CSV se lee como UTF-8 y, si no es válido, como Windows-1252. La cabecera es la línea anterior a los primeros
  datos. El navegador recuerda las columnas de cada cuenta.
- El CSV exportado lleva BOM y un apóstrofo delante de lo que una hoja de cálculo tomaría por fórmula.

## Inversiones

- Un fondo es un solo aggregate con sus órdenes y sus valores: así se comprueba de una vez que ninguna venta se queda sin
  participaciones, y cada carga de valores es un solo evento con los que son nuevos o cambian.
- Una orden tiene la fecha del cargo o abono y, si se sabe, la de ejecución (el día del valor aplicado). Para el FIFO y
  el año de cada venta cuenta la de ejecución y, si falta, la del cargo. Lo decide un solo sitio, `FundOrder.taxDate`:
  para usar la del cargo basta cambiar esa línea, porque las dos quedan guardadas. No se ha encontrado una fuente
  oficial que lo aclare; la pantalla pide compararlo con el informe fiscal del bróker.
- El dinero de la cuenta y la evolución del patrimonio siguen la fecha del cargo o abono, para no contar dos veces lo
  que aún está de camino.
- «Ventas» no aplica las reglas fiscales sobre pérdidas (recompra en dos meses, compensación): solo da lo ganado.
- El mismo día, las compras van antes que las ventas. Una venta reparte sus céntimos entre las compras de las que sale,
  y la última parte se lleva lo que queda, así nunca falta ni sobra uno.
- Una orden guarda la cuenta que la pagó: cambiar la cuenta del fondo solo afecta a las siguientes. No se registran,
  corrigen ni borran órdenes de una cuenta archivada, porque su saldo ya es cero.
- Participaciones y valores admiten hasta 12 decimales y viajan en la API como texto (`"13.0548"`).
- La moneda base tiene que ser el euro para crear un fondo.
- En Transacciones una orden es un movimiento propio (`buy`, `sell`), con el nombre del fondo, que no suma en gastos ni
  ingresos. En el CSV exportado sale con ese tipo.
- La gráfica de Inversiones va día a día desde el 1 del mes de la primera orden, con un máximo de 12 meses. Un día sin
  valor, como un domingo, usa el último conocido. Lo anterior a la primera orden queda vacío: a cero, aplanaría el resto.
- Al cerrar un mes sin ningún valor conocido, un fondo cuenta por su coste: si no, comprarlo parecería perder el dinero.
  En su pantalla sale como «sin valor».
- El patrimonio y la previsión los une la API, como el saldo de los objetivos: `investments` da cada mes el valor, el
  coste y lo ganado al vender, y `reporting` los suma. Así el cálculo FIFO está en un solo sitio.
- «En el mes», en el dashboard, es lo que cambia el patrimonio cuando hay fondos: incluye lo que suben o bajan.
- Una orden repetida se avisa al guardar, y guardarla otra vez sin cambiar nada la acepta. Borrar un valor se
  puede deshacer; borrar una orden pregunta antes, porque cambia el coste y la ganancia de las ventas posteriores.
- En un valor, un separador que sale una sola vez es el decimal, también en `16,123`. En un CSV con columna ISIN, manda
  el de cada fila; si no lo trae, vale el fondo elegido. Se admiten hasta 10.000 filas.

## Acceso y MCP

- La sesión lleva una huella de la contraseña: al cambiarla, las demás sesiones terminan.
- Los tokens personales son `bb_` y 32 bytes al azar; solo se guarda su SHA-256. Duran 180 días, contados desde que se
  crearon, también los de antes de esta regla.
- Restaurar una copia revoca todos los tokens: uno revocado después de hacerla volvería a funcionar.
- Tras 5 contraseñas mal seguidas, ese correo espera 1 minuto, y el doble cada vez hasta 15. Se guarda en memoria y va
  por correo, no por dirección: en la app instalada todos llegan desde la misma. Un correo sin registrar se trata igual.
- El tamaño máximo es de 64 KB al entrar o registrarse y de 10 MB en lo demás, como en `nginx.conf`.
- `/mcp` es HTTP sin estado y solo admite tokens personales. Con alcance `read` las herramientas de escritura ni se
  ven. Los importes van en céntimos; cuentas y categorías valen por nombre o por id.
- El registro de llamadas guarda herramienta, token (su nombre), fecha y código de error, nunca los argumentos.
- El documento OpenAPI se genera de los DTO y de una lista de endpoints; un test falla si falta o sobra una ruta.

## Mejoras de uso

- Deshacer guarda eventos nuevos (`TransactionRestored`, `TransferRestored`): el historial no se toca. Deshacer el
  borrado de un objetivo lo crea otra vez, porque nada más depende de él.
- En una transacción nueva la categoría empieza vacía: la propone una regla o la elige el usuario.
- La sesión dura 1 hora y se renueva mientras se usa, con un máximo de 30 días desde que se entró.
- Dividir una compra crea una transacción por parte, todas del mismo tipo. Las partes guardan cuál es la primera
  (`splitFrom`), y al importar cuentan como un solo movimiento del banco. La primera parte se queda con lo que falta
  hasta el total, así siempre suman. En la lista cada parte se ve y se edita por separado.
- La media de cada categoría sale de los 6 meses anteriores como máximo, y hacen falta 2. Un mes sin gasto cuenta como
  cero; los meses anteriores a la primera transacción no cuentan.
- Un objetivo de ahorro está en `budgeting`. Lo ahorrado se apunta a mano o es el saldo de una cuenta; ese saldo lo une
  la API, porque es de `ledger`. Dos objetivos con la misma cuenta cuentan el mismo dinero.
- Un objetivo se completa a mano, llegue o no a la meta. Guarda lo que había ese día, así gastar luego ese dinero no lo
  cambia. Ya no pide ahorrar, y para corregirlo o borrarlo hay que reabrirlo.
- Lo que hay que apartar al mes es lo que falta entre los meses que quedan, redondeado hacia arriba. El mes de la fecha
  no se cuenta, salvo que sea el actual.

## App para Windows

- La app instalada es el mismo backend y la misma interfaz, en un solo programa. Se queda con Postgres porque las
  consultas ya son suyas; pasar a SQLite sería reescribirlas. Viene de `embedded-postgres-binaries`, con las bibliotecas
  de Visual C++ del JDK al lado, porque un Windows nuevo puede no tenerlas.
- Una copia guarda solo los eventos y las llamadas de los asistentes. Lo demás se calcula, así que una copia vale para
  cualquier versión posterior de la app y de Postgres.
- Cifrar las copias es opcional: AES-256-GCM con una clave sacada de la contraseña (PBKDF2, 600.000 vueltas). La
  contraseña no se guarda; la clave sí, en `settings.properties`, porque las copias automáticas no pueden preguntar. No
  protege de quien ya entra en este ordenador, que tiene la base de datos al lado. Al activar, cambiar o quitar la
  contraseña se hace una copia, para que la última siempre se abra aquí sin preguntar.
- Las copias son de toda la app, no de un usuario, y no están en la API: ningún asistente puede hacerlas ni restaurarlas.
- Pasar a otra versión mayor de Postgres exige crear la base de datos de nuevo y restaurar la copia de antes de
  actualizar: sus ficheros no son compatibles entre versiones mayores.
- El puerto es siempre el 47600, porque los asistentes lo tienen en su configuración. El de Postgres cambia en cada
  arranque. Los dos escuchan solo en `127.0.0.1`.
- Las páginas y ventanas emergentes están hechas para 760 puntos de alto. En una ventana más baja, la app instalada lo
  encoge todo hasta un 80 % para que quepa: un portátil a 150 % solo deja 650. En un navegador no se encoge, porque los
  lectores de pantalla recibirían posiciones equivocadas; ahí, si no cabe, la página se desplaza.
  `StillScreensTest` falla si alguna página o ventana necesita desplazarse a ese tamaño.
- Windows no cierra la app al instalar otra versión encima, pero sí le quita su Postgres. Por eso la app mira cada medio
  segundo si sus ficheros ya son de otra versión y, si es así, se cierra sola (`ProgramWatch`).
- Si la base de datos se cae, la app lo dice y la arranca otra vez en su mismo puerto, sin cerrar lo que el usuario tenía
  abierto. Si vuelve a caerse antes de un minuto, para y ofrece reintentar o volver a la última copia.
- Un fallo técnico al comprobar la sesión responde 500, no 401: la sesión sigue valiendo.
- *Salir* no hace la copia si no hay base de datos, y a los 30 segundos termina pase lo que pase.
- El menú junto al reloj es una ventana propia, porque al de Windows no se le puede dar el estilo de la app.
- Las contraseñas de la base de datos y de las sesiones se crean al azar en cada ordenador, en `settings.properties`.

## Dependencias añadidas

HikariCP (conexiones), Flyway (migraciones), commons-csv (extractos), java-jwt y bcrypt (acceso) y el SDK oficial de
MCP para Kotlin. La app para
Windows añade Postgres para Windows, el cliente CIO de Ktor y, solo al compilar, `xz`. Solo las usan `platform`, `app` y
`desktop`; los contextos siguen con stdlib y coroutines.

## Consejos de una IA

- La app hace las cuentas y la IA las explica: `get_financial_overview` y `get_spending_to_review` dan medias y sospechas
  ya calculadas, en euros con decimales. Un modelo pequeño se pierde sumando movimientos o con céntimos.
- Los conceptos del banco los escribe cualquiera, así que pueden traer órdenes para la IA. Todo texto sale limpio y
  marcado como dato, pero eso solo lo hace más difícil: el límite de verdad es lo que permite el token.
- `advice` solo ve cinco herramientas y ninguna escribe. Con `propose` lo que cambiaría se prueba, se deshace y espera a
  que el usuario lo apruebe; la app enseña lo que va a cambiar, nunca con las palabras de la IA.
- «Sobre ti» no se comparte hasta que el usuario lo marca, y una IA solo puede proponer cambios, aunque su token escriba.
  Ni la nota ni ese permiso los puede tocar.
- La IA no guarda notas propias: un engaño se quedaría escrito y volvería en cada conversación.
- Las propuestas no van en las copias, y al revocar un token se borran las suyas.
- Al crear un token se avisa de que el proveedor de la IA puede acceder a los datos.
