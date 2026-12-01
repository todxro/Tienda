package tienda;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Índice: 18-36 interfaz de eventos; 38-99 conexión; 101-149 pedidos/identificación;
// 151-224 lectura y traducción de mensajes; 225-310 protocolo y cierre.
public final class ClienteTiendaSocket implements AutoCloseable {
    public interface Escucha {
        void alConectar();
        void alActualizarProducto(Producto producto);
        void alEliminarProducto(String idProducto);
        void alDesconectar(IOException error);
        default void alRespuestaIA(String idConsulta, String respuesta) {}
        default void alErrorIA(String idConsulta, String error) {}
        default void alActualizarOfertas(List<Oferta> ofertas) {}
        default void alActualizarCupones(List<Cupon> cupones) {}
        default void alActualizarEnvios(List<TarifaEnvio> tarifas, double montoMinimoGratis) {}
        default void alPedidoRegistrado(String idSolicitud, String[] comprobante) {}
        default void alErrorPedido(String idSolicitud, String error) {}
        default void alPedidoCliente(String[] pedido) {}
        default void alPedidosClienteCargados() {}
        default void alEstadoPedido(String ticket, String estado) {}
        default void alReposicion(String idProducto, String nombreProducto, int stock) {}
        default void alBajaDePrecio(String idProducto, String nombreProducto,
                                    double precioAnterior, double precioNuevo) {}
    }

    private final Escucha escucha;
    private volatile boolean cerrado;
    private Socket socket;
    private PrintWriter salida;
    private volatile boolean conectado;
    private final List<Oferta> ofertasRecibidas = new ArrayList<>();
    private final List<Cupon> cuponesRecibidos = new ArrayList<>();
    private final List<TarifaEnvio> tarifasRecibidas = new ArrayList<>();
    private double montoMinimoGratisRecibido;

    public ClienteTiendaSocket(Escucha escucha) {
        if (escucha == null) {
            throw new IllegalArgumentException("La escucha es obligatoria.");
        }
        this.escucha = escucha;
    }

    public synchronized void conectar(String host, int puerto) throws IOException {
        if (host == null || host.trim().isEmpty()) {
            throw new IllegalArgumentException("La IP o nombre del servidor es obligatorio.");
        }
        if (puerto < 1 || puerto > 65535) {
            throw new IllegalArgumentException("El puerto debe estar entre 1 y 65535.");
        }

        Socket nuevaConexion = new Socket();
        nuevaConexion.connect(new InetSocketAddress(host.trim(), puerto), 5000);
        socket = nuevaConexion;
        salida = new PrintWriter(new OutputStreamWriter(
                nuevaConexion.getOutputStream(), StandardCharsets.UTF_8), true);
        salida.println("SUBSCRIBE");
        if (salida.checkError()) {
            close();
            throw new IOException("No se pudo solicitar el catálogo al servidor.");
        }

        Thread hiloLectura = new Thread(this::escuchar, "tienda-socket-lector");
        hiloLectura.setDaemon(true);
        hiloLectura.start();
    }

    public synchronized String consultarGemini(String pregunta, String historial,
                                               String idProductoEnfocado) throws IOException {
        if (cerrado || salida == null) {
            throw new IOException("No hay conexión con el servidor ADMIN.");
        }
        if (pregunta == null || pregunta.trim().isEmpty()) {
            throw new IOException("Escribe una pregunta para el asistente.");
        }

        String idConsulta = UUID.randomUUID().toString();
        String producto = idProductoEnfocado == null ? "" : idProductoEnfocado;
        String conversacion = historial == null ? "" : historial;
        salida.println("AI_ASK|" + codificar(idConsulta) + "|" + codificar(producto) + "|"
                + codificar(conversacion) + "|" + codificar(pregunta.trim()));
        if (salida.checkError()) {
            throw new IOException("No se pudo enviar la consulta al servidor ADMIN.");
        }
        return idConsulta;
    }

    public boolean estaConectado() {
        return conectado && !cerrado;
    }

    public synchronized String registrarPedido(String nombre, String rut, String correo,
                                               Map<String, Integer> productos, String cupon,
                                               String modalidad, String nombreReceptor, String calle,
                                               String comuna, String region) throws IOException {
        if (!estaConectado() || salida == null) {
            throw new IOException("No hay conexión con el servidor ADMIN para registrar el pedido.");
        }
        StringBuilder items = new StringBuilder();
        for (Map.Entry<String, Integer> producto : productos.entrySet()) {
            if (items.length() > 0) {
                items.append(';');
            }
            items.append(producto.getKey()).append(':').append(producto.getValue());
        }
        String idSolicitud = UUID.randomUUID().toString();
        String[] campos = { idSolicitud, nombre, rut, correo, items.toString(), cupon, modalidad,
                nombreReceptor, calle, comuna, region };
        StringBuilder mensaje = new StringBuilder("ORDER");
        for (String campo : campos) {
            mensaje.append('|').append(codificar(campo == null ? "" : campo));
        }
        salida.println(mensaje);
        if (salida.checkError()) {
            throw new IOException("No se pudo enviar el pedido al servidor ADMIN.");
        }
        return idSolicitud;
    }

    public synchronized void solicitarPedidos(String correo) throws IOException {
        if (!estaConectado() || salida == null) {
            throw new IOException("No hay conexión con el servidor ADMIN.");
        }
        salida.println("MY_ORDERS|" + codificar(correo == null ? "" : correo));
        if (salida.checkError()) {
            throw new IOException("No se pudieron solicitar los pedidos al servidor ADMIN.");
        }
    }

    public synchronized void identificarUsuario(String correo) throws IOException {
        if (!estaConectado() || salida == null) {
            return;
        }
        salida.println("IDENTIFY|" + codificar(correo == null ? "" : correo));
        if (salida.checkError()) {
            throw new IOException("No se pudo identificar al usuario con el servidor ADMIN.");
        }
    }

    private void escuchar() {
        try (BufferedReader entrada = new BufferedReader(new InputStreamReader(
                socket.getInputStream(), StandardCharsets.UTF_8))) {
            String mensaje;
            while ((mensaje = entrada.readLine()) != null) {
                procesarMensaje(mensaje);
            }
            if (!cerrado) {
                throw new IOException("El servidor cerró la conexión.");
            }
        } catch (IOException | IllegalArgumentException ex) {
            if (!cerrado) {
                escucha.alDesconectar(ex instanceof IOException
                        ? (IOException) ex : new IOException("El servidor envió datos no válidos.", ex));
            }
        }
    }

    private void procesarMensaje(String mensaje) throws IOException {
        if ("READY".equals(mensaje)) {
            conectado = true;
            escucha.alConectar();
            return;
        }

        String[] campos = mensaje.split("\\|", -1);
        if ("OFFERS_BEGIN".equals(mensaje)) {
            ofertasRecibidas.clear();
            return;
        }
        if (campos.length == 2 && "OFFER".equals(campos[0])) {
            ofertasRecibidas.add(Oferta.desdeCSV(decodificar(campos[1])));
            return;
        }
        if ("OFFERS_END".equals(mensaje)) {
            escucha.alActualizarOfertas(new ArrayList<>(ofertasRecibidas));
            return;
        }
        if ("COUPONS_BEGIN".equals(mensaje)) {
            cuponesRecibidos.clear();
            return;
        }
        if (campos.length == 2 && "COUPON".equals(campos[0])) {
            cuponesRecibidos.add(cuponDesdeCSV(decodificar(campos[1])));
            return;
        }
        if ("COUPONS_END".equals(mensaje)) {
            escucha.alActualizarCupones(new ArrayList<>(cuponesRecibidos));
            return;
        }
        if (campos.length == 2 && "SHIPPING_BEGIN".equals(campos[0])) {
            tarifasRecibidas.clear();
            montoMinimoGratisRecibido = Double.parseDouble(campos[1]);
            return;
        }
        if (campos.length == 4 && "TARIFF".equals(campos[0])) {
            tarifasRecibidas.add(new TarifaEnvio(decodificar(campos[1]),
                    Double.parseDouble(campos[2]), Integer.parseInt(campos[3])));
            return;
        }
        if ("SHIPPING_END".equals(mensaje)) {
            escucha.alActualizarEnvios(new ArrayList<>(tarifasRecibidas), montoMinimoGratisRecibido);
            return;
        }
        if (campos.length == 12 && "ORDER_OK".equals(campos[0])) {
            String[] comprobante = new String[10];
            for (int i = 0; i < comprobante.length; i++) {
                comprobante[i] = decodificar(campos[i + 2]);
            }
            escucha.alPedidoRegistrado(decodificar(campos[1]), comprobante);
            return;
        }
        if (campos.length == 3 && "ORDER_ERROR".equals(campos[0])) {
            escucha.alErrorPedido(decodificar(campos[1]), decodificar(campos[2]));
            return;
        }
        if (campos.length == 6 && "MY_ORDER".equals(campos[0])) {
            String[] pedido = new String[5];
            for (int i = 0; i < pedido.length; i++) {
                pedido[i] = decodificar(campos[i + 1]);
            }
            escucha.alPedidoCliente(pedido);
            return;
        }
        if ("MY_ORDERS_DONE".equals(mensaje)) {
            escucha.alPedidosClienteCargados();
            return;
        }
        if (campos.length == 3 && "ORDER_STATUS".equals(campos[0])) {
            escucha.alEstadoPedido(decodificar(campos[1]), decodificar(campos[2]));
            return;
        }
        if (campos.length == 4 && "RESTOCK".equals(campos[0])) {
            escucha.alReposicion(decodificar(campos[1]), decodificar(campos[2]),
                    Integer.parseInt(campos[3]));
            return;
        }
        if (campos.length == 5 && "PRICE_DROP".equals(campos[0])) {
            escucha.alBajaDePrecio(decodificar(campos[1]), decodificar(campos[2]),
                    Double.parseDouble(campos[3]), Double.parseDouble(campos[4]));
            return;
        }
        if (campos.length == 3 && "AI_RESPONSE".equals(campos[0])) {
            escucha.alRespuestaIA(decodificar(campos[1]), decodificar(campos[2]));
            return;
        }
        if (campos.length == 3 && "AI_ERROR".equals(campos[0])) {
            escucha.alErrorIA(decodificar(campos[1]), decodificar(campos[2]));
            return;
        }
        if (campos.length == 2 && "DELETE".equals(campos[0])) {
            escucha.alEliminarProducto(decodificar(campos[1]));
            return;
        }
        if (campos.length == 6 && "PRODUCT".equals(campos[0])) {
            double precio = Double.parseDouble(campos[3]);
            int stock = Integer.parseInt(campos[4]);
            if (!Double.isFinite(precio) || precio < 0 || stock < 0) {
                throw new IOException("El servidor envió datos de producto no válidos.");
            }
            escucha.alActualizarProducto(new Producto(
                    decodificar(campos[1]),
                    decodificar(campos[2]),
                    precio,
                    stock,
                    decodificar(campos[5])));
            return;
        }
        if (campos.length >= 1 && "ERROR".equals(campos[0])) {
            throw new IOException(campos.length > 1 ? campos[1] : "Error informado por el servidor.");
        }
        throw new IOException("El servidor envió un mensaje no reconocido.");
    }

    private Cupon cuponDesdeCSV(String linea) {
        String[] campos = linea.split(",", -1);
        if (campos.length != 6) {
            throw new IllegalArgumentException("El servidor envió un cupón no válido.");
        }
        return new Cupon(campos[0], campos[1], Double.parseDouble(campos[2]),
                java.time.LocalDate.parse(campos[3]), Integer.parseInt(campos[4]),
                Integer.parseInt(campos[5]));
    }

    private static String decodificar(String valor) {
        return new String(Base64.getUrlDecoder().decode(valor), StandardCharsets.UTF_8);
    }

    private static String codificar(String valor) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(valor.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public synchronized void close() {
        cerrado = true;
        conectado = false;
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ex) {
                System.err.println("No se pudo cerrar la conexión: " + ex.getMessage());
            }
        }
    }
}
