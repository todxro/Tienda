# Tienda

Aplicación de escritorio en Java Swing para gestionar un catálogo, registrar compras y consultar ventas.

## Enlaces de entrega

- Repositorio: [https://github.com/todxro/Tienda](https://github.com/todxro/Tienda)
- Video de demostración: pendiente de grabar y publicar.

## Índice del proyecto

### Interfaz
- `src/tienda/VentanaUsuario.java`: catálogo, cuenta, carrito y asistente Gemini del cliente.
- `src/tienda/GeminiAPIClient.java`: consultas de clientes sobre productos mediante Gemini.
- `src/tienda/VentanaAdmin.java`: inventario e historial de ventas.

Dentro de `VentanaUsuario.java`, el índice al inicio de la clase agrupa los métodos de acceso,
catálogo, compra, consultas de productos e inicio de la aplicación.

### Lógica y datos
- `src/tienda/Inventario.java` y `src/tienda/Producto.java`: productos y persistencia del inventario.
- `src/tienda/Cuenta.java`, `src/tienda/Usuario.java` y `src/tienda/Carrito.java`: cuentas de cliente y compras.
- `src/tienda/GestorUsuarios.java`, `src/tienda/GestorVentas.java` y `src/tienda/GestorOfertas.java`:
  persistencia de usuarios, pedidos y ofertas.
- `src/tienda/Venta.java`: datos y formato CSV de una venta.
- Cada venta recibe un ticket único `PED-...`. ADMIN puede cancelar pedidos pendientes o en
  preparación; al cancelar, el stock de sus productos vuelve al inventario. Los pedidos despachados
  o entregados no se pueden cancelar. Las ventas se registran en el equipo ADMIN y los cambios de
  estado se notifican al cliente conectado.
- ADMIN puede crear cupones y ofertas temporales. Las ofertas por producto usan un precio fijo;
  las ofertas por categoría aplican un porcentaje. Si ambas coinciden, prevalece la oferta del
  producto. El cupón se calcula después de la oferta.
- Lista de deseos y reposición: el cliente puede marcar favoritos y suscribirse a productos sin
  stock. ADMIN muestra cuántos clientes esperan reposición y cuántos tienen el producto en deseos.
  Al reponer stock o bajar el precio se envían avisos por socket al cliente identificado.

### Archivos y recursos
- `inventario.csv`, `ventas.csv`, `cupones.csv`, `ofertas.csv`, `tarifas_envio.csv` y
  `config_envio.txt`: datos de la tienda persistidos en la carpeta raíz del ADMIN.
- `usuarios.csv`: cuentas locales del cliente. Los datos personales no se envían a Gemini; al
  confirmar una compra, el nombre, RUT y correo se envían al ADMIN para registrar el pedido.
- `imagenes/`: imágenes de productos, nombradas con su ID (por ejemplo, `P02.png`).
- `bin/`: clases compiladas; no contiene el código fuente.

## Compilar y ejecutar

Se necesita Java 11 o posterior, con `java`, `javac` y `jar` disponibles en el `PATH`.
Desde la carpeta raíz del proyecto, compila y crea los dos ejecutables en PowerShell:

```powershell
javac --release 11 -encoding UTF-8 -d bin src\tienda\*.java
jar --create --file Tienda-Usuario.jar --main-class tienda.VentanaUsuario -C bin .
jar --create --file Tienda-Admin.jar --main-class tienda.VentanaAdmin -C bin .
```

Los comandos generan `Tienda-Usuario.jar` y `Tienda-Admin.jar` en la raíz. Para ejecutar el cliente:

```powershell
java -jar .\Tienda-Usuario.jar
```

Para abrir el panel de administración:

```powershell
java -jar .\Tienda-Admin.jar
```

Ejecuta los comandos desde la carpeta raíz del ADMIN para que encuentre los datos de tienda.
Mantén `imagenes/` junto a los JAR del cliente. Los ejecutables no incluyen los datos ni las imágenes.

### Consultas sobre productos

Cada producto del catálogo incluye el botón **Consultar sobre este producto** y el cliente también
tiene un chat general. Las consultas viajan por el socket al panel ADMIN; el servidor construye el
contexto con el inventario vigente y realiza la llamada a Gemini.

Para habilitar las respuestas, coloca la clave en el equipo que ejecuta el panel ADMIN:
pega tu clave en `gemini-api-key.txt`, en la carpeta raíz del proyecto. El archivo está ignorado
por Git, así que la clave no se agrega al repositorio. También puedes configurar la variable de
entorno `GEMINI_API_KEY` en PowerShell:

```powershell
$env:GEMINI_API_KEY = "TU_CLAVE_DE_GEMINI"
javac -encoding UTF-8 -d bin src\tienda\*.java
java -cp bin tienda.VentanaAdmin
```

La variable de entorno tiene prioridad sobre el archivo local. Configúrala en el equipo ADMIN
y ejecuta los comandos desde la carpeta raíz del proyecto. Revoca y reemplaza cualquier clave
que ya se haya expuesto.

También puedes compilar manualmente y ejecutar desde `bin`:

```powershell
javac -encoding UTF-8 -d bin src\tienda\*.java
java -cp bin tienda.VentanaUsuario
java -cp bin tienda.VentanaAdmin
```

En VS Code puedes seleccionar **Tienda - Cliente** o **Tienda - Administrador** en las configuraciones de ejecución.

### Sincronización de catálogo, promociones y pedidos

El panel ADMIN inicia un servidor TCP en el puerto `25565` que puede atender a varios clientes.
Al iniciar el cliente aparece una ventana para ingresar la IPv4 del equipo ADMIN. ADMIN es el
servidor y no necesita ingresar su propia IP; cada cliente debe indicar la IP del equipo ADMIN.
En la misma red local se usa normalmente la IP local de ADMIN (por ejemplo, `192.168.1.1`).
El cliente recuerda la última IP con conexión exitosa y permite volver a abrir la ventana con
**Conectar con ADMIN**.
El ADMIN publica altas, cambios y eliminaciones del catálogo, y el cliente recibe actualizaciones
de catálogo, ofertas, cupones y tarifas mientras permanece conectado.
El ADMIN valida y registra cada pedido con el stock y el cupón vigentes, y luego sincroniza el
stock. Los clientes pueden consultar sus pedidos y reciben los cambios de estado por socket.
Para conectar desde otra red, configura el acceso al puerto TCP `25565` en el router/firewall de
ADMIN o usa una VPN; en ese caso el cliente necesita la dirección accesible de ADMIN. En todos los
casos, permite el puerto TCP `25565` en el firewall del equipo ADMIN.
