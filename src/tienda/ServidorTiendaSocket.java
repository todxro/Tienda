package tienda;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// Índice: 21-68 servidor; 73-160 publicaciones/notificaciones; 162-282 conexiones y snapshot;
// 284-352 consultas IA; 353-487 registro de pedidos; 489-557 solicitudes de pedidos;
// 559-643 identificación y utilidades; 645-663 cierre del servidor.
public final class ServidorTiendaSocket implements AutoCloseable {
    public static final int PUERTO_PREDETERMINADO = 25565;
    private static final double TASA_IVA = 0.19;

    private final Inventario inventario;
    private final int puerto;
    private final Set<ClientSession> clientes = ConcurrentHashMap.newKeySet();
    private final Map<String, Set<ClientSession>> clientesPorCorreo = new ConcurrentHashMap<>();
    private final Map<String, Set<ClientSession>> clientesPorTicket = new ConcurrentHashMap<>();
    private final Object bloqueoPedidos = new Object();
    private final Set<String> idsPublicados = ConcurrentHashMap.newKeySet();
    private volatile boolean activo;
    private ServerSocket servidor;

    public ServidorTiendaSocket(Inventario inventario) {
        this(inventario, PUERTO_PREDETERMINADO);
    }

    public ServidorTiendaSocket(Inventario inventario, int puerto) {
        if (inventario == null) {
            throw new IllegalArgumentException("El inventario es obligatorio.");
        }
        if (puerto < 1 || puerto > 65535) {
            throw new IllegalArgumentException("El puerto debe estar entre 1 y 65535.");
        }
        this.inventario = inventario;
        this.puerto = puerto;
    }

    public synchronized void iniciar() throws IOException {
        if (activo) {
            return;
        }
        ServerSocket nuevoServidor = new ServerSocket();
        nuevoServidor.setReuseAddress(true);
        nuevoServidor.bind(new InetSocketAddress(puerto));
        servidor = nuevoServidor;
        activo = true;
        actualizarIdsPublicados();
        Thread hiloAceptacion = new Thread(this::aceptarClientes, "tienda-socket-servidor");
        hiloAceptacion.setDaemon(true);
        hiloAceptacion.start();
    }

    public boolean estaActivo() {
        return activo;
    }

    public int getPuerto() {
        return puerto;
    }

    public void publicarInventario() {
        if (!activo) {
            return;
        }
        synchronized (bloqueoPedidos) {
            List<Producto> productos = new ArrayList<>(inventario.getListaProductos());
            Set<String> idsActuales = ConcurrentHashMap.newKeySet();
            for (Producto producto : productos) {
                idsActuales.add(producto.getId());
            }
            for (ClientSession cliente : clientes) {
                enviarInventario(cliente, productos, idsActuales);
            }
            idsPublicados.clear();
            idsPublicados.addAll(idsActuales);
        }
    }

    public void publicarPromociones() {
        if (!activo) {
            return;
        }
        for (ClientSession cliente : clientes) {
            enviarPromociones(cliente);
        }
    }

    public void notificarEstadoPedido(String ticket, String fecha, EstadoPedido estado) {
        if (!activo || estado == null) {
            return;
        }
        try {
            String correo = new GestorVentas().obtenerCorreoCliente(ticket, fecha);
            Set<ClientSession> destinatarios = ConcurrentHashMap.newKeySet();
            Set<ClientSession> porCorreo = correo.isBlank()
                    ? null : clientesPorCorreo.get(normalizarCorreo(correo));
            if (porCorreo != null) {
                destinatarios.addAll(porCorreo);
            }
            Set<ClientSession> porTicket = clientesPorTicket.get(ticket);
            if (porTicket != null) {
                destinatarios.addAll(porTicket);
            }
            String mensaje = "ORDER_STATUS|" + codificar(ticket) + "|" + codificar(estado.getTexto());
            for (ClientSession cliente : destinatarios) {
                cliente.enviar(mensaje);
            }
        } catch (IOException ex) {
            System.err.println("No se pudo notificar el estado del pedido " + ticket + ": " + ex.getMessage());
        }
    }

    public void notificarReposicion(String idProducto, String nombreProducto,
                                    int stockAnterior, int stockNuevo) {
        if (!activo || stockNuevo <= stockAnterior) {
            return;
        }
        for (String correo : GestorIntereses.obtenerCorreosSuscritos(idProducto)) {
            Set<ClientSession> destinatarios = clientesPorCorreo.get(normalizarCorreo(correo));
            if (destinatarios == null) {
                continue;
            }
            String mensaje = "RESTOCK|" + codificar(idProducto) + "|"
                    + codificar(nombreProducto) + "|" + stockNuevo;
            for (ClientSession cliente : destinatarios) {
                cliente.enviar(mensaje);
            }
            GestorIntereses.eliminarSuscripcion(correo, idProducto);
        }
    }

    public void notificarBajaDePrecio(String idProducto, String nombreProducto,
                                      double precioAnterior, double precioNuevo) {
        if (!activo || precioNuevo >= precioAnterior) {
            return;
        }
        for (String correo : GestorIntereses.obtenerCorreosConDeseo(idProducto)) {
            Set<ClientSession> destinatarios = clientesPorCorreo.get(normalizarCorreo(correo));
            if (destinatarios == null) {
                continue;
            }
            String mensaje = "PRICE_DROP|" + codificar(idProducto) + "|"
                    + codificar(nombreProducto) + "|" + precioAnterior + "|" + precioNuevo;
            for (ClientSession cliente : destinatarios) {
                cliente.enviar(mensaje);
            }
        }
    }

    private void actualizarIdsPublicados() {
        idsPublicados.clear();
        for (Producto producto : inventario.getListaProductos()) {
            idsPublicados.add(producto.getId());
        }
    }

    private void aceptarClientes() {
        while (activo) {
            try {
                Socket socket = servidor.accept();
                Thread hiloCliente = new Thread(() -> atenderCliente(socket),
                        "tienda-socket-cliente-" + socket.getRemoteSocketAddress());
                hiloCliente.setDaemon(true);
                hiloCliente.start();
            } catch (IOException ex) {
                if (activo) {
                    System.err.println("No se pudo aceptar una conexión: " + ex.getMessage());
                }
            }
        }
    }

    private void atenderCliente(Socket socket) {
        ClientSession cliente = null;
        try {
            cliente = new ClientSession(socket);
            clientes.add(cliente);
            try (BufferedReader entrada = new BufferedReader(new InputStreamReader(
                    socket.getInputStream(), StandardCharsets.UTF_8))) {
                String mensaje;
                while (activo && (mensaje = entrada.readLine()) != null) {
                    procesarMensaje(mensaje, cliente);
                }
            }
        } catch (IOException ex) {
            if (activo) {
                System.err.println("Conexión de cliente cerrada: " + ex.getMessage());
            }
        } finally {
            if (cliente != null) {
                quitarCliente(cliente);
            } else {
                try {
                    socket.close();
                } catch (IOException ex) {
                    System.err.println("No se pudo cerrar el socket: " + ex.getMessage());
                }
            }
        }
    }

    private void procesarMensaje(String mensaje, ClientSession cliente) {
        if ("SUBSCRIBE".equals(mensaje)) {
            enviarSnapshot(cliente);
            return;
        }
        if (mensaje.startsWith("AI_ASK|")) {
            procesarConsultaIA(mensaje, cliente);
            return;
        }
        if (mensaje.startsWith("ORDER|")) {
            procesarPedido(mensaje, cliente);
            return;
        }
        if (mensaje.startsWith("MY_ORDERS|")) {
            procesarSolicitudPedidos(mensaje, cliente);
            return;
        }
        if (mensaje.startsWith("IDENTIFY|")) {
            procesarIdentificacion(mensaje, cliente);
            return;
        }
        cliente.enviar("ERROR|Comando no reconocido");
    }

    private void procesarIdentificacion(String mensaje, ClientSession cliente) {
        String[] campos = mensaje.split("\\|", -1);
        if (campos.length != 2) {
            cliente.enviar("ERROR|La identificación del usuario no es válida.");
            return;
        }
        String correo = decodificarSeguro(campos[1]).trim();
        if (correo.isBlank()) {
            if (cliente.correo != null && !cliente.correo.isBlank()) {
                Set<ClientSession> anteriores = clientesPorCorreo.get(normalizarCorreo(cliente.correo));
                if (anteriores != null) {
                    anteriores.remove(cliente);
                    if (anteriores.isEmpty()) {
                        clientesPorCorreo.remove(normalizarCorreo(cliente.correo), anteriores);
                    }
                }
            }
            cliente.correo = "";
            return;
        }
        if (cliente.correo != null && !cliente.correo.isBlank()
                && !normalizarCorreo(cliente.correo).equals(normalizarCorreo(correo))) {
            Set<ClientSession> anteriores = clientesPorCorreo.get(normalizarCorreo(cliente.correo));
            if (anteriores != null) {
                anteriores.remove(cliente);
                if (anteriores.isEmpty()) {
                    clientesPorCorreo.remove(normalizarCorreo(cliente.correo), anteriores);
                }
            }
        }
        cliente.correo = correo;
        registrarCorreo(cliente, correo);
    }

    private void enviarSnapshot(ClientSession cliente) {
        List<Producto> productos = new ArrayList<>(inventario.getListaProductos());
        Set<String> idsActuales = ConcurrentHashMap.newKeySet();
        for (Producto producto : productos) {
            idsActuales.add(producto.getId());
        }
        enviarInventario(cliente, productos, idsActuales);
        enviarPromociones(cliente);
        cliente.enviar("READY");
    }

    private void enviarInventario(ClientSession cliente, List<Producto> productos, Set<String> idsActuales) {
        for (Producto producto : productos) {
            cliente.enviar(mensajeProducto(producto));
        }
        for (String idAnterior : idsPublicados) {
            if (!idsActuales.contains(idAnterior)) {
                cliente.enviar("DELETE|" + codificar(idAnterior));
            }
        }
    }

    private void enviarPromociones(ClientSession cliente) {
        try {
            GestorOfertas gestorOfertas = new GestorOfertas();
            cliente.enviar("OFFERS_BEGIN");
            for (Oferta oferta : gestorOfertas.getOfertas()) {
                cliente.enviar("OFFER|" + codificar(oferta.toCSV()));
            }
            cliente.enviar("OFFERS_END");

            GestorCupones gestorCupones = new GestorCupones();
            cliente.enviar("COUPONS_BEGIN");
            for (Cupon cupon : gestorCupones.getCupones()) {
                cliente.enviar("COUPON|" + codificar(cupon.toCSV()));
            }
            cliente.enviar("COUPONS_END");

            GestorEnvios gestorEnvios = new GestorEnvios();
            cliente.enviar("SHIPPING_BEGIN|" + gestorEnvios.getMontoMinimoGratis());
            for (TarifaEnvio tarifa : gestorEnvios.getTarifas()) {
                cliente.enviar("TARIFF|" + codificar(tarifa.getRegion()) + "|"
                        + tarifa.getCosto() + "|" + tarifa.getDiasHabiles());
            }
            cliente.enviar("SHIPPING_END");
        } catch (IOException ex) {
            cliente.enviar("ERROR|No se pudo cargar la configuración de promociones o despacho.");
            System.err.println("No se pudo sincronizar la configuración: " + ex.getMessage());
        }
    }

    private void procesarConsultaIA(String mensaje, ClientSession cliente) {
        String[] campos = mensaje.split("\\|", -1);
        String idConsulta = campos.length > 1 ? decodificarSeguro(campos[1]) : "";
        if (campos.length != 5) {
            cliente.enviar("AI_ERROR|" + codificar(idConsulta) + "|"
                    + codificar("La solicitud del asistente no tiene un formato válido."));
            return;
        }

        String idProducto;
        String historial;
        String pregunta;
        try {
            idProducto = decodificar(campos[2]);
            historial = decodificar(campos[3]);
            pregunta = decodificar(campos[4]);
        } catch (IllegalArgumentException ex) {
            cliente.enviar("AI_ERROR|" + codificar(idConsulta) + "|"
                    + codificar("La solicitud del asistente contiene datos no válidos."));
            return;
        }

        Thread consulta = new Thread(() -> {
            try {
                String prompt = construirPromptIA(idProducto, historial, pregunta);
                cliente.enviar("AI_RESPONSE|" + codificar(idConsulta) + "|"
                        + codificar(GeminiAPIClient.responder(prompt)));
            } catch (IOException ex) {
                cliente.enviar("AI_ERROR|" + codificar(idConsulta) + "|"
                        + codificar(traducirErrorGemini(ex)));
            }
        }, "tienda-gemini-" + idConsulta);
        consulta.setDaemon(true);
        consulta.start();
    }

    private String construirPromptIA(String idProducto, String historial, String pregunta) throws IOException {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Eres el asistente de la tienda \"MiTiendita Pokémon\".\n");
        prompt.append("Responde únicamente con información presente en el catálogo vigente.\n");
        prompt.append("No inventes productos, precios, categorías ni stock. ");
        prompt.append("Si el producto no existe, indícalo y recomienda alternativas reales del catálogo.\n");
        prompt.append("Marca claramente que tus respuestas son generadas por inteligencia artificial.\n");
        GestorOfertas ofertas = new GestorOfertas();
        prompt.append("Catálogo vigente:\n");
        for (Producto producto : new ArrayList<>(inventario.getListaProductos())) {
            double precio = ofertas.obtenerPrecio(producto);
            prompt.append("- ").append(producto.getNombre())
                    .append(" | categoría: ").append(producto.getCategoria())
                    .append(" | precio: $").append(Math.round(precio))
                    .append(" | stock disponible: ").append(producto.getStock())
                    .append(" | descripción: producto de la categoría ")
                    .append(producto.getCategoria()).append('\n');
        }
        if (idProducto != null && !idProducto.isBlank()) {
            Producto enfocado = inventario.buscarProducto(idProducto);
            if (enfocado != null) {
                prompt.append("\nProducto seleccionado por el cliente:\n")
                        .append(enfocado.getNombre()).append(" (")
                        .append(enfocado.getCategoria()).append(").\n");
            }
        }
        if (historial != null && !historial.isBlank()) {
            prompt.append("\nHistorial de la conversación:\n").append(historial).append('\n');
        }
        prompt.append("\nPregunta del cliente: ").append(pregunta);
        return prompt.toString();
    }

    private void procesarPedido(String mensaje, ClientSession cliente) {
        String[] campos = mensaje.split("\\|", -1);
        String idSolicitud = campos.length > 1 ? decodificarSeguro(campos[1]) : "";
        if (campos.length != 12) {
            enviarErrorPedido(cliente, idSolicitud, "La solicitud del pedido no tiene un formato válido.");
            return;
        }
        String[] datos = new String[11];
        try {
            for (int i = 0; i < datos.length; i++) {
                datos[i] = decodificar(campos[i + 1]);
            }
        } catch (IllegalArgumentException ex) {
            enviarErrorPedido(cliente, idSolicitud, "La solicitud del pedido contiene datos no válidos.");
            return;
        }

        try {
            String[] comprobante = registrarPedido(datos);
            cliente.correo = datos[3];
            registrarCorreo(cliente, datos[3]);
            registrarTicket(cliente, comprobante[0]);
            StringBuilder respuesta = new StringBuilder("ORDER_OK|").append(codificar(datos[0]));
            for (String campo : comprobante) {
                respuesta.append('|').append(codificar(campo));
            }
            cliente.enviar(respuesta.toString());
            publicarInventario();
            publicarPromociones();
        } catch (IOException | IllegalArgumentException | IllegalStateException ex) {
            enviarErrorPedido(cliente, datos[0], ex.getMessage());
            publicarInventario();
            publicarPromociones();
        }
    }

    private String[] registrarPedido(String[] datos) throws IOException {
        synchronized (bloqueoPedidos) {
            String nombre = datos[1].trim();
            String rut = datos[2].trim();
            String correo = datos[3].trim();
            String textoProductos = datos[4].trim();
            String codigoCupon = datos[5].trim();
            String modalidad = datos[6].trim();
            if (nombre.isEmpty() || textoProductos.isEmpty()) {
                throw new IllegalArgumentException("El nombre del cliente y los productos son obligatorios.");
            }

            Map<String, Integer> cantidades = parsearProductos(textoProductos);
            inventario.recargarDesdeArchivo();
            GestorOfertas gestorOfertas = new GestorOfertas();
            GestorCupones gestorCupones = new GestorCupones();
            Cupon cupon = null;
            if (!codigoCupon.isEmpty()) {
                cupon = gestorCupones.buscar(codigoCupon);
                if (cupon == null) {
                    throw new IllegalStateException("El cupón ya no está disponible.");
                }
                String motivo = cupon.validar();
                if (motivo != null) {
                    throw new IllegalStateException(motivo);
                }
            }

            String direccionFinal = "Retiro en tienda";
            double costoEnvio = 0;
            Despacho despacho = new Despacho();
            if (Despacho.DESPACHO_DOMICILIO.equals(modalidad)) {
                GestorEnvios gestorEnvios = new GestorEnvios();
                String region = datos[10].trim();
                TarifaEnvio tarifa = gestorEnvios.buscarPorRegion(region);
                Direccion direccion = new Direccion(datos[7], datos[8], datos[9], region);
                despacho.configurarDespachoDomicilio(direccion, tarifa, 0, gestorEnvios.getMontoMinimoGratis());
                String error = despacho.validar();
                if (error != null) {
                    throw new IllegalArgumentException(error);
                }
                direccionFinal = despacho.obtenerResumenDireccion().replace(";", ",");
            } else if (!Despacho.RETIRO_TIENDA.equals(modalidad)) {
                throw new IllegalArgumentException("Selecciona una modalidad de entrega válida.");
            }

            double subtotal = 0;
            double descuentoOferta = 0;
            StringBuilder detalle = new StringBuilder();
            for (Map.Entry<String, Integer> item : cantidades.entrySet()) {
                Producto producto = inventario.buscarProducto(item.getKey());
                if (producto == null) {
                    throw new IllegalStateException("El producto " + item.getKey()
                            + " ya no existe en el inventario.");
                }
                if (producto.getStock() < item.getValue()) {
                    throw new IllegalStateException("Stock insuficiente para " + producto.getNombre()
                            + "; disponibles: " + producto.getStock() + ".");
                }
                double precioBase = producto.getPrecio();
                double precioOferta = gestorOfertas.obtenerPrecio(producto);
                subtotal += precioBase * item.getValue();
                descuentoOferta += (precioBase - precioOferta) * item.getValue();
                detalle.append(item.getValue()).append("x ").append(producto.getNombre()).append(" | ");
            }

            double subtotalTrasOfertas = subtotal - descuentoOferta;
            double descuentoCupon = cupon == null ? 0
                    : cupon.calcularDescuento(subtotalTrasOfertas);
            double subtotalNeto = Math.max(0, subtotalTrasOfertas - descuentoCupon);
            if (Despacho.DESPACHO_DOMICILIO.equals(modalidad)) {
                GestorEnvios gestorEnvios = new GestorEnvios();
                TarifaEnvio tarifa = gestorEnvios.buscarPorRegion(datos[10].trim());
                despacho.configurarDespachoDomicilio(
                        new Direccion(datos[7], datos[8], datos[9], datos[10]),
                        tarifa, subtotalNeto, gestorEnvios.getMontoMinimoGratis());
                costoEnvio = despacho.calcularCosto(subtotalNeto);
            }
            double iva = (subtotalNeto + costoEnvio) * TASA_IVA;
            double total = subtotalNeto + costoEnvio + iva;
            if (cupon != null) {
                detalle.append("Cupón ").append(cupon.getCodigo()).append(" | ");
            }

            StringBuilder itemsInventario = new StringBuilder();
            Map<String, Integer> cambiosStock = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> item : cantidades.entrySet()) {
                if (itemsInventario.length() > 0) {
                    itemsInventario.append(';');
                }
                itemsInventario.append(item.getKey()).append(':').append(item.getValue());
                cambiosStock.put(item.getKey(), -item.getValue());
            }

            Venta venta = new Venta("", new java.util.Date(), rut, nombre, correo, detalle.toString(),
                    subtotal, iva, total, cupon == null ? "" : cupon.getCodigo(),
                    descuentoOferta + descuentoCupon, costoEnvio, modalidad, direccionFinal,
                    descuentoOferta, descuentoCupon);
            venta.setItemsInventario(itemsInventario.toString());

            boolean cuponConsumido = false;
            boolean stockDescontado = false;
            GestorVentas gestorVentas = new GestorVentas();
            try {
                if (cupon != null) {
                    gestorCupones.registrarUso(cupon.getCodigo());
                    cuponConsumido = true;
                }
                inventario.ajustarStock(cambiosStock);
                stockDescontado = true;
                String ticket = gestorVentas.guardarVenta(venta);
                String estimacion = despacho.obtenerFechaEstimadaTexto();
                return new String[] { ticket, String.valueOf(subtotal), String.valueOf(descuentoOferta),
                        String.valueOf(descuentoCupon), String.valueOf(costoEnvio), String.valueOf(iva),
                        String.valueOf(total), modalidad, direccionFinal, estimacion };
            } catch (IOException | IllegalStateException ex) {
                IOException error = ex instanceof IOException
                        ? (IOException) ex : new IOException(ex.getMessage(), ex);
                if (stockDescontado) {
                    try {
                        inventario.ajustarStock(invertir(cambiosStock));
                    } catch (IOException rollback) {
                        error.addSuppressed(rollback);
                        System.err.println("No se pudo revertir el stock tras fallar el registro del pedido: "
                                + rollback.getMessage());
                    }
                }
                if (cuponConsumido) {
                    try {
                        gestorCupones.revertirUso(cupon.getCodigo());
                    } catch (IOException rollback) {
                        error.addSuppressed(rollback);
                        System.err.println("No se pudo revertir el uso del cupón tras fallar el pedido: "
                                + rollback.getMessage());
                    }
                }
                throw error;
            }
        }
    }

    private Map<String, Integer> parsearProductos(String texto) {
        Map<String, Integer> productos = new LinkedHashMap<>();
        for (String item : texto.split(";")) {
            String[] partes = item.split(":", -1);
            if (partes.length != 2 || partes[0].isBlank()) {
                throw new IllegalArgumentException("El detalle de productos del pedido no es válido.");
            }
            int cantidad;
            try {
                cantidad = Integer.parseInt(partes[1]);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("La cantidad de productos del pedido no es válida.");
            }
            if (cantidad <= 0 || productos.putIfAbsent(partes[0], cantidad) != null) {
                throw new IllegalArgumentException("El detalle de productos del pedido está duplicado o no es válido.");
            }
        }
        if (productos.isEmpty()) {
            throw new IllegalArgumentException("El pedido debe incluir al menos un producto.");
        }
        return productos;
    }

    private Map<String, Integer> invertir(Map<String, Integer> cambios) {
        Map<String, Integer> inversos = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> cambio : cambios.entrySet()) {
            inversos.put(cambio.getKey(), -cambio.getValue());
        }
        return inversos;
    }

    private void enviarErrorPedido(ClientSession cliente, String idSolicitud, String error) {
        cliente.enviar("ORDER_ERROR|" + codificar(idSolicitud) + "|" + codificar(
                error == null || error.isBlank() ? "No se pudo registrar el pedido." : error));
    }

    private void procesarSolicitudPedidos(String mensaje, ClientSession cliente) {
        String correo;
        try {
            String[] campos = mensaje.split("\\|", -1);
            if (campos.length != 2) {
                throw new IllegalArgumentException();
            }
            correo = decodificar(campos[1]).trim();
        } catch (IllegalArgumentException ex) {
            cliente.enviar("ERROR|La solicitud de pedidos no es válida.");
            return;
        }
        if (correo.isEmpty()) {
            cliente.enviar("ERROR|Inicia sesión para consultar tus pedidos.");
            return;
        }
        cliente.correo = correo;
        registrarCorreo(cliente, correo);
        for (String[] pedido : new GestorVentas().obtenerHistorialCliente(correo)) {
            registrarTicket(cliente, pedido[0]);
            StringBuilder fila = new StringBuilder("MY_ORDER");
            for (String campo : pedido) {
                fila.append('|').append(codificar(campo));
            }
            cliente.enviar(fila.toString());
        }
        cliente.enviar("MY_ORDERS_DONE");
    }

    private void registrarCorreo(ClientSession cliente, String correo) {
        if (correo == null || correo.isBlank()) {
            return;
        }
        clientesPorCorreo.computeIfAbsent(normalizarCorreo(correo),
                clave -> ConcurrentHashMap.newKeySet()).add(cliente);
    }

    private void registrarTicket(ClientSession cliente, String ticket) {
        if (ticket != null && !ticket.isBlank()) {
            clientesPorTicket.computeIfAbsent(ticket, clave -> ConcurrentHashMap.newKeySet()).add(cliente);
        }
    }

    private void quitarCliente(ClientSession cliente) {
        clientes.remove(cliente);
        if (cliente.correo != null && !cliente.correo.isBlank()) {
            Set<ClientSession> grupo = clientesPorCorreo.get(normalizarCorreo(cliente.correo));
            if (grupo != null) {
                grupo.remove(cliente);
                if (grupo.isEmpty()) {
                    clientesPorCorreo.remove(normalizarCorreo(cliente.correo), grupo);
                }
            }
        }
        for (Map.Entry<String, Set<ClientSession>> entry : clientesPorTicket.entrySet()) {
            Set<ClientSession> sesionesPedido = entry.getValue();
            sesionesPedido.remove(cliente);
            if (sesionesPedido.isEmpty()) {
                clientesPorTicket.remove(entry.getKey(), sesionesPedido);
            }
        }
        cliente.close();
    }

    private String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private static String traducirErrorGemini(IOException ex) {
        String mensaje = ex.getMessage() == null ? "" : ex.getMessage();
        String inferior = mensaje.toLowerCase(java.util.Locale.ROOT);
        if (inferior.contains("api key") || inferior.contains("clave") || inferior.contains("401")
                || inferior.contains("403")) {
            return "La clave de Gemini no es válida o no está autorizada.";
        }
        if (inferior.contains("429") || inferior.contains("límite") || inferior.contains("limite")
                || inferior.contains("quota") || inferior.contains("rate")) {
            return "Gemini excedió el límite de solicitudes. Intenta nuevamente más tarde.";
        }
        if (inferior.contains("tardó") || inferior.contains("timeout") || inferior.contains("tiempo")) {
            return "Gemini agotó el tiempo de espera.";
        }
        if (inferior.contains("conexión") || inferior.contains("conexion")
                || inferior.contains("connect")) {
            return "No hay conexión con el servicio de Gemini.";
        }
        return "No se pudo completar la consulta: " + mensaje;
    }

    private static String mensajeProducto(Producto producto) {
        return "PRODUCT|" + codificar(producto.getId()) + "|" + codificar(producto.getNombre())
                + "|" + producto.getPrecio() + "|" + producto.getStock()
                + "|" + codificar(producto.getCategoria());
    }

    private static String codificar(String valor) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(valor.getBytes(StandardCharsets.UTF_8));
    }

    private static String decodificar(String valor) {
        return new String(Base64.getUrlDecoder().decode(valor), StandardCharsets.UTF_8);
    }

    private static String decodificarSeguro(String valor) {
        try {
            return decodificar(valor);
        } catch (IllegalArgumentException ex) {
            return "";
        }
    }

    @Override
    public synchronized void close() {
        activo = false;
        if (servidor != null) {
            try {
                servidor.close();
            } catch (IOException ex) {
                System.err.println("No se pudo cerrar el servidor: " + ex.getMessage());
            }
        }
        for (ClientSession cliente : new ArrayList<>(clientes)) {
            quitarCliente(cliente);
        }
    }

    private final class ClientSession {
        private final Socket socket;
        private final PrintWriter salida;
        private volatile String correo = "";

        private ClientSession(Socket socket) throws IOException {
            this.socket = socket;
            this.salida = new PrintWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8), true);
        }

        private synchronized void enviar(String mensaje) {
            if (socket.isClosed()) {
                return;
            }
            salida.println(mensaje);
            if (salida.checkError()) {
                quitarCliente(this);
            }
        }

        private void close() {
            try {
                socket.close();
            } catch (IOException ex) {
                System.err.println("No se pudo cerrar la conexión: " + ex.getMessage());
            }
        }
    }
}
