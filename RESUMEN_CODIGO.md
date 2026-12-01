# Resumen del codigo de MiTiendita

Este documento describe la responsabilidad de cada clase Java. Las lineas indicadas
pueden cambiar ligeramente al seguir editando el proyecto.

## Interfaces principales

- [VentanaUsuario.java](src/tienda/VentanaUsuario.java)
  - 149-218: inicio de sesion y autenticacion.
  - 219-261: registro y filtro de RUT.
  - 262-413: catalogo, busqueda y barra principal.
  - 414-470: datos de la cuenta.
  - 506-643: chat general de Gemini.
  - 644-842: tarjetas del catalogo y consultas por producto.
  - 911-1239: vista y panel del carrito.
  - 1294-1387: confirmacion y envio del pedido a ADMIN.
  - 1388-1459: stock, descuentos, envio, IVA y total.
  - 1460-1548: region, plazo y fecha estimada.
  - 1549-1605: lista de deseos.
  - 1606-1714: pedidos del cliente y comprobante.
  - 1750-2019: socket, Gemini, pedidos e intereses.
  - 2022-2044: validacion de IP y ejecucion.

- [VentanaAdmin.java](src/tienda/VentanaAdmin.java)
  - 64-468: constructor y navegacion.
  - 469-517: imagenes de productos.
  - 518-635: ventas y estados de pedidos.
  - 636-768: cupones y ofertas.
  - 769-844: tarifas y envio gratis.
  - 921-1007: CRUD de productos.
  - 1008-1178: refresco visual del inventario.
  - 1219-1225: inicio de la aplicacion.

## Comunicacion y asistente IA

- [ServidorTiendaSocket.java](src/tienda/ServidorTiendaSocket.java):
  servidor TCP; publicaciones, consultas Gemini, pedidos, estado, reposicion y bajas de precio.
- [ClienteTiendaSocket.java](src/tienda/ClienteTiendaSocket.java):
  conexion del cliente, codificacion de mensajes y callbacks de eventos.
- [GeminiAPIClient.java](src/tienda/GeminiAPIClient.java):
  llamada HTTP directa a Gemini y procesamiento JSON sin SDK externo.

## Inventario y carrito

- [Inventario.java](src/tienda/Inventario.java):
  productos, stock, filtros, ordenamiento y persistencia CSV.
- [Producto.java](src/tienda/Producto.java): datos de un producto.
- [Carrito.java](src/tienda/Carrito.java):
  reservas locales, unidades, cupones, descuentos, envio, IVA y totales.
- [Temporizador.java](src/tienda/Temporizador.java):
  cuenta regresiva y expiracion del carrito.

## Despacho y promociones

- [Despacho.java](src/tienda/Despacho.java): modalidad y fecha estimada.
- [Direccion.java](src/tienda/Direccion.java): datos del receptor.
- [TarifaEnvio.java](src/tienda/TarifaEnvio.java): costo y dias por region.
- [GestorEnvios.java](src/tienda/GestorEnvios.java): persistencia de tarifas.
- [Cupon.java](src/tienda/Cupon.java): regla y vigencia de un cupon.
- [GestorCupones.java](src/tienda/GestorCupones.java): CRUD y uso de cupones.
- [Oferta.java](src/tienda/Oferta.java): oferta temporal por producto o categoria.
- [GestorOfertas.java](src/tienda/GestorOfertas.java): persistencia y vigencia de ofertas.

## Usuarios, pedidos y deseos

- [Cuenta.java](src/tienda/Cuenta.java): datos base de una cuenta.
- [Usuario.java](src/tienda/Usuario.java): carrito y lista de deseos.
- [GestorUsuarios.java](src/tienda/GestorUsuarios.java): registro y autenticacion.
- [Venta.java](src/tienda/Venta.java): datos persistidos de una compra.
- [GestorVentas.java](src/tienda/GestorVentas.java): tickets, historial, estados y cancelacion.
- [EstadoPedido.java](src/tienda/EstadoPedido.java): estados y reglas de transicion.
- [GestorIntereses.java](src/tienda/GestorIntereses.java):
  deseos, suscripciones, conteos y persistencia de intereses.
