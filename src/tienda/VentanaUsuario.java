package tienda;

import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.text.NumberFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/*
 * ÍNDICE DE VentanaUsuario
 * - Líneas 171-240: inicio de sesión y autenticación.
 * - Líneas 241-283: registro de usuarios y filtro de RUT.
 * - Líneas 284-431: catálogo, búsqueda y barra principal.
 * - Líneas 432-523: cuenta, ayuda y ajustes de ventana.
 * - Líneas 524-661: chat general con Gemini y recomendaciones.
 * - Líneas 662-928: catálogo visual, imágenes y consultas de producto con Gemini.
 * - Líneas 930-1434: ventana del carrito y lista de deseos lateral.
 * - Líneas 1435-1503: formato, tarjetas del catálogo y agregar productos.
 * - Líneas 1504-1582: confirmación y envío del pedido a ADMIN.
 * - Líneas 1583-1655: sincronización del carrito, inventario y totales.
 * - Líneas 1656-1744: regiones de envío y fecha estimada.
 * - Líneas 1745-1853: pedidos del cliente y comprobante.
 * - Líneas 1854-1888: aplicación y retiro de cupones.
 * - Líneas 1889-2171: conexión socket y eventos de IA, pedidos y notificaciones.
 * - Líneas 2172-2225: configuración de conexión e inicio de la aplicación.
 */
public class VentanaUsuario extends JFrame {
    private static final Color AZUL        = new Color(34, 96, 176);
    private static final Color AZUL_MARINO = new Color(18, 67, 121);
    private static final Color NARANJA     = new Color(244, 132, 54);
    private static final Color AMARILLO    = new Color(250, 204, 76);
    private static final Color DORADO      = AMARILLO;
    private static final Color FONDO       = new Color(234, 241, 248);
    private static final Color SUPERFICIE  = new Color(248, 251, 254);                                                      
    private static final Color TEXTO       = new Color(25, 52, 76);
    private static final Color TEXTO_CLARO = new Color(72, 98, 126);
    private static final Color MARFIL      = Color.WHITE;
    private Usuario usuario;
    private Carrito carrito;
    private final Inventario inventario;
    private final GestorUsuarios gestorUsuarios;
    private final GestorOfertas gestorOfertas;
    private final GestorCupones gestorCupones;
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel paneles = new JPanel(tarjetas);
    private JFrame ventanaCarrito;

    // componentes de la interfaz
    private JPanel grillaCatalogo;
    private JTable tablaCarrito;
    private DefaultTableModel modeloCarrito;
    private JTable tablaDeseosCarrito;
    private DefaultTableModel modeloDeseosCarrito;
    private JPanel contenidoDeseosCarrito;
    private CardLayout tarjetasDeseosCarrito;
    private JLabel tituloDeseosCarrito;
    private JLabel mensajeDeseosCarrito;
    private JButton botonAgregarDeseoCarrito;
    private JButton botonQuitarDeseoCarrito;
    private JLabel cantidadProductosCarrito;
    private JLabel valorSubtotalCarrito;
    private JLabel valorIVACarrito;
    private JPanel contenidoCarrito;
    private CardLayout tarjetasCarrito;
    private JButton botonComprarCarrito;
    private JButton botonVaciarCarrito;
    private JButton botonQuitarUnidadCarrito;
    private JTextField campoCantidad;
    private JTextField campoCupon;
    private JLabel labelTotal;
    private JButton botonIniciarSesion;
    private JButton botonCarrito;
    private final JTextArea areaChat = new JTextArea();
    private final JLabel estadoChat = new JLabel("Asistente de productos");
    private final JTextField campoMensajeChat = new JTextField();
    private final JButton botonEnviarChat = new JButton("Enviar");
    private final StringBuilder historialChatGemini = new StringBuilder();
    private final JPanel panelRecomendacionesGemini = new JPanel();
    private String idConsultaChatGeneral;
    private String mensajePendienteGeneral;
    private String idConsultaChatProducto;
    private JTextArea areaChatProducto;
    private JTextField campoPreguntaProducto;
    private JButton botonEnviarProducto;
    private StringBuilder historialChatProducto;
    private String preguntaPendienteProducto;
    private JDialog ventanaChat;
    private Temporizador temporizador;
    private ClienteTiendaSocket clienteSocket;
    private JLabel lblcontador = new JLabel("--:--"); 
    private JLabel lblcontadorCarrito = new JLabel("--:--");
    private final GestorEnvios gestorEnvios = new GestorEnvios();
    private JComboBox<String> comboModalidadEntrega;
    private JComboBox<String> comboRegionEnvio;
    private JTextField campoComunaEnvio;
    private JTextField campoDireccionEnvio;
    private JPanel panelDatosDespacho;
    private JLabel labelPlazoEnvio;
    private JLabel valorEnvioCarrito;
    private JLabel valorOfertaCarrito;
    private JLabel valorCuponCarrito;
    private JLabel valorNetoCarrito;
    private JTextField campoNombreReceptor;
    private DefaultTableModel modeloMisPedidos;
    private JLabel estadoMisPedidos;
    private String idPedidoPendiente;
    private String ticketPedidoActivo;
    private boolean conexionEnCurso;

    public VentanaUsuario() {
        this(null);
    }

    public VentanaUsuario(Usuario usuario) {
        this.usuario = usuario;
        this.carrito = usuario == null ? new Carrito() : usuario.getCarrito();
        this.inventario = new Inventario();
        this.gestorUsuarios = new GestorUsuarios();
        GestorOfertas ofertasCargadas;
        GestorCupones cuponesCargados;
        try {
            ofertasCargadas = new GestorOfertas();
            cuponesCargados = new GestorCupones();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo cargar la configuración de promociones: "
                    + ex.getMessage(), "Error de configuración", JOptionPane.ERROR_MESSAGE);
            ofertasCargadas = new GestorOfertas(java.util.Collections.emptyList());
            cuponesCargados = new GestorCupones(java.util.Collections.emptyList());
        }
        this.gestorOfertas = ofertasCargadas;
        this.gestorCupones = cuponesCargados;
        this.carrito.setGestorOfertas(gestorOfertas);

        setTitle("Tienda");
        setSize(1000, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                conectarConAdmin();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                if (clienteSocket != null) {
                    clienteSocket.close();
                }
            }
        });
        setContentPane(paneles);
        // Las tarjetas permiten cambiar de sección dentro de la misma ventana.
        paneles.add(crearPanelLogin(), "login");
        mostrarCatalogo();
        crearBotonAyuda();
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
    }

    private JPanel crearPanelLogin() {
        // Panel para iniciar sesión, crear una cuenta o continuar como invitado.
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(FONDO);
        JPanel formulario = new JPanel(new BorderLayout(8, 12));
        formulario.setBackground(FONDO);
        formulario.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JLabel titulo = new JLabel("Iniciar sesión", SwingConstants.CENTER);
        titulo.setFont(new Font("SansSerif", Font.BOLD, 22));
        titulo.setForeground(DORADO);
        JTextField campoCorreo = new JTextField(20);
        JPasswordField campoContrasenia = new JPasswordField(20);
        JLabel labelCorreo = new JLabel("Correo:");
        JLabel labelContrasenia = new JLabel("Contraseña:");
        labelCorreo.setForeground(TEXTO_CLARO);
        labelContrasenia.setForeground(TEXTO_CLARO);
        JPanel campos = new JPanel(new GridLayout(2, 2, 8, 8));
        campos.setBackground(FONDO);
        campos.add(labelCorreo);
        campos.add(campoCorreo);
        campos.add(labelContrasenia);
        campos.add(campoContrasenia);

        JButton iniciar = new JButton("Iniciar sesión");
        JButton crearCuenta = new JButton("Crear cuenta");
        JButton continuarComoInvitado = new JButton("Continuar como invitado");
        estilizarBoton(iniciar, DORADO, TEXTO);
        estilizarBoton(crearCuenta, AZUL_MARINO, MARFIL);
        estilizarBoton(continuarComoInvitado, AZUL_MARINO, MARFIL);
        JPanel botones = new JPanel(new GridLayout(1, 3, 8, 8));
        botones.setBackground(FONDO);
        botones.add(iniciar);
        botones.add(crearCuenta);
        botones.add(continuarComoInvitado);
        formulario.add(titulo, BorderLayout.NORTH);
        formulario.add(campos, BorderLayout.CENTER);
        formulario.add(botones, BorderLayout.SOUTH);
        panel.add(formulario);

        iniciar.addActionListener(e -> {
            Usuario autenticado = gestorUsuarios.autenticar(campoCorreo.getText().trim(),

                    new String(campoContrasenia.getPassword()));
            if (autenticado == null) {
                JOptionPane.showMessageDialog(this, "Correo o contraseña incorrectos.",
                        "Acceso denegado", JOptionPane.ERROR_MESSAGE);
                return;
            }
            usuario = autenticado;
            GestorIntereses.cargarDeseos(usuario);
            if (clienteSocket != null) {
                try {
                    clienteSocket.identificarUsuario(usuario.getCorreo());
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(this, "No se pudo registrar tu sesión con ADMIN.");
                }
            }
            mostrarCatalogo();
        });
        crearCuenta.addActionListener(e -> mostrarRegistro(campoCorreo, campoContrasenia));
        continuarComoInvitado.addActionListener(e -> {
            getRootPane().setDefaultButton(null);
            tarjetas.show(paneles, "catalogo");
        });
        botonIniciarSesion = iniciar;
        getRootPane().setDefaultButton(iniciar);
        return panel;
    }

    private void mostrarRegistro(JTextField campoCorreo, JPasswordField campoContrasenia) {
        // Recoge los datos de registro y devuelve el correo al formulario de acceso.
        JTextField nombre = new JTextField();
        JTextField apellido = new JTextField();
        JTextField rut = new JTextField();
        ((AbstractDocument) rut.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass bypass, int offset, String texto, AttributeSet atributos)
                    throws BadLocationException {
                replace(bypass, offset, 0, texto, atributos);
            }

            @Override
            public void replace(FilterBypass bypass, int offset, int longitud, String texto,
                    AttributeSet atributos) throws BadLocationException {
                if (texto == null || texto.chars().allMatch(caracter -> caracter >= '0' && caracter <= '9')) {
                    bypass.replace(offset, longitud, texto, atributos);
                }
            }
        });
        JTextField correo = new JTextField();
        JPasswordField contrasenia = new JPasswordField();
        Object[] campos = {"Nombre:", nombre, "Apellido:", apellido, "RUT:", rut, "Correo:", correo,
                "Contraseña:", contrasenia};
        int resultado = JOptionPane.showConfirmDialog(this, campos, "Crear cuenta",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (resultado != JOptionPane.OK_OPTION) {
            return;
        }

        boolean creada = gestorUsuarios.registrar(nombre.getText().trim(), apellido.getText().trim(),
                rut.getText().trim(), correo.getText().trim(), new String(contrasenia.getPassword()));
        if (creada) {
            campoCorreo.setText(correo.getText().trim());
            campoContrasenia.setText("");
            JOptionPane.showMessageDialog(this, "Cuenta creada. Ahora puedes iniciar sesión.");
        } else {
            JOptionPane.showMessageDialog(this,
                    "Completa todos los campos, usa un correo con formato usuario@dominio.com y verifica que esté disponible.",
                    "No se pudo crear la cuenta", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void mostrarCatalogo() {
        // Arma la vista de compra y la muestra después de entrar o continuar como invitado.
        setTitle(usuario == null ? "Catálogo - Invitado" : "Catálogo - " + usuario.getNombre());
        JPanel catalogo = new JPanel(new BorderLayout(12, 12));
        catalogo.setBackground(FONDO);
        catalogo.add(crearPanelBusqueda(), BorderLayout.NORTH);
        catalogo.add(crearPanelCatalogo(), BorderLayout.CENTER);
        catalogo.add(crearPanelAcciones(), BorderLayout.SOUTH);
        paneles.add(catalogo, "catalogo");
        tarjetas.show(paneles, "catalogo");
        getRootPane().setDefaultButton(null);
        actualizarVista();
        if (temporizador != null) {
            temporizador.detener();
        }
        temporizador = new Temporizador(carrito, inventario, 5 , lblcontador, this); //cambiar el numero es para cambiar el coso
        temporizador.setLabelCarrito(lblcontadorCarrito);
        paneles.revalidate();
        paneles.repaint();
    }

    // construye la barra superior azul con el título y el buscador
    private JPanel crearPanelBusqueda() {
        // Barra superior para buscar, actualizar el catálogo y acceder al chat.
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(AZUL_MARINO);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel titulo = new JLabel("CATÁLOGO");
        titulo.setFont(new Font("SansSerif", Font.BOLD, 20));
        titulo.setForeground(MARFIL);
        panel.add(titulo, BorderLayout.WEST);

        JPanel busqueda = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        busqueda.setOpaque(false);

        JLabel labelBuscar = new JLabel("Buscar:");
        labelBuscar.setForeground(MARFIL);

        JTextField campoBuscar = new JTextField(15);
        campoBuscar.setBackground(SUPERFICIE);
        campoBuscar.setForeground(TEXTO_CLARO);
        campoBuscar.setCaretColor(TEXTO_CLARO);        JButton btnBuscar = new JButton("Buscar");
        JButton btnRefrescar = new JButton("Ver todo");
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnConectarAdmin = new JButton("Conectar con ADMIN");
        btnConectarAdmin.addActionListener(e -> conectarConAdmin());

        JLabel labelMin = new JLabel("Min $:");
        labelMin.setForeground(MARFIL);
        JTextField campoMin = new JTextField(5);
        campoMin.setBackground(SUPERFICIE);
        campoMin.setForeground(TEXTO_CLARO);
        campoMin.setCaretColor(TEXTO_CLARO);

        JLabel labelMax = new JLabel("Max $:");
        labelMax.setForeground(MARFIL);
        JTextField campoMax = new JTextField(5);
        campoMax.setBackground(SUPERFICIE);
        campoMax.setForeground(TEXTO_CLARO);
        campoMax.setCaretColor(TEXTO_CLARO);

        JButton btnFiltrarPrecio = new JButton("Filtrar Precio");
        estilizarBoton(btnFiltrarPrecio, DORADO, TEXTO); //colores
        btnFiltrarPrecio.addActionListener(e -> {
    try {
        // si el campo está vacio asume 0, de lo contrario lee el valor
        double min = campoMin.getText().trim().isEmpty() ? 0 : Double.parseDouble(campoMin.getText().trim());
        
        // si el campo esta vacío asume el valor maximo posible, de lo contrario lee el valor
        double max = campoMax.getText().trim().isEmpty() ? Double.MAX_VALUE : Double.parseDouble(campoMax.getText().trim());
        
        cargarProductosEnGrilla(inventario.filtrarPorRangoPrecio(min, max));  
    } catch (NumberFormatException ex) {
        JOptionPane.showMessageDialog(this, 
            "Por favor, ingresa montos numéricos válidos.", 
            "Formato incorrecto", 
            JOptionPane.WARNING_MESSAGE);
    }
});

        btnBuscar.addActionListener(e -> {
            String texto = campoBuscar.getText().trim();
            if (!texto.isEmpty()) {
                cargarProductosEnGrilla(inventario.buscarPorNombre(texto));
            }
        });
        btnRefrescar.addActionListener(e -> actualizarVista());
        btnActualizar.addActionListener(e -> {
            inventario.recargarDesdeArchivo();
            actualizarVista();
        });

        busqueda.add(labelBuscar);
        busqueda.add(campoBuscar);
        busqueda.add(btnBuscar);
        busqueda.add(btnRefrescar);
        busqueda.add(btnActualizar);
        busqueda.add(btnConectarAdmin);
        busqueda.add(labelMin);
        busqueda.add(campoMin);
        busqueda.add(labelMax);
        busqueda.add(campoMax);
        busqueda.add(btnFiltrarPrecio);
        JButton btnCuenta = new JButton("Cuenta");
        estilizarBoton(btnCuenta, DORADO, TEXTO);
        btnCuenta.addActionListener(e -> mostrarCuenta());
        busqueda.add(btnCuenta);
        JButton btnPedidos = new JButton("Mis pedidos");
        estilizarBoton(btnPedidos, DORADO, TEXTO);
        btnPedidos.addActionListener(e -> mostrarMisPedidos());
        busqueda.add(btnPedidos);

        if (usuario == null) {
            JButton btnIniciarSesion = new JButton("Iniciar sesión");
            estilizarBoton(btnIniciarSesion, DORADO, TEXTO);
            btnIniciarSesion.addActionListener(e -> {
                tarjetas.show(paneles, "login");
                getRootPane().setDefaultButton(botonIniciarSesion);
            });
            busqueda.add(btnIniciarSesion);

        } else {
            JLabel saludo = new JLabel("Hola, " + usuario.getNombre());
            saludo.setForeground(MARFIL);
            busqueda.add(saludo);

            JButton btnCerrarSesion = new JButton("Cerrar sesión");
            estilizarBoton(btnCerrarSesion, DORADO, TEXTO);
            btnCerrarSesion.addActionListener(e -> {
                if (clienteSocket != null) {
                    try {
                        clienteSocket.identificarUsuario("");
                    } catch (IOException ex) {
                        System.err.println("No se pudo cerrar la identificación con ADMIN: "
                                + ex.getMessage());
                    }
                }
                usuario = null;
                carrito.vaciarCarrito();
                carrito = new Carrito();
                carrito.setGestorOfertas(gestorOfertas);
                mostrarCatalogo();
            });
            busqueda.add(btnCerrarSesion);
        }

        panel.add(busqueda, BorderLayout.EAST);
        return panel;
    }

    private void mostrarCuenta() {
        JDialog ventana = new JDialog(this, "Datos de la cuenta", true);
        ventana.setSize(400, 330);
        ventana.setLocationRelativeTo(this);
        ventana.getContentPane().setBackground(FONDO);

        JPanel contenido = new JPanel(new BorderLayout(10, 15));
        contenido.setBackground(FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));

        JLabel titulo = new JLabel("DATOS DE LA CUENTA", SwingConstants.CENTER);
        titulo.setFont(new Font("SansSerif", Font.BOLD, 20));
        titulo.setForeground(DORADO);
        contenido.add(titulo, BorderLayout.NORTH);

        JPanel datos = new JPanel(new GridLayout(5, 2, 10, 12));
        datos.setBackground(FONDO);

        String nombre = usuario == null ? "Invitado" : usuario.getNombre();
        String apellido = usuario == null ? "Invitado" : usuario.getApellido();
        String rut = usuario == null ? "Invitado" : usuario.getRut();
        String correo = usuario == null ? "Invitado" : usuario.getCorreo();
        String tipo = usuario == null ? "Invitado" : "Registrada";

        String[] etiquetas = {"Tipo de cuenta:", "Nombre:", "Apellido:", "RUT:", "Correo:"};
        String[] valores = {tipo, nombre, apellido, rut, correo};

        for (int i = 0; i < etiquetas.length; i++) {
            JLabel etiqueta = new JLabel(etiquetas[i]);
            etiqueta.setForeground(DORADO);
            etiqueta.setFont(new Font("SansSerif", Font.BOLD, 13));

            JLabel valor = new JLabel(valores[i]);
            valor.setForeground(TEXTO_CLARO);
            valor.setFont(new Font("SansSerif", Font.PLAIN, 13));

            datos.add(etiqueta);
            datos.add(valor);
        }

        contenido.add(datos, BorderLayout.CENTER);

        JButton aceptar = new JButton("Aceptar");
        estilizarBoton(aceptar, DORADO, TEXTO);
        aceptar.addActionListener(e -> ventana.dispose());

        JPanel pie = new JPanel();
        pie.setBackground(FONDO);
        pie.add(aceptar);
        contenido.add(pie, BorderLayout.SOUTH);

        ventana.setContentPane(contenido);
        ventana.setResizable(false);
    ventana.setVisible(true);
    }
    
    // Botón de acceso rápido al asistente de productos con Gemini.
    private void crearBotonAyuda() {
        JButton botonAyuda = new JButton("?") {
            @Override
            protected void paintComponent(Graphics g) {
                // dibuja un circulo amarillo y despues el "?" encima
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AMARILLO);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        // sin fondo ni borde cuadrado, asi solo se ve el circulo
        botonAyuda.setContentAreaFilled(false);
        botonAyuda.setBorderPainted(false);
        botonAyuda.setFocusPainted(false);
        botonAyuda.setForeground(TEXTO);
        botonAyuda.setFont(new Font("SansSerif", Font.BOLD, 24));
        botonAyuda.setToolTipText("¿Tienes dudas sobre los productos? Pregunta a Gemini");
        botonAyuda.addActionListener(e -> mostrarVentanaChat());

        // la capa PALETTE queda encima de todo lo demas de la ventana
        JLayeredPane capas = getLayeredPane();
        capas.add(botonAyuda, JLayeredPane.PALETTE_LAYER);

        // si cambia el tamaño de la ventana, el boton vuelve a la esquina
        capas.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                botonAyuda.setBounds(capas.getWidth() - 80, capas.getHeight() - 80, 56, 56);
            }
        });
    }

    private void mostrarVentanaChat() {
        if (ventanaChat == null) {
            ventanaChat = new JDialog(this, "Asistente de productos", false);
            ventanaChat.setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);
            ventanaChat.setContentPane(crearPanelChat());
            ventanaChat.setResizable(false);
            ventanaChat.setSize(520, 400);
            ventanaChat.setLocationRelativeTo(this);
        }
        ventanaChat.setVisible(true);
        ventanaChat.toFront();
    }

    private JPanel crearPanelChat() {
        // Chat general de productos; las consultas se envían a Gemini en segundo plano.
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        areaChat.setEditable(false);
        areaChat.setLineWrap(true);
        areaChat.setWrapStyleWord(true);
        areaChat.setBackground(SUPERFICIE);
        areaChat.setForeground(TEXTO_CLARO);
        areaChat.setCaretColor(TEXTO_CLARO);
        if (areaChat.getText().isEmpty()) {
            areaChat.setText("Asistente: Hola, puedo responder tus dudas sobre los productos del catálogo."
                    + System.lineSeparator());
        }
        JScrollPane scrollChat = new JScrollPane(areaChat);
        scrollChat.getViewport().setBackground(SUPERFICIE);

        JPanel panelEnvio = new JPanel(new BorderLayout(8, 0));
        panelEnvio.setBackground(FONDO);
        campoMensajeChat.setBackground(SUPERFICIE);
        campoMensajeChat.setForeground(TEXTO_CLARO);
        campoMensajeChat.setCaretColor(TEXTO_CLARO);
        estilizarBoton(botonEnviarChat, NARANJA, MARFIL);
        botonEnviarChat.addActionListener(e -> enviarConsultaGemini());
        campoMensajeChat.addActionListener(e -> enviarConsultaGemini());
        panelEnvio.add(campoMensajeChat, BorderLayout.CENTER);
        panelEnvio.add(botonEnviarChat, BorderLayout.EAST);

        JPanel pie = new JPanel(new BorderLayout(8, 0));
        pie.setBackground(FONDO);
        estadoChat.setForeground(TEXTO_CLARO);
        pie.add(estadoChat, BorderLayout.NORTH);
        pie.add(panelEnvio, BorderLayout.CENTER);

        panel.add(scrollChat, BorderLayout.CENTER);
        panel.add(pie, BorderLayout.SOUTH);

        panelRecomendacionesGemini.removeAll();
        panelRecomendacionesGemini.setLayout(new GridLayout(0, 1, 4, 4));
        panelRecomendacionesGemini.setBackground(FONDO);
        panelRecomendacionesGemini.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        panelRecomendacionesGemini.setVisible(false);
        panel.add(panelRecomendacionesGemini, BorderLayout.EAST);
        return panel;
    }

    private void enviarConsultaGemini() {
        String mensaje = campoMensajeChat.getText().trim();
        if (mensaje.isEmpty() || !botonEnviarChat.isEnabled()) {
            return;
        }
        campoMensajeChat.setText("");
        areaChat.append("Tú: " + mensaje + System.lineSeparator());
        botonEnviarChat.setEnabled(false);
        campoMensajeChat.setEnabled(false);
        estadoChat.setText("Consultando a Gemini...");
        mensajePendienteGeneral = mensaje;

        if (clienteSocket == null) {
            areaChat.append("Error: no hay conexión con el servidor/ADMIN." + System.lineSeparator());
            estadoChat.setText("Sin conexión con el servidor");
            botonEnviarChat.setEnabled(true);
            campoMensajeChat.setEnabled(true);
            return;
        }

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return clienteSocket.consultarGemini(mensaje, historialChatGemini.toString(), null);
            }

            @Override
            protected void done() {
                try {
                    idConsultaChatGeneral = get();
                    areaChat.append("Esperando respuesta del asistente..." + System.lineSeparator());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    finalizarConsultaGeneral("Se interrumpió el envío al servidor.", true);
                } catch (java.util.concurrent.ExecutionException ex) {
                    Throwable causa = ex.getCause();
                    finalizarConsultaGeneral(causa == null ? "No se pudo enviar la consulta."
                            : causa.getMessage(), true);
                }
            }
        }.execute();
    }

    private void finalizarConsultaGeneral(String mensaje, boolean esError) {
        SwingUtilities.invokeLater(() -> {
            areaChat.append((esError ? "Error: " : "Gemini: ") + mensaje
                    + System.lineSeparator());
            estadoChat.setText(esError ? "No se pudo completar la consulta"
                    : "Asistente de productos");
            botonEnviarChat.setEnabled(true);
            campoMensajeChat.setEnabled(true);
            campoMensajeChat.requestFocusInWindow();
        });
    }

    private void mostrarRecomendacionesGemini(String respuesta) {
        panelRecomendacionesGemini.removeAll();
        boolean hayProductos = false;
        for (Producto producto : inventario.getListaProductos()) {
            if (producto.getStock() <= 0
                    || !respuesta.toLowerCase(Locale.ROOT)
                            .contains(producto.getNombre().toLowerCase(Locale.ROOT))) {
                continue;
            }
            hayProductos = true;
            JButton agregar = new JButton("Agregar " + producto.getNombre());
            agregar.setToolTipText("Agregar al carrito");
            estilizarBoton(agregar, AMARILLO, TEXTO);
            agregar.addActionListener(e -> agregarAlCarrito(producto));
            panelRecomendacionesGemini.add(agregar);
        }
        panelRecomendacionesGemini.setVisible(hayProductos);
        panelRecomendacionesGemini.revalidate();
        panelRecomendacionesGemini.repaint();
    }

    // arma la grilla de tarjetas del catalogo en el centro de la ventana
    private JPanel crearPanelCatalogo() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        // 0 filas y 4 columnas: crea las filas que hagan falta
        grillaCatalogo = new JPanel(new GridLayout(0, 5, 12, 12));
        grillaCatalogo.setBackground(FONDO);

        // la grilla va arriba para que las tarjetas no se estiren hacia abajo
        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.setBackground(FONDO);
        contenedor.add(grillaCatalogo, BorderLayout.NORTH);

        JScrollPane scrollCatalogo = new JScrollPane(contenedor);
        scrollCatalogo.getViewport().setBackground(FONDO);
        scrollCatalogo.getVerticalScrollBar().setUnitIncrement(16);
        panel.add(scrollCatalogo, BorderLayout.CENTER);
        return panel;
    }

    // una tarjeta por producto: imagen arriba, datos al medio y boton abajo
private JPanel crearTarjeta(Producto producto) {
        JPanel tarjeta = new JPanel(new BorderLayout(0, 8));
        tarjeta.setBackground(SUPERFICIE);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AZUL, 2),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));

        JLabel nombre = new JLabel(producto.getNombre());
        nombre.setFont(new Font("SansSerif", Font.BOLD, 14));
        nombre.setForeground(TEXTO);
        double precioOferta = gestorOfertas.obtenerPrecio(producto);
        JLabel precio = new JLabel(precioOferta < producto.getPrecio()
                ? "<html>" + formatearPrecio(precioOferta) + " <font color='gray'><strike>"
                        + formatearPrecio(producto.getPrecio()) + "</strike></font></html>"
                : formatearPrecio(producto.getPrecio()));
        precio.setFont(new Font("SansSerif", Font.BOLD, 16));
        precio.setForeground(AZUL_MARINO);
        JLabel stock = new JLabel("Stock: " + producto.getStock());
        stock.setForeground(TEXTO_CLARO);

        JPanel datos = new JPanel(new GridLayout(3, 1, 0, 4));
        datos.setOpaque(false);
        datos.add(nombre);
        datos.add(precio);
        datos.add(stock);

        JPanel panelAccionesTarjeta = new JPanel(new GridLayout(3, 1, 0, 6));
        panelAccionesTarjeta.setOpaque(false);

        if (producto.getStock() > 0) {
            JButton btnAgregar = new JButton("Agregar al carrito");
            estilizarBoton(btnAgregar, AMARILLO, TEXTO);
            btnAgregar.addActionListener(e -> agregarAlCarrito(producto));
            panelAccionesTarjeta.add(btnAgregar);
        } else {
            JButton btnAvisar = new JButton("Avísame cuando llegue");
            estilizarBoton(btnAvisar, NARANJA, MARFIL);
            btnAvisar.addActionListener(e -> {
                if (usuario == null) {
                    JOptionPane.showMessageDialog(this, "Inicia sesión para suscribirte a reposiciones.");
                    return;
                }
                GestorIntereses.agregarRegistro("suscripciones.csv", usuario.getCorreo(), producto.getId());
                JOptionPane.showMessageDialog(this, "Te avisaremos apenas repongamos stock de " + producto.getNombre());
            });
            panelAccionesTarjeta.add(btnAvisar);
        }

        boolean esFavorito = usuario != null && usuario.getListaDeseos().contains(producto.getId());
        JButton btnFavorito = new JButton(esFavorito ? "★ En Deseos" : "☆ Favorito");
        estilizarBoton(btnFavorito, SUPERFICIE, TEXTO);
        btnFavorito.addActionListener(e -> {
            if (usuario == null) {
                JOptionPane.showMessageDialog(this, "Inicia sesión para guardar productos en tu lista de deseos.");
                return;
            }
            if (usuario.getListaDeseos().contains(producto.getId())) {
                usuario.quitarDeseo(producto.getId());
                GestorIntereses.eliminarRegistro("deseos.csv", usuario.getCorreo(), producto.getId());
            } else {
                usuario.agregarDeseo(producto.getId());
                GestorIntereses.agregarRegistro("deseos.csv", usuario.getCorreo(), producto.getId());
            }
            actualizarVista();
        });
        panelAccionesTarjeta.add(btnFavorito);

        JButton btnConsultar = new JButton("Consultar sobre este producto");
        estilizarBoton(btnConsultar, AZUL_MARINO, MARFIL);
        btnConsultar.addActionListener(e -> consultarProducto(producto));
        panelAccionesTarjeta.add(btnConsultar);

        tarjeta.add(crearImagen(producto.getId()), BorderLayout.NORTH);
        tarjeta.add(datos, BorderLayout.CENTER);
        tarjeta.add(panelAccionesTarjeta, BorderLayout.SOUTH);
        return tarjeta;
    }

    private void consultarProducto(Producto producto) {
        JDialog dialogo = new JDialog(this, "Consulta sobre " + producto.getNombre(), false);
        dialogo.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JTextArea conversacion = new JTextArea();
        conversacion.setEditable(false);
        conversacion.setLineWrap(true);
        conversacion.setWrapStyleWord(true);
        conversacion.setBackground(SUPERFICIE);
        conversacion.setForeground(TEXTO_CLARO);
        conversacion.append("Asistente: Hola, puedo responder preguntas sobre este producto."
                + System.lineSeparator());
        JScrollPane desplazamiento = new JScrollPane(conversacion);
        desplazamiento.getViewport().setBackground(SUPERFICIE);

        JTextField campoPregunta = new JTextField();
        campoPregunta.setBackground(SUPERFICIE);
        campoPregunta.setForeground(TEXTO_CLARO);
        campoPregunta.setCaretColor(TEXTO_CLARO);
        JButton botonEnviar = new JButton("Enviar");
        estilizarBoton(botonEnviar, NARANJA, MARFIL);
        StringBuilder historial = new StringBuilder();

        Runnable enviarPregunta = () -> {
            String pregunta = campoPregunta.getText().trim();
            if (pregunta.isEmpty() || !botonEnviar.isEnabled()) {
                return;
            }

            campoPregunta.setText("");
            conversacion.append("Tú: " + pregunta + System.lineSeparator());
            botonEnviar.setEnabled(false);
            campoPregunta.setEnabled(false);
            areaChatProducto = conversacion;
            campoPreguntaProducto = campoPregunta;
            botonEnviarProducto = botonEnviar;
            historialChatProducto = historial;
            preguntaPendienteProducto = pregunta;

            if (clienteSocket == null) {
                conversacion.append("Error: no hay conexión con el servidor/ADMIN."
                        + System.lineSeparator());
                botonEnviar.setEnabled(true);
                campoPregunta.setEnabled(true);
                return;
            }

            new SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() throws Exception {
                    return clienteSocket.consultarGemini(pregunta, historial.toString(),
                            producto.getId());
                }

                @Override
                protected void done() {
                    try {
                        idConsultaChatProducto = get();
                        conversacion.append("Esperando respuesta del asistente..."
                                + System.lineSeparator());
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        conversacion.append("Error: se interrumpió la consulta."
                                + System.lineSeparator());
                        botonEnviar.setEnabled(true);
                        campoPregunta.setEnabled(true);
                    } catch (java.util.concurrent.ExecutionException ex) {
                        Throwable causa = ex.getCause();
                        String mensaje = causa == null || causa.getMessage() == null
                                ? ex.getMessage() : causa.getMessage();
                        conversacion.append("Error al consultar: " + mensaje + System.lineSeparator());
                        botonEnviar.setEnabled(true);
                        campoPregunta.setEnabled(true);
                        campoPregunta.requestFocusInWindow();
                    }
                }
            }.execute();
        };
        botonEnviar.addActionListener(e -> enviarPregunta.run());
        campoPregunta.addActionListener(e -> enviarPregunta.run());

        JPanel envio = new JPanel(new BorderLayout(8, 0));
        envio.setBackground(FONDO);
        envio.add(campoPregunta, BorderLayout.CENTER);
        envio.add(botonEnviar, BorderLayout.EAST);

        JPanel contenido = new JPanel(new BorderLayout(8, 8));
        contenido.setBackground(FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        contenido.add(desplazamiento, BorderLayout.CENTER);
        contenido.add(envio, BorderLayout.SOUTH);
        dialogo.setContentPane(contenido);
        dialogo.setSize(520, 400);
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
        campoPregunta.requestFocusInWindow();
    }

    // busca la foto en la carpeta imagenes con el id del producto
    private JLabel crearImagen(String id) {
        JLabel imagen = new JLabel("sin imagen", SwingConstants.CENTER);
        imagen.setForeground(TEXTO_CLARO);
        imagen.setPreferredSize(new Dimension(0, 220));
        java.io.File archivo = new java.io.File("imagenes/" + id + ".png");
        if (archivo.exists()) {
            ImageIcon iconoOriginal = new ImageIcon(archivo.getPath());
            Image fotoOriginal = iconoOriginal.getImage();
            if (iconoOriginal.getIconWidth() > 0 && iconoOriginal.getIconHeight() > 0) {
                imagen.setText("");
                imagen.addComponentListener(new ComponentAdapter() {
                    @Override
                    public void componentResized(ComponentEvent e) {
                        ajustarImagen(imagen, fotoOriginal);
                    }
                });
                ajustarImagen(imagen, fotoOriginal);
            }
        }
        return imagen;
    }

    private void ajustarImagen(JLabel etiqueta, Image imagenOriginal) {
        int anchoDisponible = Math.min(etiqueta.getWidth() - 16, 280);
        int altoDisponible = etiqueta.getHeight() - 16;
        if (anchoDisponible <= 0) {
            anchoDisponible = 260;
        }
        if (altoDisponible <= 0) {
            altoDisponible = 204;
        }

        double escala = Math.min(
                (double) anchoDisponible / imagenOriginal.getWidth(null),
                (double) altoDisponible / imagenOriginal.getHeight(null));
        int ancho = Math.max(1, (int) (imagenOriginal.getWidth(null) * escala));
        int alto = Math.max(1, (int) (imagenOriginal.getHeight(null) * escala));
        Image fotoEscalada = imagenOriginal.getScaledInstance(ancho, alto, Image.SCALE_SMOOTH);
        etiqueta.setIcon(new ImageIcon(fotoEscalada));
    }
    
    private JPanel crearPanelAcciones() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 12));
        panel.setBackground(FONDO);

        JLabel labelCantidad = new JLabel("Cantidad:");
        labelCantidad.setForeground(TEXTO_CLARO);
        panel.add(labelCantidad);

        campoCantidad = new JTextField("1", 4);
        campoCantidad.setBackground(SUPERFICIE);
        campoCantidad.setForeground(TEXTO_CLARO);
        campoCantidad.setCaretColor(TEXTO_CLARO);
        panel.add(campoCantidad);

        JButton btnAgregar = new JButton("Agregar al carrito");
        estilizarBoton(btnAgregar, AMARILLO, TEXTO);
        panel.add(btnAgregar);

        botonCarrito = new JButton("Carrito (0)");
        estilizarBoton(botonCarrito, DORADO, TEXTO);
        botonCarrito.addActionListener(e -> mostrarCarrito());
        panel.add(botonCarrito);
        panel.add(new JLabel("Reserva:"));
        panel.add(lblcontador);
        return panel;
     }
    
    private void mostrarCarrito() {
        if (ventanaCarrito != null && ventanaCarrito.isDisplayable()) {
            recargarRegionesEnvio();
            actualizarVista();
            ventanaCarrito.setVisible(true);
            ventanaCarrito.toFront();
            return;
        }
        ventanaCarrito = new JFrame("Mi carrito - Tienda");
        ventanaCarrito.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        ventanaCarrito.setContentPane(crearPanelCarrito());
        ventanaCarrito.setSize(getSize());
        ventanaCarrito.setMinimumSize(new Dimension(620, 500));
        ventanaCarrito.setLocationRelativeTo(this);
        ventanaCarrito.setExtendedState(getExtendedState());
        ventanaCarrito.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                volverAlCatalogo();
            }
        });
        actualizarVista();
        setVisible(false);
        ventanaCarrito.setVisible(true);
    }

    private void volverAlCatalogo() {
        if (ventanaCarrito != null) {
            ventanaCarrito.dispose();
            ventanaCarrito = null;
        }
        setVisible(true);
        toFront();
    }

    private Component ventanaActiva() {
        return ventanaCarrito == null ? this : ventanaCarrito;
    }

    private JPanel crearPanelCarrito() {
        JPanel panel = new JPanel(new BorderLayout(18, 18));
        panel.setBackground(FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));

        JPanel encabezado = new JPanel(new BorderLayout(12, 4));
        encabezado.setBackground(AZUL_MARINO);
        encabezado.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JPanel titulos = new JPanel();
        titulos.setOpaque(false);
        titulos.setLayout(new BoxLayout(titulos, BoxLayout.Y_AXIS));
        JLabel titulo = new JLabel("Tu carrito");
        titulo.setFont(new Font("SansSerif", Font.BOLD, 26));
        titulo.setForeground(MARFIL);
        JLabel subtitulo = new JLabel("Revisa tus productos antes de finalizar la compra.");
        subtitulo.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitulo.setForeground(new Color(220, 230, 240));
        titulos.add(titulo);
        titulos.add(Box.createVerticalStrut(4));
        titulos.add(subtitulo);
        cantidadProductosCarrito = new JLabel("0 productos");
        cantidadProductosCarrito.setFont(new Font("SansSerif", Font.BOLD, 14));
        cantidadProductosCarrito.setForeground(MARFIL);
        cantidadProductosCarrito.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(95, 133, 171)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        encabezado.add(titulos, BorderLayout.CENTER);
        encabezado.add(cantidadProductosCarrito, BorderLayout.EAST);
        lblcontadorCarrito.setForeground(MARFIL);            
        encabezado.add(lblcontadorCarrito, BorderLayout.SOUTH);
        panel.add(encabezado, BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout());
        centro.setBackground(MARFIL);
        centro.setBorder(BorderFactory.createLineBorder(new Color(215, 203, 184)));
        String[] columnas = {"Producto", "Cantidad", "Subtotal"};
        modeloCarrito = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        tablaCarrito = new JTable(modeloCarrito);
        tablaCarrito.setRowHeight(40);
        tablaCarrito.setBackground(MARFIL);
        tablaCarrito.setForeground(TEXTO);
        tablaCarrito.setSelectionBackground(new Color(220, 232, 244));
        tablaCarrito.setSelectionForeground(TEXTO);
        tablaCarrito.setGridColor(new Color(229, 220, 205));
        tablaCarrito.setShowVerticalLines(false);
        tablaCarrito.setIntercellSpacing(new Dimension(0, 1));
        tablaCarrito.setFillsViewportHeight(true);
        tablaCarrito.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaCarrito.getTableHeader().setBackground(AZUL_MARINO);
        tablaCarrito.getTableHeader().setForeground(MARFIL);
        tablaCarrito.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        tablaCarrito.getTableHeader().setPreferredSize(new Dimension(0, 38));
        tablaCarrito.getColumnModel().getColumn(0).setPreferredWidth(380);
        tablaCarrito.getColumnModel().getColumn(1).setPreferredWidth(100);
        tablaCarrito.getColumnModel().getColumn(2).setPreferredWidth(150);
        JScrollPane scroll = new JScrollPane(tablaCarrito);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(MARFIL);

        tarjetasCarrito = new CardLayout();
        contenidoCarrito = new JPanel(tarjetasCarrito);
        contenidoCarrito.setBackground(MARFIL);
        JPanel vacio = new JPanel();
        vacio.setBackground(MARFIL);
        vacio.setLayout(new BoxLayout(vacio, BoxLayout.Y_AXIS));
        JLabel iconoVacio = new JLabel("♡", SwingConstants.CENTER);
        iconoVacio.setFont(new Font("SansSerif", Font.PLAIN, 52));
        iconoVacio.setForeground(AZUL);
        iconoVacio.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel mensajeVacio = new JLabel("Tu carrito está vacío", SwingConstants.CENTER);
        mensajeVacio.setFont(new Font("SansSerif", Font.BOLD, 20));
        mensajeVacio.setForeground(TEXTO);
        mensajeVacio.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel ayudaVacio = new JLabel("Explora el catálogo y agrega tus productos favoritos.",
                SwingConstants.CENTER);
        ayudaVacio.setFont(new Font("SansSerif", Font.PLAIN, 14));
        ayudaVacio.setForeground(TEXTO_CLARO);
        ayudaVacio.setAlignmentX(Component.CENTER_ALIGNMENT);
        vacio.add(Box.createVerticalGlue());
        vacio.add(iconoVacio);
        vacio.add(Box.createVerticalStrut(8));
        vacio.add(mensajeVacio);
        vacio.add(Box.createVerticalStrut(6));
        vacio.add(ayudaVacio);
        vacio.add(Box.createVerticalGlue());
        contenidoCarrito.add(scroll, "productos");
        contenidoCarrito.add(vacio, "vacio");
        centro.add(contenidoCarrito, BorderLayout.CENTER);

        JPanel zonaContenido = new JPanel(new GridBagLayout());
        zonaContenido.setOpaque(false);
        GridBagConstraints restricciones = new GridBagConstraints();
        restricciones.gridy = 0;
        restricciones.fill = GridBagConstraints.BOTH;
        restricciones.weighty = 1;
        restricciones.gridx = 0;
        restricciones.weightx = 0.68;
        restricciones.insets = new Insets(0, 0, 0, 8);
        zonaContenido.add(centro, restricciones);
        restricciones.gridx = 1;
        restricciones.weightx = 0.32;
        restricciones.insets = new Insets(0, 8, 0, 0);
        zonaContenido.add(crearPanelDeseosCarrito(), restricciones);
        panel.add(zonaContenido, BorderLayout.CENTER);

        JPanel inferior = new JPanel(new BorderLayout(12, 14));
        inferior.setBackground(FONDO);

        JPanel zonaMedios = new JPanel(new GridLayout(1, 2, 14, 0));
        zonaMedios.setBackground(FONDO);

        JPanel seccionEntrega = new JPanel(new BorderLayout(8, 8));
        seccionEntrega.setBackground(MARFIL);
        seccionEntrega.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 203, 184)),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));

        JPanel filaModalidad = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filaModalidad.setBackground(MARFIL);
        JLabel tituloEntrega = new JLabel("Entrega:");
        tituloEntrega.setForeground(TEXTO);
        tituloEntrega.setFont(new Font("SansSerif", Font.BOLD, 13));
        comboModalidadEntrega = new JComboBox<>(new String[] { "Retiro en tienda", "Despacho a domicilio" });
        filaModalidad.add(tituloEntrega);
        filaModalidad.add(comboModalidadEntrega);

        panelDatosDespacho = new JPanel(new GridLayout(4, 2, 8, 6));
        panelDatosDespacho.setBackground(MARFIL);
        comboRegionEnvio = new JComboBox<>();
        campoNombreReceptor = new JTextField();
        campoComunaEnvio = new JTextField();
        campoDireccionEnvio = new JTextField();

        JLabel lblReceptor = new JLabel("Nombre de quien recibe:");
        JLabel lblRegion = new JLabel("Región:");
        JLabel lblComuna = new JLabel("Comuna:");
        JLabel lblDireccion = new JLabel("Dirección:");
        for (JLabel lbl : new JLabel[] { lblReceptor, lblRegion, lblComuna, lblDireccion }) {
            lbl.setForeground(TEXTO_CLARO);
            lbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
        }
        panelDatosDespacho.add(lblReceptor);
        panelDatosDespacho.add(campoNombreReceptor);
        panelDatosDespacho.add(lblRegion);
        panelDatosDespacho.add(comboRegionEnvio);
        panelDatosDespacho.add(lblComuna);
        panelDatosDespacho.add(campoComunaEnvio);
        panelDatosDespacho.add(lblDireccion);
        panelDatosDespacho.add(campoDireccionEnvio);
        panelDatosDespacho.setVisible(false);

        labelPlazoEnvio = new JLabel("Retiro disponible hoy en tienda.");
        labelPlazoEnvio.setForeground(AZUL_MARINO);
        labelPlazoEnvio.setFont(new Font("SansSerif", Font.ITALIC, 12));

        comboModalidadEntrega.addActionListener(e -> {
            boolean esDespacho = "Despacho a domicilio".equals(comboModalidadEntrega.getSelectedItem());
            panelDatosDespacho.setVisible(esDespacho);
            actualizarVista();
        });
        comboRegionEnvio.addActionListener(e -> actualizarVista());

        seccionEntrega.add(filaModalidad, BorderLayout.NORTH);
        seccionEntrega.add(panelDatosDespacho, BorderLayout.CENTER);
        seccionEntrega.add(labelPlazoEnvio, BorderLayout.SOUTH);

        // Panel derecho: cupón y resumen de precios
        JPanel detalleCompra = new JPanel(new BorderLayout(8, 8));
        detalleCompra.setBackground(FONDO);
        JPanel seccionCupon = new JPanel(new BorderLayout(8, 6));
        seccionCupon.setBackground(MARFIL);
        seccionCupon.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 203, 184)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        JLabel tituloCupon = new JLabel("¿Tienes un cupón de descuento?");
        tituloCupon.setForeground(TEXTO);
        tituloCupon.setFont(new Font("SansSerif", Font.BOLD, 13));
        Cupon cuponActual = carrito.getCupon();
        campoCupon = new JTextField(cuponActual == null ? "" : cuponActual.getCodigo(), 14);
        JButton botonAplicarCupon = new JButton("Aplicar");
        estilizarBoton(botonAplicarCupon, AZUL_MARINO, MARFIL);
        botonAplicarCupon.addActionListener(e -> aplicarCupon());
        JButton botonQuitarCupon = new JButton("Quitar");
        estilizarBoton(botonQuitarCupon, SUPERFICIE, TEXTO);
        botonQuitarCupon.addActionListener(e -> quitarCupon());
        JPanel controlesCupon = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        controlesCupon.setBackground(MARFIL);
        controlesCupon.add(campoCupon);
        controlesCupon.add(botonAplicarCupon);
        controlesCupon.add(botonQuitarCupon);
        seccionCupon.add(tituloCupon, BorderLayout.NORTH);
        seccionCupon.add(controlesCupon, BorderLayout.CENTER);

        JPanel resumen = new JPanel(new GridLayout(7, 2, 12, 6));
        resumen.setBackground(MARFIL);
        resumen.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 203, 184)),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)));
        JLabel labelSubtotal = new JLabel("Subtotal");
        JLabel labelOferta = new JLabel("Descuento por oferta");
        JLabel labelCupon = new JLabel("Descuento por cupón");
        JLabel labelNeto = new JLabel("Subtotal neto");
        JLabel labelEnvio = new JLabel("Envío");
        JLabel labelIVA = new JLabel("IVA (19%)");
        JLabel labelTotalTexto = new JLabel("Total");
        valorSubtotalCarrito = new JLabel("$0", SwingConstants.RIGHT);
        valorOfertaCarrito = new JLabel("$0", SwingConstants.RIGHT);
        valorCuponCarrito = new JLabel("$0", SwingConstants.RIGHT);
        valorNetoCarrito = new JLabel("$0", SwingConstants.RIGHT);
        valorEnvioCarrito = new JLabel("$0", SwingConstants.RIGHT);
        valorIVACarrito = new JLabel("$0", SwingConstants.RIGHT);
        labelTotal = new JLabel("$0", SwingConstants.RIGHT);
        for (JLabel etiqueta : new JLabel[] {
                labelSubtotal, labelOferta, labelCupon, labelNeto, labelEnvio, labelIVA}) {
            etiqueta.setForeground(TEXTO_CLARO);
            etiqueta.setFont(new Font("SansSerif", Font.PLAIN, 14));
        }
        for (JLabel valor : new JLabel[] {
                valorSubtotalCarrito, valorOfertaCarrito, valorCuponCarrito, valorNetoCarrito,
                valorEnvioCarrito, valorIVACarrito}) {
            valor.setForeground(TEXTO);
            valor.setFont(new Font("SansSerif", Font.PLAIN, 14));
        }
        labelTotalTexto.setForeground(TEXTO);
        labelTotalTexto.setFont(new Font("SansSerif", Font.BOLD, 17));
        labelTotal.setForeground(AZUL_MARINO);
        labelTotal.setFont(new Font("SansSerif", Font.BOLD, 20));
        resumen.add(labelSubtotal);
        resumen.add(valorSubtotalCarrito);
        resumen.add(labelOferta);
        resumen.add(valorOfertaCarrito);
        resumen.add(labelCupon);
        resumen.add(valorCuponCarrito);
        resumen.add(labelNeto);
        resumen.add(valorNetoCarrito);
        resumen.add(labelEnvio);
        resumen.add(valorEnvioCarrito);
        resumen.add(labelIVA);
        resumen.add(valorIVACarrito);
        resumen.add(labelTotalTexto);
        resumen.add(labelTotal);
        detalleCompra.add(seccionCupon, BorderLayout.NORTH);
        detalleCompra.add(resumen, BorderLayout.CENTER);

        zonaMedios.add(seccionEntrega);
        zonaMedios.add(detalleCompra);
        inferior.add(zonaMedios, BorderLayout.CENTER);

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pie.setBackground(FONDO);
        JButton btnCerrar = new JButton("← Volver al catálogo");
        estilizarBoton(btnCerrar, AZUL_MARINO, MARFIL);
        btnCerrar.addActionListener(e -> volverAlCatalogo());
        pie.add(btnCerrar);
        botonVaciarCarrito = new JButton("Vaciar carrito");
        estilizarBoton(botonVaciarCarrito, SUPERFICIE, TEXTO);
        botonVaciarCarrito.addActionListener(e -> {
            if (idPedidoPendiente != null) {
                return;
            }
            if (carrito.getProductos().isEmpty()) {
                JOptionPane.showMessageDialog(ventanaActiva(), "El carrito ya está vacío.",
                        "Carrito", JOptionPane.WARNING_MESSAGE);
                return;
            }
            carrito.vaciarCarrito();
            temporizador.reiniciar();
            campoCupon.setText("");
            actualizarVista();
        });
        pie.add(botonVaciarCarrito);
        botonQuitarUnidadCarrito = new JButton("Quitar unidad");
        estilizarBoton(botonQuitarUnidadCarrito, SUPERFICIE, TEXTO);
        botonQuitarUnidadCarrito.setToolTipText("Quita una unidad del producto seleccionado.");
        botonQuitarUnidadCarrito.addActionListener(e -> {
            if (idPedidoPendiente != null) {
                return;
            }
            int filaSeleccionada = tablaCarrito.getSelectedRow();
            if (filaSeleccionada < 0) {
                JOptionPane.showMessageDialog(ventanaActiva(), "Selecciona un producto para quitar una unidad.",
                        "Carrito", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            carrito.quitarUnidad(tablaCarrito.convertRowIndexToModel(filaSeleccionada));
            temporizador.reiniciar();
            actualizarVista();
        });
        pie.add(botonQuitarUnidadCarrito);
        botonComprarCarrito = new JButton("Comprar");
        estilizarBoton(botonComprarCarrito, NARANJA, MARFIL);
        botonComprarCarrito.addActionListener(e -> comprarProductos());
        botonComprarCarrito.setFont(new Font("SansSerif", Font.BOLD, 14));
        pie.add(botonComprarCarrito);
        inferior.add(pie, BorderLayout.SOUTH);
        panel.add(inferior, BorderLayout.SOUTH);
        recargarRegionesEnvio();
        return panel;
    }

    private JPanel crearPanelDeseosCarrito() {
        JPanel panel = new JPanel(new BorderLayout(8, 10));
        panel.setBackground(MARFIL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(215, 203, 184)),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));

        JPanel encabezado = new JPanel();
        encabezado.setBackground(MARFIL);
        encabezado.setLayout(new BoxLayout(encabezado, BoxLayout.Y_AXIS));
        tituloDeseosCarrito = new JLabel("Lista de deseos");
        tituloDeseosCarrito.setFont(new Font("SansSerif", Font.BOLD, 18));
        tituloDeseosCarrito.setForeground(TEXTO);
        JLabel subtitulo = new JLabel("Tus productos favoritos");
        subtitulo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitulo.setForeground(TEXTO_CLARO);
        encabezado.add(tituloDeseosCarrito);
        encabezado.add(Box.createVerticalStrut(4));
        encabezado.add(subtitulo);
        panel.add(encabezado, BorderLayout.NORTH);

        modeloDeseosCarrito = new DefaultTableModel(
                new Object[] {"ID", "Producto", "Precio", "Stock"}, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        tablaDeseosCarrito = new JTable(modeloDeseosCarrito);
        tablaDeseosCarrito.setRowHeight(34);
        tablaDeseosCarrito.setBackground(MARFIL);
        tablaDeseosCarrito.setForeground(TEXTO);
        tablaDeseosCarrito.setSelectionBackground(new Color(220, 232, 244));
        tablaDeseosCarrito.setSelectionForeground(TEXTO);
        tablaDeseosCarrito.setShowVerticalLines(false);
        tablaDeseosCarrito.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaDeseosCarrito.getTableHeader().setBackground(AZUL_MARINO);
        tablaDeseosCarrito.getTableHeader().setForeground(MARFIL);
        tablaDeseosCarrito.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        tablaDeseosCarrito.removeColumn(tablaDeseosCarrito.getColumnModel().getColumn(0));
        tablaDeseosCarrito.getColumnModel().getColumn(0).setPreferredWidth(180);
        tablaDeseosCarrito.getColumnModel().getColumn(1).setPreferredWidth(90);
        tablaDeseosCarrito.getColumnModel().getColumn(2).setPreferredWidth(55);
        JScrollPane scrollDeseos = new JScrollPane(tablaDeseosCarrito);
        scrollDeseos.setBorder(BorderFactory.createEmptyBorder());
        scrollDeseos.getViewport().setBackground(MARFIL);

        tarjetasDeseosCarrito = new CardLayout();
        contenidoDeseosCarrito = new JPanel(tarjetasDeseosCarrito);
        contenidoDeseosCarrito.setBackground(MARFIL);
        contenidoDeseosCarrito.add(scrollDeseos, "productos");
        JPanel panelVacioDeseos = new JPanel(new GridBagLayout());
        panelVacioDeseos.setBackground(MARFIL);
        mensajeDeseosCarrito = new JLabel("Tu lista de deseos está vacía", SwingConstants.CENTER);
        mensajeDeseosCarrito.setFont(new Font("SansSerif", Font.PLAIN, 14));
        mensajeDeseosCarrito.setForeground(TEXTO_CLARO);
        panelVacioDeseos.add(mensajeDeseosCarrito);
        contenidoDeseosCarrito.add(panelVacioDeseos, "vacio");
        panel.add(contenidoDeseosCarrito, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new GridLayout(2, 1, 0, 6));
        acciones.setBackground(MARFIL);
        botonAgregarDeseoCarrito = new JButton("Agregar al carrito");
        estilizarBoton(botonAgregarDeseoCarrito, AMARILLO, TEXTO);
        botonAgregarDeseoCarrito.addActionListener(e -> agregarDeseoSeleccionadoAlCarrito());
        botonQuitarDeseoCarrito = new JButton("Quitar de deseos");
        estilizarBoton(botonQuitarDeseoCarrito, SUPERFICIE, TEXTO);
        botonQuitarDeseoCarrito.addActionListener(e -> quitarDeseoSeleccionado());
        acciones.add(botonAgregarDeseoCarrito);
        acciones.add(botonQuitarDeseoCarrito);
        panel.add(acciones, BorderLayout.SOUTH);

        tablaDeseosCarrito.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizarBotonesDeseosCarrito();
            }
        });
        return panel;
    }

    private void actualizarListaDeseosCarrito() {
        if (modeloDeseosCarrito == null) {
            return;
        }
        modeloDeseosCarrito.setRowCount(0);
        if (usuario != null) {
            for (String idProducto : usuario.getListaDeseos()) {
                Producto producto = inventario.buscarProducto(idProducto);
                if (producto != null) {
                    modeloDeseosCarrito.addRow(new Object[] {
                        producto.getId(),
                        producto.getNombre(),
                        formatearPrecio(gestorOfertas.obtenerPrecio(producto)),
                        producto.getStock()
                    });
                }
            }
        }

        int cantidad = modeloDeseosCarrito.getRowCount();
        tituloDeseosCarrito.setText("Lista de deseos (" + cantidad + ")");
        mensajeDeseosCarrito.setText(usuario == null
                ? "<html><div style='text-align:center'>Inicia sesión para ver<br>tus productos favoritos.</div></html>"
                : "Tu lista de deseos está vacía");
        tarjetasDeseosCarrito.show(contenidoDeseosCarrito, cantidad == 0 ? "vacio" : "productos");
        actualizarBotonesDeseosCarrito();
    }

    private void actualizarBotonesDeseosCarrito() {
        if (tablaDeseosCarrito == null) {
            return;
        }
        int fila = tablaDeseosCarrito.getSelectedRow();
        boolean haySeleccion = usuario != null && fila >= 0;
        boolean tieneStock = false;
        if (haySeleccion) {
            int filaModelo = tablaDeseosCarrito.convertRowIndexToModel(fila);
            String idProducto = modeloDeseosCarrito.getValueAt(filaModelo, 0).toString();
            Producto producto = inventario.buscarProducto(idProducto);
            tieneStock = producto != null && producto.getStock() > 0;
        }
        botonAgregarDeseoCarrito.setEnabled(haySeleccion && tieneStock && idPedidoPendiente == null);
        botonQuitarDeseoCarrito.setEnabled(haySeleccion);
    }

    private void agregarDeseoSeleccionadoAlCarrito() {
        int fila = tablaDeseosCarrito.getSelectedRow();
        if (usuario == null || fila < 0) {
            return;
        }
        int filaModelo = tablaDeseosCarrito.convertRowIndexToModel(fila);
        String idProducto = modeloDeseosCarrito.getValueAt(filaModelo, 0).toString();
        Producto producto = inventario.buscarProducto(idProducto);
        if (producto == null || producto.getStock() <= 0) {
            JOptionPane.showMessageDialog(ventanaActiva(), "Este producto no tiene stock disponible.");
            actualizarVista();
            return;
        }

        int cantidadAnterior = carrito.getCantidad(idProducto);
        campoCantidad.setText("1");
        agregarAlCarrito(producto);
        if (carrito.getCantidad(idProducto) > cantidadAnterior) {
            usuario.quitarDeseo(idProducto);
            GestorIntereses.eliminarRegistro("deseos.csv", usuario.getCorreo(), idProducto);
            actualizarVista();
        }
    }

    private void quitarDeseoSeleccionado() {
        int fila = tablaDeseosCarrito.getSelectedRow();
        if (usuario == null || fila < 0) {
            return;
        }
        int filaModelo = tablaDeseosCarrito.convertRowIndexToModel(fila);
        String idProducto = modeloDeseosCarrito.getValueAt(filaModelo, 0).toString();
        usuario.quitarDeseo(idProducto);
        GestorIntereses.eliminarRegistro("deseos.csv", usuario.getCorreo(), idProducto);
        actualizarVista();
    }

    private String formatearPrecio(double monto) {
        return "$" + NumberFormat.getIntegerInstance(new Locale("es", "CL"))
                .format(Math.round(monto));
    }


    // le da el mismo estilo a los botones para no repetir codigo
    private void estilizarBoton(JButton boton, Color fondo, Color texto) {
        boton.setBackground(fondo);
        boton.setForeground(texto);
        boton.setFocusPainted(false);
        boton.setFont(new Font("SansSerif", Font.BOLD, 12));
        boton.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
    }

    // borra las tarjetas y pone una por cada producto recibido
    private void cargarProductosEnGrilla(java.util.List<Producto> productos) {
        grillaCatalogo.removeAll();
        for (Producto p : productos) {
            grillaCatalogo.add(crearTarjeta(p));
        }
        grillaCatalogo.revalidate();
        grillaCatalogo.repaint();
    }

    private void agregarAlCarrito(Producto producto) {
        if (idPedidoPendiente != null) {
            return;
        }
        // el producto ahora llega desde el boton de su tarjeta
        int cantidad;
        try {
            cantidad = Integer.parseInt(campoCantidad.getText().trim());
            if (cantidad <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "La cantidad debe ser un número mayor a 0.", "Cantidad inválida",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (cantidad > producto.getStock()) {
            JOptionPane.showMessageDialog(this,
                    "La cantidad ingresada es mayor a la que existe. Solo hay " + producto.getStock() + " unidad(es) disponibles de "
                            + producto.getNombre() + ".",
                    "Cantidad inválida", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // cuenta cuantas unidades se lograron agregar de verdad, por si el stock no alcanza
        int agregadas = 0;
        for (int i = 0; i < cantidad; i++) {
            if (!carrito.agregarProducto(producto)) {
                break;
            }
            agregadas++;
        }
        temporizador.reiniciar();

        if (agregadas == 0) {
            JOptionPane.showMessageDialog(this, "No hay stock suficiente para ese producto.", "Stock insuficiente",
                    JOptionPane.WARNING_MESSAGE);
        }

        campoCantidad.setText("1");
        actualizarVista();
    }

    private void comprarProductos() {
        if (carrito.getProductos().isEmpty()) {
            JOptionPane.showMessageDialog(ventanaActiva(), "El carrito está vacío.", "Compra",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (idPedidoPendiente != null) {
            return;
        }
        if (clienteSocket == null || !clienteSocket.estaConectado()) {
            JOptionPane.showMessageDialog(ventanaActiva(),
                    "Conéctate al servidor ADMIN para confirmar y registrar tu pedido.",
                    "Sin conexión con ADMIN", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Cupon cuponCompra = carrito.getCupon();
        String codigoCupon = "";
        if (cuponCompra != null) {
            Cupon cuponVigente = gestorCupones.buscar(cuponCompra.getCodigo());
            String motivo = cuponVigente == null ? "El cupón ya no está disponible."
                    : cuponVigente.validar();
            if (motivo != null) {
                quitarCupon();
                JOptionPane.showMessageDialog(ventanaActiva(), motivo, "Cupón no disponible",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            codigoCupon = cuponVigente.getCodigo();
        }

        String modalidad = comboModalidadEntrega == null ? Despacho.RETIRO_TIENDA
                : String.valueOf(comboModalidadEntrega.getSelectedItem());
        String receptor = "";
        String calle = "";
        String comuna = "";
        String region = "";
        if (Despacho.DESPACHO_DOMICILIO.equals(modalidad)) {
            TarifaEnvio tarifa = obtenerTarifaSeleccionada();
            if (tarifa == null) {
                JOptionPane.showMessageDialog(ventanaActiva(),
                        "No hay regiones de envío configuradas.", "Envío no disponible",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            receptor = campoNombreReceptor.getText().trim();
            calle = campoDireccionEnvio.getText().trim();
            comuna = campoComunaEnvio.getText().trim();
            region = tarifa.getRegion();
            Despacho despacho = new Despacho();
            despacho.configurarDespachoDomicilio(new Direccion(receptor, calle, comuna, region),
                    tarifa, carrito.calcularSubtotalNeto(), gestorEnvios.getMontoMinimoGratis());
            String errorDespacho = despacho.validar();
            if (errorDespacho != null) {
                JOptionPane.showMessageDialog(ventanaActiva(), errorDespacho,
                        "Datos de despacho incompletos", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        String nombreCompleto = usuario == null ? "Invitado" : usuario.getNombre() + " " + usuario.getApellido();
        try {
            java.util.Map<String, Integer> cantidades = new java.util.LinkedHashMap<>();
            for (Producto producto : carrito.getProductos()) {
                cantidades.put(producto.getId(), carrito.getCantidad(producto.getId()));
            }
            idPedidoPendiente = clienteSocket.registrarPedido(nombreCompleto,
                    usuario == null ? "" : usuario.getRut(),
                    usuario == null ? "" : usuario.getCorreo(), cantidades, codigoCupon,
                    modalidad, receptor, calle, comuna, region);
            temporizador.detener();
            botonComprarCarrito.setEnabled(false);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(ventanaActiva(), ex.getMessage(),
                    "No se pudo enviar el pedido", JOptionPane.ERROR_MESSAGE);
        }
    }

    
    public void actualizarVista() {

        // Sincroniza catálogo, carrito y totales con los datos actuales de la compra.
        sincronizarDespachoCarrito();
        // vuelve a armar las tarjetas con lo que hay en inventario
        cargarProductosEnGrilla(inventario.getListaProductos());

        // Actualiza el contador del carrito
        int cantidadTotal = 0;

        for (Producto p : carrito.getProductos()) {
            cantidadTotal += carrito.getCantidad(p.getId());
    }

        if (botonCarrito != null) {
            botonCarrito.setText("Carrito (" + cantidadTotal + ")");
        }
        if (cantidadProductosCarrito != null) {
            cantidadProductosCarrito.setText(cantidadTotal + (cantidadTotal == 1 ? " producto" : " productos"));
        }
        boolean carritoTieneProductos = !carrito.getProductos().isEmpty();
        if (botonComprarCarrito != null) {
            botonComprarCarrito.setEnabled(carritoTieneProductos && idPedidoPendiente == null);
        }
        if (botonVaciarCarrito != null) {
            botonVaciarCarrito.setEnabled(carritoTieneProductos && idPedidoPendiente == null);
        }
        if (botonQuitarUnidadCarrito != null) {
            botonQuitarUnidadCarrito.setEnabled(carritoTieneProductos && idPedidoPendiente == null);
        }

        // Actualiza la tabla solo si fue creada al abrir el carrito
        if (modeloCarrito != null) {
            modeloCarrito.setRowCount(0);

            for (Producto p : carrito.getProductos()) {
                modeloCarrito.addRow(new Object[]{
                    p.getNombre(),
                    carrito.getCantidad(p.getId()),
                    formatearPrecio(carrito.calcularSubtotal(p.getId()))
                });
            }
        }
        actualizarListaDeseosCarrito();

        double costoEnvio = calcularCostoEnvioActual();
        if (valorSubtotalCarrito != null && valorOfertaCarrito != null
                && valorCuponCarrito != null && valorNetoCarrito != null && valorIVACarrito != null) {
            valorSubtotalCarrito.setText(formatearPrecio(carrito.calcularSubtotalCarrito()));
            valorOfertaCarrito.setText(formatearPrecio(carrito.calcularDescuentoOferta()));
            valorCuponCarrito.setText(formatearPrecio(carrito.calcularDescuentoCupon()));
            valorNetoCarrito.setText(formatearPrecio(carrito.calcularSubtotalNeto()));
            if (valorEnvioCarrito != null) {
                boolean esDespacho = comboModalidadEntrega != null
                        && "Despacho a domicilio".equals(comboModalidadEntrega.getSelectedItem());
                if (!esDespacho || carrito.getProductos().isEmpty()) {
                    valorEnvioCarrito.setText("$0");
                } else {
                    valorEnvioCarrito.setText(costoEnvio == 0 ? "$0 (Gratis)" : formatearPrecio(costoEnvio));
                }
            }
            valorIVACarrito.setText(formatearPrecio(carrito.calcularIVA()));
        }
        if (labelTotal != null) {
            labelTotal.setText(formatearPrecio(carrito.calcularTotal()));
        }
        actualizarInfoPlazoEnvio();
        if (contenidoCarrito != null && tarjetasCarrito != null) {
            tarjetasCarrito.show(contenidoCarrito,
                    carrito.getProductos().isEmpty() ? "vacio" : "productos");
        }
    }

    private void recargarRegionesEnvio() {
        if (comboRegionEnvio == null) {
            return;
        }
        Object seleccionPrevia = comboRegionEnvio.getSelectedItem();
        comboRegionEnvio.removeAllItems();
        for (TarifaEnvio t : gestorEnvios.getTarifas()) {
            comboRegionEnvio.addItem(t.getRegion());
        }
        if (seleccionPrevia != null) {
            comboRegionEnvio.setSelectedItem(seleccionPrevia);
        }
    }

    private TarifaEnvio obtenerTarifaSeleccionada() {
        if (comboRegionEnvio == null || comboRegionEnvio.getSelectedItem() == null) {
            return null;
        }
        String region = comboRegionEnvio.getSelectedItem().toString();
        for (TarifaEnvio t : gestorEnvios.getTarifas()) {
            if (t.getRegion().equalsIgnoreCase(region)) {
                return t;
            }
        }
        return null;
    }

    private double calcularCostoEnvioActual() {
        sincronizarDespachoCarrito();
        return carrito.calcularEnvio();
    }

    private void sincronizarDespachoCarrito() {
        if (comboModalidadEntrega == null
                || !Despacho.DESPACHO_DOMICILIO.equals(comboModalidadEntrega.getSelectedItem())) {
            carrito.getDespacho().configurarRetiroEnTienda();
            return;
        }
        TarifaEnvio tarifa = obtenerTarifaSeleccionada();
        if (tarifa == null) {
            carrito.getDespacho().configurarRetiroEnTienda();
            return;
        }
        Direccion direccion = new Direccion(
                campoNombreReceptor == null ? "" : campoNombreReceptor.getText(),
                campoDireccionEnvio == null ? "" : campoDireccionEnvio.getText(),
                campoComunaEnvio == null ? "" : campoComunaEnvio.getText(),
                tarifa.getRegion());
        carrito.configurarDespacho(direccion, tarifa, gestorEnvios.getMontoMinimoGratis());
    }

    private void actualizarInfoPlazoEnvio() {
        if (labelPlazoEnvio == null || comboModalidadEntrega == null) {
            return;
        }
        if (!"Despacho a domicilio".equals(comboModalidadEntrega.getSelectedItem())) {
            labelPlazoEnvio.setText("Retiro disponible hoy en tienda.");
            return;
        }
        TarifaEnvio tarifa = obtenerTarifaSeleccionada();
        if (tarifa == null) {
            labelPlazoEnvio.setText("Sin regiones de envío disponibles.");
            return;
        }
        LocalDate fechaEstimada = sumarDiasHabiles(LocalDate.now(), tarifa.getDiasHabiles());
        String fechaTexto = fechaEstimada.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        double minimoGratis = gestorEnvios.getMontoMinimoGratis();
        String extraGratis = "";
        if (minimoGratis > 0 && carrito.calcularSubtotalNeto() >= minimoGratis) {
            extraGratis = " — ¡Envío GRATIS aplicado!";
        } else if (minimoGratis > 0) {
            extraGratis = " (Gratis desde " + formatearPrecio(minimoGratis) + ")";
        }
        labelPlazoEnvio.setText("Plazo: " + tarifa.getDiasHabiles()
                + " días hábiles (aprox. " + fechaTexto + ")" + extraGratis);
    }

    private LocalDate sumarDiasHabiles(LocalDate inicio, int diasHabiles) {
        LocalDate fecha = inicio;
        int agregados = 0;
        while (agregados < diasHabiles) {
            fecha = fecha.plusDays(1);
            DayOfWeek dia = fecha.getDayOfWeek();
            if (dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY) {
                agregados++;
            }
        }
        return fecha;
    }
    // consulta los pedidos centralizados en ADMIN y recibe los cambios de estado por socket
    private void mostrarMisPedidos() {
        if (usuario == null) {
            JOptionPane.showMessageDialog(this, "Inicia sesión para ver tus pedidos.");
            return;
        }
        if (clienteSocket == null || !clienteSocket.estaConectado()) {
            JOptionPane.showMessageDialog(this, "Conéctate al servidor ADMIN para consultar tus pedidos.");
            return;
        }

        JDialog ventanaPedidos = new JDialog(this, "Mis pedidos", true);
        ventanaPedidos.setSize(750, 400);
        ventanaPedidos.setLocationRelativeTo(this);
        ventanaPedidos.setLayout(new BorderLayout(10, 10));
        ventanaPedidos.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        modeloMisPedidos = new DefaultTableModel(
                new Object[]{"Ticket", "Fecha", "Productos", "Total", "Estado"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tablaPedidos = new JTable(modeloMisPedidos);
        tablaPedidos.setRowHeight(26);
        estadoMisPedidos = new JLabel("  Cargando tus pedidos desde ADMIN...");
        estadoMisPedidos.setForeground(TEXTO_CLARO);
        ventanaPedidos.add(new JScrollPane(tablaPedidos), BorderLayout.CENTER);
        ventanaPedidos.add(estadoMisPedidos, BorderLayout.SOUTH);
        ventanaPedidos.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                modeloMisPedidos = null;
                estadoMisPedidos = null;
            }
        });
        try {
            clienteSocket.solicitarPedidos(usuario.getCorreo());
        } catch (IOException ex) {
            estadoMisPedidos.setText(ex.getMessage());
        }
        ventanaPedidos.setVisible(true);
    }

    private void actualizarPedidoEnTabla(String[] pedido) {
        if (modeloMisPedidos == null || pedido.length != 5) {
            return;
        }
        for (int fila = 0; fila < modeloMisPedidos.getRowCount(); fila++) {
            if (pedido[0].equals(modeloMisPedidos.getValueAt(fila, 0))) {
                for (int columna = 1; columna < pedido.length; columna++) {
                    modeloMisPedidos.setValueAt(pedido[columna], fila, columna);
                }
                return;
            }
        }
        modeloMisPedidos.addRow(pedido);
    }

    private void completarCompra(String idSolicitud, String[] recibo) {
        if (!idSolicitud.equals(idPedidoPendiente) || recibo.length != 10) {
            return;
        }
        String codigoCupon = carrito.getCupon() == null ? "" : carrito.getCupon().getCodigo();
        idPedidoPendiente = null;
        ticketPedidoActivo = recibo[0];
        carrito.finalizarCompra();
        temporizador.reiniciar();
        if (campoCupon != null) {
            campoCupon.setText("");
        }
        if (campoNombreReceptor != null) {
            campoNombreReceptor.setText("");
            campoDireccionEnvio.setText("");
            campoComunaEnvio.setText("");
        }
        if (comboModalidadEntrega != null) {
            comboModalidadEntrega.setSelectedItem(Despacho.RETIRO_TIENDA);
        }
        actualizarVista();

        double subtotal = Double.parseDouble(recibo[1]);
        double descuentoOferta = Double.parseDouble(recibo[2]);
        double descuentoCupon = Double.parseDouble(recibo[3]);
        double envio = Double.parseDouble(recibo[4]);
        double iva = Double.parseDouble(recibo[5]);
        double total = Double.parseDouble(recibo[6]);
        String comprobante = "Pedido: " + recibo[0]
                + "\nEstado: " + EstadoPedido.PENDIENTE.getTexto()
                + "\nSubtotal: " + formatearPrecio(subtotal)
                + "\nDescuento por oferta: -" + formatearPrecio(descuentoOferta)
                + (codigoCupon.isEmpty() ? "" : "\nCupón " + codigoCupon
                        + ": -" + formatearPrecio(descuentoCupon))
                + "\nSubtotal neto: " + formatearPrecio(subtotal - descuentoOferta - descuentoCupon)
                + "\nEnvío: " + formatearPrecio(envio)
                + "\nIVA (19%): " + formatearPrecio(iva)
                + "\nTotal: " + formatearPrecio(total)
                + "\nEntrega: " + recibo[7]
                + "\nDirección: " + recibo[8]
                + "\nFecha estimada: " + recibo[9];
        if (usuario != null && clienteSocket != null) {
            try {
                clienteSocket.solicitarPedidos(usuario.getCorreo());
            } catch (IOException ex) {
                System.err.println("No se pudo actualizar la lista de pedidos: " + ex.getMessage());
            }
        }
        JOptionPane.showMessageDialog(ventanaActiva(), comprobante, "Compra confirmada",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void aplicarCupon() {
        if (carrito.getProductos().isEmpty()) {
            JOptionPane.showMessageDialog(ventanaActiva(), "Agrega productos antes de aplicar un cupón.",
                    "Carrito vacío", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String codigo = campoCupon.getText().trim();
        Cupon cupon = gestorCupones.buscar(codigo);
        String motivo = carrito.aplicarCupon(cupon);
        if (motivo != null) {
            Cupon cuponActual = carrito.getCupon();
            campoCupon.setText(cuponActual == null ? "" : cuponActual.getCodigo());
            JOptionPane.showMessageDialog(ventanaActiva(), motivo, "Cupón no disponible",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        campoCupon.setText(cupon.getCodigo());
        actualizarVista();
        JOptionPane.showMessageDialog(ventanaActiva(),
                "Cupón aplicado. Ahorras "
                        + formatearPrecio(carrito.calcularDescuentoCupon()) + ".",
                "Descuento aplicado", JOptionPane.INFORMATION_MESSAGE);
    
    }

    private void quitarCupon() {
        carrito.quitarCupon();
        if (campoCupon != null) {
            campoCupon.setText("");
        }
        actualizarVista();
    }

    private void conectarConAdmin() {
        if (conexionEnCurso) {
            JOptionPane.showMessageDialog(this, "Ya se está intentando conectar con ADMIN.",
                    "Conexión en curso", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String ipAdmin = solicitarIpAdmin();
        if (ipAdmin == null) {
            return;
        }
        if (clienteSocket != null) {
            clienteSocket.close();
        }

        ClienteTiendaSocket[] referenciaCliente = new ClienteTiendaSocket[1];
        ClienteTiendaSocket nuevoCliente = new ClienteTiendaSocket(new ClienteTiendaSocket.Escucha() {
            private boolean sincronizacionInicial = true;

            @Override
            public void alConectar() {
                SwingUtilities.invokeLater(() -> {
                    sincronizacionInicial = false;
                    java.util.prefs.Preferences.userNodeForPackage(VentanaUsuario.class)
                            .put("ipAdmin", ipAdmin);
                    if (usuario != null) {
                        try {
                            referenciaCliente[0].identificarUsuario(usuario.getCorreo());
                        } catch (IOException ex) {
                            System.err.println("No se pudo identificar al usuario con ADMIN: "
                                    + ex.getMessage());
                        }
                    }
                });
            }

            @Override
            public void alActualizarProducto(Producto producto) {
                SwingUtilities.invokeLater(() -> {
                    int reservado = carrito.getCantidad(producto.getId());
                    Producto disponible = new Producto(producto.getId(), producto.getNombre(),
                            producto.getPrecio(), Math.max(0, producto.getStock() - reservado),
                            producto.getCategoria());
                    int stockAnterior = inventario.aplicarActualizacionRemota(disponible);
                    actualizarVista();
                    if (!sincronizacionInicial && stockAnterior == 0 && disponible.getStock() > 0) {
                        JOptionPane.showMessageDialog(VentanaUsuario.this,
                                "Hay stock disponible de " + disponible.getNombre() + ".",
                                "Reposición disponible", JOptionPane.INFORMATION_MESSAGE);
                    }
                });
            }

            @Override
            public void alActualizarOfertas(java.util.List<Oferta> ofertas) {
                SwingUtilities.invokeLater(() -> {
                    gestorOfertas.reemplazarTodas(ofertas);
                    actualizarVista();
                });
            }

            @Override
            public void alActualizarCupones(java.util.List<Cupon> cupones) {
                SwingUtilities.invokeLater(() -> gestorCupones.reemplazarTodos(cupones));
            }

            @Override
            public void alActualizarEnvios(java.util.List<TarifaEnvio> tarifas, double minimoGratis) {
                SwingUtilities.invokeLater(() -> {
                    gestorEnvios.reemplazarConfiguracion(tarifas, minimoGratis);
                    recargarRegionesEnvio();
                    actualizarVista();
                });
            }

            @Override
            public void alEliminarProducto(String idProducto) {
                SwingUtilities.invokeLater(() -> {
                    inventario.eliminarProductoRemoto(idProducto);
                    actualizarVista();
                });
            }

            @Override
            public void alRespuestaIA(String idConsulta, String respuesta) {
                SwingUtilities.invokeLater(() -> {
                    if (idConsulta.equals(idConsultaChatGeneral)) {
                        areaChat.append("Gemini: " + respuesta + System.lineSeparator());
                        historialChatGemini.append("Cliente: ").append(mensajePendienteGeneral)
                                .append("\nAsistente: ").append(respuesta).append('\n');
                        estadoChat.setText("Asistente de productos");
                        mostrarRecomendacionesGemini(respuesta);
                        idConsultaChatGeneral = null;
                        mensajePendienteGeneral = null;
                        botonEnviarChat.setEnabled(true);
                        campoMensajeChat.setEnabled(true);
                        campoMensajeChat.requestFocusInWindow();
                    } else if (idConsulta.equals(idConsultaChatProducto)) {
                        if (areaChatProducto != null) {
                            areaChatProducto.append("Asistente: " + respuesta
                                    + System.lineSeparator());
                            mostrarRecomendacionesGemini(respuesta);
                        }
                        if (historialChatProducto != null
                                && preguntaPendienteProducto != null) {
                            historialChatProducto.append("Cliente: ")
                                    .append(preguntaPendienteProducto)
                                    .append("\nAsistente: ").append(respuesta).append('\n');
                        }
                        idConsultaChatProducto = null;
                        if (botonEnviarProducto != null) {
                            botonEnviarProducto.setEnabled(true);
                        }
                        if (campoPreguntaProducto != null) {
                            campoPreguntaProducto.setEnabled(true);
                            campoPreguntaProducto.requestFocusInWindow();
                        }
                    }
                });
            }

            @Override
            public void alErrorIA(String idConsulta, String error) {
                SwingUtilities.invokeLater(() -> {
                    if (idConsulta.equals(idConsultaChatGeneral)) {
                        finalizarConsultaGeneral(error, true);
                        idConsultaChatGeneral = null;
                        mensajePendienteGeneral = null;
                    } else if (idConsulta.equals(idConsultaChatProducto)) {
                        if (areaChatProducto != null) {
                            areaChatProducto.append("Error: " + error
                                    + System.lineSeparator());
                        }
                        idConsultaChatProducto = null;
                        if (botonEnviarProducto != null) {
                            botonEnviarProducto.setEnabled(true);
                        }
                        if (campoPreguntaProducto != null) {
                            campoPreguntaProducto.setEnabled(true);
                        }
                    }
                });
            }

            @Override
            public void alPedidoRegistrado(String idSolicitud, String[] comprobante) {
                SwingUtilities.invokeLater(() -> completarCompra(idSolicitud, comprobante));
            }

            @Override
            public void alErrorPedido(String idSolicitud, String error) {
                SwingUtilities.invokeLater(() -> {
                    if (!idSolicitud.equals(idPedidoPendiente)) {
                        return;
                    }
                    idPedidoPendiente = null;
                    if (botonComprarCarrito != null) {
                        botonComprarCarrito.setEnabled(!carrito.getProductos().isEmpty());
                    }
                    actualizarVista();
                    JOptionPane.showMessageDialog(VentanaUsuario.this, error,
                            "No se pudo registrar el pedido", JOptionPane.WARNING_MESSAGE);
                });
            }

            @Override
            public void alPedidoCliente(String[] pedido) {
                SwingUtilities.invokeLater(() -> actualizarPedidoEnTabla(pedido));
            }

            @Override
            public void alPedidosClienteCargados() {
                SwingUtilities.invokeLater(() -> {
                    if (estadoMisPedidos != null && modeloMisPedidos != null) {
                        estadoMisPedidos.setText(modeloMisPedidos.getRowCount() == 0
                                ? "No tienes pedidos registrados." : "Tus pedidos se sincronizan con ADMIN.");
                    }
                });
            }

            @Override
            public void alEstadoPedido(String ticket, String estado) {
                SwingUtilities.invokeLater(() -> {
                    boolean encontrado = false;
                    if (modeloMisPedidos != null) {
                        for (int fila = 0; fila < modeloMisPedidos.getRowCount(); fila++) {
                            if (ticket.equals(modeloMisPedidos.getValueAt(fila, 0))) {
                                modeloMisPedidos.setValueAt(estado, fila, 4);
                                if (estadoMisPedidos != null) {
                                    estadoMisPedidos.setText("El pedido " + ticket + " cambió a " + estado + ".");
                                }
                                encontrado = true;
                                break;
                            }
                        }
                    }
                    if (ticket.equals(ticketPedidoActivo) && !encontrado) {
                        JOptionPane.showMessageDialog(VentanaUsuario.this,
                                "El pedido " + ticket + " cambió a " + estado + ".",
                                "Actualización de pedido", JOptionPane.INFORMATION_MESSAGE);
                    }
                });
            }

            @Override
            public void alReposicion(String idProducto, String nombreProducto, int stock) {
                SwingUtilities.invokeLater(() -> {
                    if (usuario != null) {
                        GestorIntereses.eliminarRegistro("suscripciones.csv",
                                usuario.getCorreo(), idProducto);
                    }
                    JOptionPane.showMessageDialog(VentanaUsuario.this,
                            nombreProducto + " ya está disponible. Stock actual: " + stock + ".",
                            "Producto repuesto", JOptionPane.INFORMATION_MESSAGE);
                    actualizarVista();
                });
            }

            @Override
            public void alBajaDePrecio(String idProducto, String nombreProducto,
                                       double precioAnterior, double precioNuevo) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(VentanaUsuario.this,
                            nombreProducto + " bajó de " + formatearPrecio(precioAnterior)
                                    + " a " + formatearPrecio(precioNuevo) + ".",
                            "Baja de precio", JOptionPane.INFORMATION_MESSAGE);
                    actualizarVista();
                });
            }

            @Override
            public void alDesconectar(IOException error) {
                SwingUtilities.invokeLater(() -> {
                    if (clienteSocket == referenciaCliente[0]) {
                        clienteSocket = null;
                        JOptionPane.showMessageDialog(VentanaUsuario.this,
                                "Se perdió la conexión con ADMIN: " + error.getMessage(),
                                "Conexión interrumpida", JOptionPane.WARNING_MESSAGE);
                    }
                });
            }
        });
        referenciaCliente[0] = nuevoCliente;
        clienteSocket = nuevoCliente;
        conexionEnCurso = true;

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                nuevoCliente.conectar(ipAdmin, ServidorTiendaSocket.PUERTO_PREDETERMINADO);
                return null;
            }

            @Override
            protected void done() {
                conexionEnCurso = false;
                try {
                    get();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    nuevoCliente.close();
                    if (clienteSocket == nuevoCliente) {
                        clienteSocket = null;
                    }
                    JOptionPane.showMessageDialog(VentanaUsuario.this,
                            "Se interrumpió la conexión con ADMIN.",
                            "Error de conexión", JOptionPane.ERROR_MESSAGE);
                } catch (java.util.concurrent.ExecutionException ex) {
                    nuevoCliente.close();
                    if (clienteSocket == nuevoCliente) {
                        clienteSocket = null;
                    }
                    Throwable causa = ex.getCause();
                    String detalle = causa == null || causa.getMessage() == null
                            ? ex.getMessage() : causa.getMessage();
                    JOptionPane.showMessageDialog(VentanaUsuario.this,
                            "No se pudo conectar con ADMIN: " + detalle,
                            "Error de conexión", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private String solicitarIpAdmin() {
        String ipGuardada = java.util.prefs.Preferences.userNodeForPackage(VentanaUsuario.class)
                .get("ipAdmin", "");
        JTextField campoIp = new JTextField(ipGuardada, 16);
        JPanel formulario = new JPanel(new BorderLayout(8, 8));
        formulario.add(new JLabel("<html>Ingresa la IPv4 del equipo que ejecuta ADMIN.<br>"
                + "ADMIN actúa como servidor; no ingreses la IP de este equipo.</html>"),
                BorderLayout.NORTH);
        JPanel filaIp = new JPanel(new BorderLayout(8, 0));
        filaIp.add(new JLabel("IP de ADMIN:"), BorderLayout.WEST);
        filaIp.add(campoIp, BorderLayout.CENTER);
        formulario.add(filaIp, BorderLayout.CENTER);
        formulario.add(new JLabel("Si cancelas, podrás seguir usando el catálogo sin sincronizar."),
                BorderLayout.SOUTH);

        while (true) {
            int opcion = JOptionPane.showConfirmDialog(this, formulario, "Conectar con ADMIN",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (opcion != JOptionPane.OK_OPTION) {
                return null;
            }
            String ipAdmin = campoIp.getText().trim();
            if (esIpv4Valida(ipAdmin)) {
                return ipAdmin;
            }
            JOptionPane.showMessageDialog(this, "Ingresa una dirección IPv4 válida.",
                    "IP no válida", JOptionPane.WARNING_MESSAGE);
        }
    }

    private static boolean esIpv4Valida(String direccion) {
        String[] partes = direccion.split("\\.", -1);
        if (partes.length != 4) {
            return false;
        }
        for (String parte : partes) {
            if (parte.isEmpty() || !parte.matches("\\d{1,3}")) {
                return false;
            }
            int octeto = Integer.parseInt(parte);
            if (octeto > 255) {
                return false;
            }
        }
        return true;
    }


    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new VentanaUsuario().setVisible(true));
    }
}
