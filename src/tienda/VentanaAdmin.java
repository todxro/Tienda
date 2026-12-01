package tienda;
 
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;

 
 
/*
 * ÍNDICE DE VentanaAdmin
 * - Líneas 64-468: constructor, navegación y construcción de paneles.
 * - Líneas 469-517: selección y carga de imágenes.
 * - Líneas 518-635: historial de ventas, estados y cancelación.
 * - Líneas 636-768: administración de cupones y ofertas temporales.
 * - Líneas 769-844: tarifas de envío y monto mínimo gratis.
 * - Líneas 845-920: estilos y utilidades de formularios.
 * - Líneas 921-1007: agregar, editar y eliminar productos.
 * - Líneas 1008-1178: refresco de tarjetas e interfaz de inventario.
 * - Líneas 1193-1219: clase auxiliar y punto de entrada main.
 */
public class VentanaAdmin extends JFrame {
    private static final Color AZUL = new Color(50, 116, 174);
    private static final Color AZUL_MARINO = new Color(22, 50, 78);
    private static final Color AMARILLO = new Color(242, 184, 75);
    private static final Color DORADO = AMARILLO;
    private static final Color FONDO = new Color(241, 244, 248);
    private static final Color SUPERFICIE = Color.WHITE;
    private static final Color TEXTO = new Color(31, 41, 55);
    private static final Color TEXTO_CLARO = new Color(82, 101, 121);
    private static final Color MARFIL = Color.WHITE;
    private final Inventario inventario;
    private final JPanel panelTarjetasProductos;
    private String productoSeleccionadoId;
    private final JTextField txtNombre;
    private final JTextField txtPrecio;
    private final JTextField txtCantidad;
    private final JTextField txtCategoria;
    private final CardLayout disenoVistas;
    private final JPanel panelVistas;
    private final DefaultTableModel modeloVentas;
    private final DefaultTableModel modeloCupones;
    private final DefaultTableModel modeloOfertas;
    private final GestorEnvios gestorEnvios;
    private final DefaultTableModel modeloTarifas;
    private final JTextField txtMontoMinimoGratis;
    private final ServidorTiendaSocket servidorSocket;
    private JTable tablaPedidosActiva;
    private JComboBox<String> comboClientesDeseos;
    private JPanel grillaTarjetasDeseosAdmin;
    private JLabel resumenClienteDeseos;
    private GraficoProductosDeseos panelGraficoDeseos;
    private final java.util.Map<String, java.util.List<String>> mapaDeseosPorCorreo = new java.util.LinkedHashMap<>();
    private final java.util.Map<String, String> mapaNombresUsuarios = new java.util.HashMap<>();
    

    public VentanaAdmin() {
        inventario = new Inventario();
        gestorEnvios = new GestorEnvios();
        servidorSocket = new ServidorTiendaSocket(inventario);
        setTitle("Panel Administrador - Tienda");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                servidorSocket.close();
            }
        });
        getContentPane().setBackground(FONDO);
        setLayout(new BorderLayout(14, 14));
 
        // El inventario se presenta en tarjetas para mostrar las fotos de los productos.
        panelTarjetasProductos = new PanelTarjetasProductos();
        panelTarjetasProductos.setLayout(new GridLayout(0, 3, 14, 14));
        panelTarjetasProductos.setBackground(FONDO);
        panelTarjetasProductos.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
 
        txtNombre = new JTextField();
        txtPrecio = new JTextField();
        txtCantidad = new JTextField();
        txtCategoria = new JTextField();
 
        // Formulario lateral para agregar, editar, borrar y consultar productos.
        JPanel panelControles = new JPanel(new GridBagLayout());
        panelControles.setBackground(SUPERFICIE);
        panelControles.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelControles.setPreferredSize(new Dimension(265, 0));
        agregarCampo(panelControles, "Nombre:", txtNombre, 0);
        agregarCampo(panelControles, "Precio:", txtPrecio, 1);
        agregarCampo(panelControles, "Cantidad:", txtCantidad, 2);
        agregarCampo(panelControles, "Categoría:", txtCategoria, 3);
 
        JButton btnAgregar = new JButton("Agregar producto");
        JButton btnActualizar = new JButton("Actualizar producto");
        JButton btnBorrar = new JButton("Borrar seleccionado");
        JButton btnValorTotal = new JButton("Ver valor total");
        JButton btnCargarImagen = new JButton("Cargar imagen");
        agregarBoton(panelControles, btnAgregar, 4);
        agregarBoton(panelControles, btnActualizar, 5);
        agregarBoton(panelControles, btnBorrar, 6);
        agregarBoton(panelControles, btnValorTotal, 7);
        agregarBoton(panelControles, btnCargarImagen, 8);
        btnCargarImagen.addActionListener(e -> seleccionarImagenProducto());
 
        JPanel panelStock = new JPanel(new BorderLayout(12, 12));
        panelStock.setBackground(FONDO);
        panelStock.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JScrollPane scrollProductos = new JScrollPane(panelTarjetasProductos);
        scrollProductos.setBorder(BorderFactory.createEmptyBorder());
        scrollProductos.getViewport().setBackground(FONDO);
        scrollProductos.getVerticalScrollBar().setUnitIncrement(16);
        scrollProductos.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                actualizarColumnasTarjetas(scrollProductos.getViewport().getExtentSize().width);
            }
        });
        panelStock.add(crearEncabezado("Inventario", "Administra productos, precios y existencias."),
            BorderLayout.NORTH);
        panelStock.add(scrollProductos, BorderLayout.CENTER);
        panelStock.add(panelControles, BorderLayout.WEST);
 
        // Las vistas de stock y ventas comparten el espacio central de la ventana.
        modeloVentas = new DefaultTableModel(
                new Object[] { "Ticket", "Fecha", "RUT", "Cliente", "Correo", "Productos",
                        "Subtotal", "Envío", "IVA", "Total", "Cupón", "Descuento",
                        "Desc. oferta", "Desc. cupón", "Modalidad", "Dirección", "Estado" }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTabbedPane pestañasPedidos = new JTabbedPane();
        pestañasPedidos.addTab("Todos", crearTablaPedidos(null));
        for (EstadoPedido estado : EstadoPedido.values()) {
            pestañasPedidos.addTab(estado.getTexto(), crearTablaPedidos(estado));
        }
        tablaPedidosActiva = obtenerTablaPedidos(pestañasPedidos);
        pestañasPedidos.addChangeListener(e -> tablaPedidosActiva = obtenerTablaPedidos(pestañasPedidos));
        JPanel panelVentas = new JPanel(new BorderLayout(12, 12));
        panelVentas.setBackground(FONDO);
        panelVentas.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        panelVentas.add(crearEncabezado("Ventas", "Consulta el historial de ventas de la tienda."),
        BorderLayout.NORTH);
        panelVentas.add(pestañasPedidos, BorderLayout.CENTER);
        JButton btnAvanzarEstado = new JButton("Avanzar estado");
        estilizarBotonStock(btnAvanzarEstado);
        btnAvanzarEstado.addActionListener(e -> avanzarEstadoSeleccionado(tablaPedidosActiva));
        JButton btnCancelarPedido = new JButton("Cancelar pedido");
        estilizarBotonStock(btnCancelarPedido);
        btnCancelarPedido.addActionListener(e -> cancelarPedidoSeleccionado(tablaPedidosActiva));
        JPanel barraVentas = new JPanel(new BorderLayout());
        barraVentas.setBackground(FONDO);
        JPanel accionesPedido = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        accionesPedido.setBackground(FONDO);
        accionesPedido.add(btnAvanzarEstado);
        accionesPedido.add(btnCancelarPedido);
        barraVentas.add(accionesPedido, BorderLayout.EAST);
        
        panelVentas.add(barraVentas, BorderLayout.SOUTH);
 
        modeloCupones = new DefaultTableModel(
                new Object[] { "Código", "Tipo", "Descuento", "Vencimiento", "Usos realizados / máximos" }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tablaCupones = new JTable(modeloCupones);
        tablaCupones.setAutoCreateRowSorter(true);
        tablaCupones.setRowHeight(28);
        tablaCupones.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        tablaCupones.getTableHeader().setBackground(AZUL_MARINO);
        tablaCupones.getTableHeader().setForeground(MARFIL);
        tablaCupones.setBackground(SUPERFICIE);
        tablaCupones.setForeground(TEXTO_CLARO);
        tablaCupones.setSelectionBackground(DORADO);
        tablaCupones.setSelectionForeground(TEXTO);
        tablaCupones.setGridColor(AZUL);
        JScrollPane scrollCupones = new JScrollPane(tablaCupones);
        scrollCupones.getViewport().setBackground(SUPERFICIE);
        JButton btnNuevoCupon = new JButton("Agregar cupón");
        estilizarBotonStock(btnNuevoCupon);
        btnNuevoCupon.addActionListener(e -> agregarCupon());
        JPanel encabezadoCupones = new JPanel(new BorderLayout());
        encabezadoCupones.setBackground(FONDO);
        JLabel tituloCupones = new JLabel("Cupones disponibles para clientes");
        tituloCupones.setFont(new Font("SansSerif", Font.BOLD, 18));
        tituloCupones.setForeground(TEXTO);
        encabezadoCupones.add(tituloCupones, BorderLayout.WEST);
        encabezadoCupones.add(btnNuevoCupon, BorderLayout.EAST);
        JPanel panelCupones = new JPanel(new BorderLayout(12, 12));
        panelCupones.setBackground(FONDO);
        panelCupones.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelCupones.add(encabezadoCupones, BorderLayout.NORTH);
        panelCupones.add(scrollCupones, BorderLayout.CENTER);

        modeloOfertas = new DefaultTableModel(
                new Object[] { "Objetivo", "Producto / categoría", "Tipo de oferta",
                        "Valor", "Desde", "Hasta" }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tablaOfertas = new JTable(modeloOfertas);
        tablaOfertas.setAutoCreateRowSorter(true);
        tablaOfertas.setRowHeight(28);
        tablaOfertas.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        tablaOfertas.getTableHeader().setBackground(AZUL_MARINO);
        tablaOfertas.getTableHeader().setForeground(MARFIL);
        tablaOfertas.setBackground(SUPERFICIE);
        tablaOfertas.setForeground(TEXTO_CLARO);
        tablaOfertas.setSelectionBackground(DORADO);
        tablaOfertas.setSelectionForeground(TEXTO);
        tablaOfertas.setGridColor(AZUL);
        JPanel encabezadoOfertas = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        encabezadoOfertas.setBackground(FONDO);
        JButton btnNuevaOferta = new JButton("Crear oferta temporal");
        JButton btnEliminarOferta = new JButton("Eliminar oferta");
        estilizarBotonStock(btnNuevaOferta);
        estilizarBotonStock(btnEliminarOferta);
        btnNuevaOferta.addActionListener(e -> agregarOferta());
        btnEliminarOferta.addActionListener(e -> eliminarOferta(tablaOfertas));
        encabezadoOfertas.add(btnNuevaOferta);
        encabezadoOfertas.add(btnEliminarOferta);
        JPanel panelOfertas = new JPanel(new BorderLayout(12, 12));
        panelOfertas.setBackground(FONDO);
        panelOfertas.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelOfertas.add(crearEncabezado("Ofertas temporales",
                "Define precios de oferta por producto o descuentos para una categoría completa."),
                BorderLayout.NORTH);
        panelOfertas.add(new JScrollPane(tablaOfertas), BorderLayout.CENTER);
        panelOfertas.add(encabezadoOfertas, BorderLayout.SOUTH);
        modeloTarifas = new DefaultTableModel(
                new Object[] { "Región / Zona", "Costo envío ($)", "Plazo estimado (días hábiles)" }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tablaTarifas = new JTable(modeloTarifas);
        tablaTarifas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaTarifas.setAutoCreateRowSorter(true);
        tablaTarifas.setRowHeight(28);
        tablaTarifas.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        tablaTarifas.getTableHeader().setBackground(AZUL_MARINO);
        tablaTarifas.getTableHeader().setForeground(MARFIL);
        tablaTarifas.setBackground(SUPERFICIE);
        tablaTarifas.setForeground(TEXTO_CLARO);
        tablaTarifas.setSelectionBackground(DORADO);
        tablaTarifas.setSelectionForeground(TEXTO);
        tablaTarifas.setGridColor(AZUL);

        JTextField txtRegion = new JTextField();
        JTextField txtCostoEnvio = new JTextField();
        JTextField txtDiasHabiles = new JTextField("5");
        txtMontoMinimoGratis = new JTextField(String.valueOf((int) gestorEnvios.getMontoMinimoGratis()));

        JPanel panelFormEnvio = new JPanel(new GridBagLayout());
        panelFormEnvio.setBackground(SUPERFICIE);
        panelFormEnvio.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelFormEnvio.setPreferredSize(new Dimension(295, 0));
        agregarCampo(panelFormEnvio, "Región:", txtRegion, 0);
        agregarCampo(panelFormEnvio, "Costo ($):", txtCostoEnvio, 1);
        agregarCampo(panelFormEnvio, "Días hábiles:", txtDiasHabiles, 2);

        JButton btnGuardarTarifa = new JButton("Guardar / Actualizar tarifa");
        JButton btnEliminarTarifa = new JButton("Eliminar región");
        agregarBoton(panelFormEnvio, btnGuardarTarifa, 3);
        agregarBoton(panelFormEnvio, btnEliminarTarifa, 4);

        agregarCampo(panelFormEnvio, "Envío gratis desde ($):", txtMontoMinimoGratis, 5);
        JButton btnGuardarMinimo = new JButton("Guardar mínimo envío gratis");
        agregarBoton(panelFormEnvio, btnGuardarMinimo, 6);

        tablaTarifas.getSelectionModel().addListSelectionListener(e -> {
            int fila = tablaTarifas.getSelectedRow();
            if (fila >= 0) {
                int m = tablaTarifas.convertRowIndexToModel(fila);
                txtRegion.setText(modeloTarifas.getValueAt(m, 0).toString());
                txtCostoEnvio.setText(modeloTarifas.getValueAt(m, 1).toString());
                txtDiasHabiles.setText(modeloTarifas.getValueAt(m, 2).toString());
            }
        });

        btnGuardarTarifa.addActionListener(e -> {
            try {
                String region = txtRegion.getText().trim();
                double costo = Double.parseDouble(txtCostoEnvio.getText().trim());
                int dias = Integer.parseInt(txtDiasHabiles.getText().trim());
                if (region.isEmpty() || costo < 0 || dias <= 0) {
                    throw new IllegalArgumentException();
                }
                gestorEnvios.guardarOActualizarTarifa(region, costo, dias);
                servidorSocket.publicarPromociones();
                mostrarEnvios();
                txtRegion.setText("");
                txtCostoEnvio.setText("");
                txtDiasHabiles.setText("5");
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this,
                        "Ingresa una región, un costo válido (>= 0) y días hábiles (> 0).",
                        "Datos inválidos", JOptionPane.WARNING_MESSAGE);
            }
        });

        btnEliminarTarifa.addActionListener(e -> {
            int fila = tablaTarifas.getSelectedRow();
            if (fila < 0) {
                JOptionPane.showMessageDialog(this, "Selecciona una región en la tabla.");
                return;
            }
            int m = tablaTarifas.convertRowIndexToModel(fila);
            gestorEnvios.eliminarTarifa(modeloTarifas.getValueAt(m, 0).toString());
            servidorSocket.publicarPromociones();
            mostrarEnvios();
        });

        btnGuardarMinimo.addActionListener(e -> {
            try {
                double minimo = Double.parseDouble(txtMontoMinimoGratis.getText().trim());
                if (minimo < 0) {
                    throw new IllegalArgumentException();
                }
                gestorEnvios.setMontoMinimoGratis(minimo);
                servidorSocket.publicarPromociones();
                JOptionPane.showMessageDialog(this,
                        "Envío gratis configurado para compras desde $" + Math.round(minimo),
                        "Configuración guardada", JOptionPane.INFORMATION_MESSAGE);
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, "Ingresa un monto numérico válido (>= 0).",
                        "Dato inválido", JOptionPane.WARNING_MESSAGE);
            }
        });

        JScrollPane scrollTarifas = new JScrollPane(tablaTarifas);
        scrollTarifas.getViewport().setBackground(SUPERFICIE);
        JPanel panelEnvios = new JPanel(new BorderLayout(12, 12));
        panelEnvios.setBackground(FONDO);
        panelEnvios.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        panelEnvios.add(crearEncabezado("Envíos", "Configura tarifas por región, plazos y envío gratis."),
                BorderLayout.NORTH);
        panelEnvios.add(scrollTarifas, BorderLayout.CENTER);
        panelEnvios.add(panelFormEnvio, BorderLayout.WEST);

        disenoVistas = new CardLayout();
        panelVistas = new JPanel(disenoVistas);
        panelVistas.add(panelStock, "stock");
        panelVistas.add(panelVentas, "ventas");
        panelVistas.add(panelCupones, "cupones");
        panelVistas.add(panelOfertas, "ofertas");
        panelVistas.add(panelEnvios, "envios");
        panelVistas.add(crearPanelDeseosAdmin(), "deseos");
        JLabel tituloAdmin = new JLabel("<html>TIENDA<br><b>ADMINISTRACIÓN</b></html>");
        tituloAdmin.setFont(new Font("SansSerif", Font.PLAIN, 18));
        tituloAdmin.setForeground(MARFIL);
        tituloAdmin.setBorder(BorderFactory.createEmptyBorder(8, 4, 20, 4));
        JButton btnStock = new JButton("Stock");
        JButton btnVentas = new JButton("Ventas");
        JButton btnCupones = new JButton("Cupones");
        JButton btnOfertas = new JButton("Ofertas");
        JButton btnEnvios = new JButton("Envíos");
        JButton btnDeseos = new JButton("Lista de deseos");
        JButton btnTiempo = new JButton("Tiempo de caja");
        agregarBoton(panelControles, btnTiempo, 9);
        btnTiempo.addActionListener(e -> {
            String r = JOptionPane.showInputDialog(this, "Minutos para expirar el carrito (minimo 2):");
            try {
                if (r == null) return;
                if (Integer.parseInt(r.trim()) < 2) {
                    JOptionPane.showMessageDialog(this, "No se puede poner menor a 2 minutos");
                    return;
                }
                java.nio.file.Files.writeString(java.nio.file.Path.of("tiempo_caja.txt"), r.trim());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Numero invalido");
            }
        });

        JPanel barraNavegacion = new JPanel(new BorderLayout(0, 18));
        barraNavegacion.setPreferredSize(new Dimension(205, 0));
        barraNavegacion.setBorder(BorderFactory.createEmptyBorder(18, 14, 18, 14));
        barraNavegacion.setBackground(AZUL_MARINO);
        estilizarBotonNavegacion(btnStock);
        estilizarBotonNavegacion(btnVentas);
        estilizarBotonNavegacion(btnCupones);
        estilizarBotonNavegacion(btnOfertas);
        estilizarBotonNavegacion(btnEnvios);
        estilizarBotonNavegacion(btnDeseos);
        JPanel accionesNavegacion = new JPanel();
        accionesNavegacion.setLayout(new BoxLayout(accionesNavegacion, BoxLayout.Y_AXIS));
        accionesNavegacion.setBackground(AZUL_MARINO);
        accionesNavegacion.add(btnStock);
        accionesNavegacion.add(Box.createVerticalStrut(8));
        accionesNavegacion.add(btnVentas);
        accionesNavegacion.add(Box.createVerticalStrut(8));
        accionesNavegacion.add(btnCupones);
        accionesNavegacion.add(Box.createVerticalStrut(8));
        accionesNavegacion.add(btnOfertas);
        accionesNavegacion.add(Box.createVerticalStrut(8));
        accionesNavegacion.add(btnEnvios);
        accionesNavegacion.add(Box.createVerticalStrut(8));
        accionesNavegacion.add(btnDeseos);
        barraNavegacion.add(tituloAdmin, BorderLayout.NORTH);
        barraNavegacion.add(accionesNavegacion, BorderLayout.CENTER);
        btnStock.addActionListener(e -> {
            inventario.recargarDesdeArchivo();
            refrescarTarjetas();
            disenoVistas.show(panelVistas, "stock");
        });
        btnVentas.addActionListener(e -> mostrarVentas());
        btnCupones.addActionListener(e -> mostrarCupones());
        btnOfertas.addActionListener(e -> mostrarOfertas());
        btnEnvios.addActionListener(e -> mostrarEnvios());
        btnDeseos.addActionListener(e -> mostrarDeseosAdmin());
        add(barraNavegacion, BorderLayout.WEST);
        add(panelVistas, BorderLayout.CENTER);
 
        btnAgregar.addActionListener(e -> agregarProducto());
        btnActualizar.addActionListener(e -> actualizarProducto());
        btnBorrar.addActionListener(e -> borrarProducto());
        btnValorTotal.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Valor total del inventario: $" + inventario.calcularValorTotalInventario()));
 
        refrescarTarjetas();
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        try {
            servidorSocket.iniciar();
            System.out.println("Servidor de tienda escuchando en el puerto "
                    + servidorSocket.getPuerto() + ".");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo iniciar el servidor en el puerto " + servidorSocket.getPuerto()
                            + ": " + ex.getMessage(),
                    "Error al iniciar servidor", JOptionPane.ERROR_MESSAGE);
        }
    }
 
    private void seleccionarImagenProducto() {
        String id = idSeleccionado();
        if (id == null) {
            JOptionPane.showMessageDialog(this, "Selecciona una tarjeta de producto.",
                    "Falta selección", JOptionPane.WARNING_MESSAGE);
            return;
        }
 
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Seleccionar imagen del producto " + id);
        selector.setFileFilter(new FileNameExtensionFilter(
                "Imágenes (PNG, JPG, JPEG, GIF, BMP)", "png", "jpg", "jpeg", "gif", "bmp"));
        if (selector.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
 
        File imagenSeleccionada = selector.getSelectedFile();
        File carpetaImagenes = new File("imagenes");
        File destino = new File(carpetaImagenes, id + ".png");
        try {
            if (!carpetaImagenes.isDirectory() && !carpetaImagenes.mkdirs()) {
                throw new IOException("No se pudo crear la carpeta de imágenes.");
            }
 
            java.awt.image.BufferedImage imagen = ImageIO.read(imagenSeleccionada);
            if (imagen == null) {
                throw new IOException("El archivo seleccionado no contiene una imagen válida.");
            }
            if (destino.exists()) {
                int respuesta = JOptionPane.showConfirmDialog(this,
                        "El producto ya tiene una imagen. ¿Quieres reemplazarla?",
                        "Reemplazar imagen", JOptionPane.YES_NO_OPTION);
                if (respuesta != JOptionPane.YES_OPTION) {
                    return;
                }
            }
            if (!ImageIO.write(imagen, "png", destino)) {
                throw new IOException("No se pudo guardar la imagen en formato PNG.");
            }
 
            refrescarTarjetas();
            JOptionPane.showMessageDialog(this, "Imagen guardada para el producto " + id + ".",
                    "Imagen cargada", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo cargar la imagen: " + ex.getMessage(),
                    "Error al cargar imagen", JOptionPane.ERROR_MESSAGE);
        }
    }
 
    private void mostrarVentas() {
        // Recarga el historial y cambia la tarjeta visible a la tabla de ventas.
        modeloVentas.setRowCount(0);
 
        try {
            for (String[] venta : new GestorVentas().obtenerTodasLasVentas()) {
                modeloVentas.addRow(new Object[] {
                        venta[0], venta[1], venta[2], venta[3], venta[4], venta[5],
                        "$" + venta[6], "$" + venta[12], "$" + venta[7], "$" + venta[8],
                        venta[9], venta[9].isEmpty() ? "" : "$" + venta[10],
                        "$" + venta[16], "$" + venta[17], venta[13], venta[14],
                        EstadoPedido.desdeTexto(venta[11]).getTexto()
                });
            }
        } catch (java.io.IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudieron cargar las ventas: " + ex.getMessage(),
                    "Error al cargar ventas", JOptionPane.ERROR_MESSAGE);
            return;
        }
 
        disenoVistas.show(panelVistas, "ventas");
    }

    private JScrollPane crearTablaPedidos(EstadoPedido filtro) {
        JTable tabla = new JTable(modeloVentas);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(modeloVentas);
        tabla.setRowSorter(sorter);
        if (filtro != null) {
            sorter.setRowFilter(RowFilter.regexFilter(
                    "(?i)^" + java.util.regex.Pattern.quote(filtro.getTexto()) + "$", 16));
        }
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tabla.setRowHeight(32);
        tabla.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        tabla.getTableHeader().setBackground(AZUL_MARINO);
        tabla.getTableHeader().setForeground(MARFIL);
        tabla.setBackground(SUPERFICIE);
        tabla.setForeground(TEXTO_CLARO);
        tabla.setSelectionBackground(DORADO);
        tabla.setSelectionForeground(TEXTO);
        tabla.setGridColor(AZUL);

        int[] anchos = {
            95, 130, 105, 150, 185, 230,
            95, 85, 85, 95, 95, 95,
            100, 100, 165, 360, 130
        };
        for (int i = 0; i < anchos.length && i < tabla.getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        tabla.getColumnModel().getColumn(5).setCellRenderer(new RenderizadorTextoMultilinea());
        tabla.getColumnModel().getColumn(15).setMinWidth(260);
        tabla.getColumnModel().getColumn(15).setCellRenderer(new RenderizadorTextoMultilinea());

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.getViewport().setBackground(SUPERFICIE);
        return scroll;
    }

    private JTable obtenerTablaPedidos(JTabbedPane pestañas) {
        JScrollPane scroll = (JScrollPane) pestañas.getSelectedComponent();
        return (JTable) scroll.getViewport().getView();
    }
 
    // pasa el pedido seleccionado al siguiente estado y recarga la tabla
    private void avanzarEstadoSeleccionado(JTable tabla) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona una venta de la tabla.", "Seguimiento",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
 
        // la tabla se puede ordenar, por eso se convierte la fila a la del modelo
        int filaModelo = tabla.convertRowIndexToModel(fila);
        String ticket = String.valueOf(modeloVentas.getValueAt(filaModelo, 0));
        String fecha = String.valueOf(modeloVentas.getValueAt(filaModelo, 1));
 
        try {
            EstadoPedido nuevo = new GestorVentas().avanzarEstado(ticket, fecha);
            if (nuevo == null) {
                JOptionPane.showMessageDialog(this, "Este pedido ya no puede avanzar de estado.",
                        "Seguimiento",
                        JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            servidorSocket.notificarEstadoPedido(ticket, fecha, nuevo);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo actualizar el estado: " + ex.getMessage(),
                    "Error al actualizar", JOptionPane.ERROR_MESSAGE);
            return;
        }
        mostrarVentas();
    }

    private void cancelarPedidoSeleccionado(JTable tabla) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona un pedido de la tabla.",
                    "Cancelar pedido", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int filaModelo = tabla.convertRowIndexToModel(fila);
        String ticket = String.valueOf(modeloVentas.getValueAt(filaModelo, 0));
        String fecha = String.valueOf(modeloVentas.getValueAt(filaModelo, 1));
        int confirmacion = JOptionPane.showConfirmDialog(this,
                "¿Cancelar el pedido " + ticket + " y devolver sus productos al inventario?",
                "Confirmar cancelación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacion != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            EstadoPedido estado = new GestorVentas().cancelarPedido(ticket, fecha, inventario);
            if (estado == null) {
                JOptionPane.showMessageDialog(this, "No se encontró el pedido seleccionado.",
                        "Cancelar pedido", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            servidorSocket.notificarEstadoPedido(ticket, fecha, estado);
            servidorSocket.publicarInventario();
            actualizarVista();
            mostrarVentas();
            JOptionPane.showMessageDialog(this, "Pedido cancelado y stock restaurado.",
                    "Pedido cancelado", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalStateException | IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "No se pudo cancelar",
                    JOptionPane.WARNING_MESSAGE);
        }
    }
 
    private void mostrarCupones() {
        try {
            modeloCupones.setRowCount(0);
            for (Cupon cupon : new GestorCupones().getCupones()) {
                String descuento = cupon.getTipo().equals(Cupon.PORCENTAJE)
                        ? cupon.getValor() + "%" : "$" + cupon.getValor();
                modeloCupones.addRow(new Object[] {
                        cupon.getCodigo(), cupon.getTipo(), descuento, cupon.getFechaVencimiento(),
                        cupon.getUsosRealizados() + " / " + cupon.getUsosMaximos()
                });
            }
            disenoVistas.show(panelVistas, "cupones");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudieron cargar los cupones: " + ex.getMessage(),
                    "Error al cargar cupones", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void mostrarOfertas() {
        try {
            modeloOfertas.setRowCount(0);
            for (Oferta oferta : new GestorOfertas().getOfertas()) {
                String valor = Oferta.PRECIO_FIJO.equals(oferta.getTipoOferta())
                        ? "$" + Math.round(oferta.getValor()) : oferta.getValor() + "%";
                modeloOfertas.addRow(new Object[] { oferta.getTipoObjetivo(), oferta.getObjetivo(),
                        oferta.getTipoOferta(), valor, oferta.getFechaInicio(), oferta.getFechaFin() });
            }
            disenoVistas.show(panelVistas, "ofertas");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudieron cargar las ofertas: " + ex.getMessage(),
                    "Error al cargar ofertas", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void agregarOferta() {
        JComboBox<String> tipoObjetivo = new JComboBox<>(new String[] { Oferta.PRODUCTO, Oferta.CATEGORIA });
        JComboBox<String> objetivo = new JComboBox<>();
        JTextField valor = new JTextField();
        JTextField fechaInicio = new JTextField(LocalDate.now().toString());
        JTextField fechaFin = new JTextField(LocalDate.now().plusDays(7).toString());

        Runnable cargarObjetivos = () -> {
            objetivo.removeAllItems();
            if (Oferta.PRODUCTO.equals(tipoObjetivo.getSelectedItem())) {
                for (Producto producto : inventario.getListaProductos()) {
                    objetivo.addItem(producto.getId() + " - " + producto.getNombre());
                }
            } else {
                java.util.Set<String> categorias = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
                for (Producto producto : inventario.getListaProductos()) {
                    categorias.add(producto.getCategoria());
                }
                for (String categoria : categorias) {
                    objetivo.addItem(categoria);
                }
            }
        };
        tipoObjetivo.addActionListener(e -> cargarObjetivos.run());
        cargarObjetivos.run();

        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBackground(FONDO);
        agregarCampo(formulario, "Aplicar a:", tipoObjetivo, 0);
        agregarCampo(formulario, "Producto / categoría:", objetivo, 1);
        agregarCampo(formulario, "Precio fijo ($) o descuento (%):", valor, 2);
        agregarCampo(formulario, "Fecha de inicio (AAAA-MM-DD):", fechaInicio, 3);
        agregarCampo(formulario, "Fecha de término (AAAA-MM-DD):", fechaFin, 4);
        int respuesta = JOptionPane.showConfirmDialog(this, formulario, "Crear oferta temporal",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (respuesta != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            String tipo = String.valueOf(tipoObjetivo.getSelectedItem());
            String seleccionado = String.valueOf(objetivo.getSelectedItem());
            String idObjetivo;
            String tipoOferta;
            double monto = Double.parseDouble(valor.getText().trim());
            if (Oferta.PRODUCTO.equals(tipo)) {
                int separador = seleccionado.indexOf(" - ");
                if (separador < 1) {
                    throw new IllegalArgumentException("Selecciona un producto válido.");
                }
                idObjetivo = seleccionado.substring(0, separador);
                tipoOferta = Oferta.PRECIO_FIJO;
                Producto producto = inventario.buscarProducto(idObjetivo);
                if (producto == null || monto <= 0 || monto >= producto.getPrecio()) {
                    throw new IllegalArgumentException(
                            "El precio de oferta debe ser mayor a 0 y menor al precio normal.");
                }
            } else {
                idObjetivo = seleccionado;
                tipoOferta = Oferta.PORCENTAJE;
                if (monto <= 0 || monto > 100) {
                    throw new IllegalArgumentException("El porcentaje debe ser mayor que 0 y no superar el 100.");
                }
            }
            LocalDate desde = LocalDate.parse(fechaInicio.getText().trim());
            LocalDate hasta = LocalDate.parse(fechaFin.getText().trim());
            if (hasta.isBefore(desde)) {
                throw new IllegalArgumentException("La fecha de término debe ser igual o posterior al inicio.");
            }
            new GestorOfertas().agregar(new Oferta(tipo, idObjetivo, tipoOferta, monto, desde, hasta));
            servidorSocket.publicarPromociones();
            mostrarOfertas();
        } catch (NumberFormatException | DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Ingresa un monto válido y fechas con formato AAAA-MM-DD.",
                    "Datos inválidos", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Datos inválidos",
                    JOptionPane.WARNING_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar la oferta: " + ex.getMessage(),
                    "Error al guardar oferta", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eliminarOferta(JTable tabla) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona una oferta para eliminar.");
            return;
        }
        int filaModelo = tabla.convertRowIndexToModel(fila);
        try {
            new GestorOfertas().eliminar(filaModelo);
            servidorSocket.publicarPromociones();
            mostrarOfertas();
        } catch (IOException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo eliminar la oferta: " + ex.getMessage(),
                    "Error al eliminar oferta", JOptionPane.ERROR_MESSAGE);
        }
    }
    private void mostrarEnvios() {
        gestorEnvios.cargar();
        modeloTarifas.setRowCount(0);
        for (TarifaEnvio t : gestorEnvios.getTarifas()) {
            modeloTarifas.addRow(new Object[] { t.getRegion(), t.getCosto(), t.getDiasHabiles() });
        }
        txtMontoMinimoGratis.setText(String.valueOf((int) gestorEnvios.getMontoMinimoGratis()));
        disenoVistas.show(panelVistas, "envios");
    }
 
    private void agregarCupon() {
        JTextField campoCodigo = new JTextField();
        JComboBox<String> campoTipo = new JComboBox<>(new String[] { "Porcentaje (%)", "Monto fijo ($)" });
        JTextField campoDescuento = new JTextField();
        JTextField campoVencimiento = new JTextField(LocalDate.now().plusMonths(1).toString());
        JTextField campoUsos = new JTextField("100");
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBackground(FONDO);
        agregarCampo(formulario, "Código:", campoCodigo, 0);
        agregarCampo(formulario, "Tipo de descuento:", campoTipo, 1);
        agregarCampo(formulario, "Descuento:", campoDescuento, 2);
        agregarCampo(formulario, "Vencimiento (AAAA-MM-DD):", campoVencimiento, 3);
        agregarCampo(formulario, "Usos máximos:", campoUsos, 4);
 
        int resultado = JOptionPane.showConfirmDialog(this, formulario, "Crear cupón",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (resultado != JOptionPane.OK_OPTION) {
            return;
        }
 
        String codigo = campoCodigo.getText().trim();
        try {
            if (!codigo.matches("[A-Za-z0-9_-]+")) {
                throw new IllegalArgumentException(
                        "El código solo puede contener letras, números, guiones y guiones bajos.");
            }
            String tipo = campoTipo.getSelectedIndex() == 0 ? Cupon.PORCENTAJE : Cupon.MONTO;
            double valor = Double.parseDouble(campoDescuento.getText().trim());
            if (!Double.isFinite(valor) || valor <= 0
                    || (tipo.equals(Cupon.PORCENTAJE) && valor > 100)) {
                throw new IllegalArgumentException(tipo.equals(Cupon.PORCENTAJE)
                        ? "El porcentaje debe ser mayor que 0 y no superar el 100."
                        : "El monto del descuento debe ser mayor que 0.");
            }
            LocalDate vencimiento = LocalDate.parse(campoVencimiento.getText().trim());
            if (vencimiento.isBefore(LocalDate.now())) {
                throw new IllegalArgumentException("La fecha de vencimiento no puede estar en el pasado.");
            }
            int usosMaximos = Integer.parseInt(campoUsos.getText().trim());
            if (usosMaximos <= 0) {
                throw new IllegalArgumentException("Los usos máximos deben ser mayores que 0.");
            }
 
            Cupon cupon = new Cupon(codigo, tipo, valor, vencimiento, usosMaximos, 0);
            if (!new GestorCupones().agregar(cupon)) {
                JOptionPane.showMessageDialog(this, "Ya existe un cupón con ese código.",
                        "Código duplicado", JOptionPane.WARNING_MESSAGE);
                return;
            }
            mostrarCupones();
            servidorSocket.publicarPromociones();
            JOptionPane.showMessageDialog(this, "El cupón " + cupon.getCodigo() + " quedó disponible para los clientes.",
                    "Cupón creado", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException | DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this,
                    "Ingresa un descuento numérico, una fecha válida (AAAA-MM-DD) y un límite de usos entero.",
                    "Datos inválidos", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Datos inválidos",
                    JOptionPane.WARNING_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar el cupón: " + ex.getMessage(),
                    "Error al guardar cupón", JOptionPane.ERROR_MESSAGE);
        }
    }
 
    private JPanel crearEncabezado(String titulo, String descripcion) {
        JPanel encabezado = new JPanel(new BorderLayout(0, 4));
        encabezado.setBackground(FONDO);
 
        JLabel etiquetaTitulo = new JLabel(titulo);
        etiquetaTitulo.setFont(new Font("SansSerif", Font.BOLD, 22));
        etiquetaTitulo.setForeground(TEXTO);
 
        JLabel etiquetaDescripcion = new JLabel(descripcion);
        etiquetaDescripcion.setFont(new Font("SansSerif", Font.PLAIN, 13));
        etiquetaDescripcion.setForeground(TEXTO_CLARO);
 
        encabezado.add(etiquetaTitulo, BorderLayout.NORTH);
        encabezado.add(etiquetaDescripcion, BorderLayout.CENTER);
        return encabezado;
    }
 
    private void estilizarBotonStock(JButton boton) {
        boton.setFont(new Font("SansSerif", Font.BOLD, 12));
        boton.setFocusPainted(false);
        boton.setBackground(DORADO);
        boton.setForeground(TEXTO);
        boton.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
    }
 
    private void estilizarBotonNavegacion(JButton boton) {
        boton.setFont(new Font("SansSerif", Font.BOLD, 13));
        boton.setFocusPainted(false);
        boton.setOpaque(true);
        boton.setBackground(new Color(33, 70, 105));
        boton.setForeground(MARFIL);
        boton.setHorizontalAlignment(JButton.LEFT);
        boton.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        boton.setPreferredSize(new Dimension(177, 38));
        boton.setMaximumSize(new Dimension(177, 38));
        boton.setAlignmentX(JButton.LEFT_ALIGNMENT);
        boton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    }
 
    private void agregarCampo(JPanel panel, String etiqueta, JComponent campo, int fila) {
        GridBagConstraints restricciones = new GridBagConstraints();
        restricciones.gridx = 0;
        restricciones.gridy = fila;
        restricciones.anchor = GridBagConstraints.WEST;
        restricciones.insets = new Insets(4, 0, 4, 0);
        JLabel etiquetaComponente = new JLabel(etiqueta);
        etiquetaComponente.setForeground(TEXTO_CLARO);
        campo.setFont(campo.getFont().deriveFont(Font.BOLD));
        campo.setBackground(SUPERFICIE);
        campo.setForeground(TEXTO_CLARO);
        if (campo instanceof JTextField) {
            ((JTextField) campo).setCaretColor(TEXTO_CLARO);
        }
        panel.add(etiquetaComponente, restricciones);
 
        restricciones.gridx = 1;
        restricciones.fill = GridBagConstraints.HORIZONTAL;
        restricciones.weightx = 1;
        panel.add(campo, restricciones);
        }
 
    private void agregarBoton(JPanel panel, JButton boton, int fila) {
        GridBagConstraints restricciones = new GridBagConstraints();
        restricciones.gridx = 0;
        restricciones.gridy = fila;
        restricciones.gridwidth = 2;
        restricciones.fill = GridBagConstraints.HORIZONTAL;
        restricciones.insets = new Insets(6, 0, 0, 0);
        boton.setFont(boton.getFont().deriveFont(Font.BOLD));
        boton.setBackground(DORADO);
        boton.setForeground(TEXTO);
        boton.setFocusPainted(false);
        boton.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        panel.add(boton, restricciones);
    }
 
    private void agregarProducto() {
        // Valida el formulario, agrega el producto al inventario y refresca la tabla.
        try {
            String nombre = txtNombre.getText().trim();
            double precio = Double.parseDouble(txtPrecio.getText().trim());
            int stock = Integer.parseInt(txtCantidad.getText().trim());
            if (nombre.isEmpty() || precio < 0 || stock < 0) {
                throw new IllegalArgumentException();
            }
 
            Producto nuevo = new Producto(inventario.generarNuevoId(), nombre, precio, stock,
                    categoriaIngresada());
            inventario.agregarProducto(nuevo);
            if (nuevo.getStock() > 0) {
                servidorSocket.notificarReposicion(nuevo.getId(), nuevo.getNombre(), 0, nuevo.getStock());
            }
            servidorSocket.publicarInventario();
            actualizarVista();
            limpiarCampos();
        } catch (IllegalArgumentException ex) {
            mostrarDatosInvalidos();
        }
    }
 
    private void actualizarProducto() {
        // Guarda los cambios usando el ID del producto seleccionado, no su nombre.
        String id = idSeleccionado();
        if (id == null) {
            mostrarSeleccion();
            return;
        }
 
        Producto anterior = inventario.buscarProducto(id);
        double precioAnterior = anterior == null ? -1 : anterior.getPrecio();
        int stockAnterior = anterior == null ? -1 : anterior.getStock();
        try {
            String nombre = txtNombre.getText().trim();
            double precio = Double.parseDouble(txtPrecio.getText().trim());
            int stock = Integer.parseInt(txtCantidad.getText().trim());
            if (anterior == null) {
                throw new IllegalArgumentException();
            }
            if (!inventario.actualizarProducto(id, nombre, precio, stock, categoriaIngresada())) {
                throw new IllegalArgumentException();
            }
            Producto actualizado = inventario.buscarProducto(id);
            servidorSocket.notificarReposicion(id, nombre, stockAnterior, stock);
            servidorSocket.notificarBajaDePrecio(id, nombre, precioAnterior, precio);
            servidorSocket.publicarInventario();
            actualizarVista();
            limpiarCampos();
        } catch (IllegalArgumentException ex) {
            mostrarDatosInvalidos();
        }
    }
 
    private void borrarProducto() {
        // Pide confirmación antes de eliminar el producto seleccionado del inventario.
        String id = idSeleccionado();
        if (id == null) {
            mostrarSeleccion();
            return;
        }
 
        int respuesta = JOptionPane.showConfirmDialog(this, "¿Borrar el producto " + id + "?",
                "Confirmar borrado", JOptionPane.YES_NO_OPTION);
        if (respuesta == JOptionPane.YES_OPTION) {
            inventario.eliminarProducto(id);
            servidorSocket.publicarInventario();
            actualizarVista();
            limpiarCampos();
        }
    }
 
    private String idSeleccionado() {
        return productoSeleccionadoId;
    }
 
    private void cargarSeleccion(Producto producto) {
        productoSeleccionadoId = producto.getId();
        txtNombre.setText(producto.getNombre());
        txtPrecio.setText(String.valueOf(producto.getPrecio()));
        txtCantidad.setText(String.valueOf(producto.getStock()));
        txtCategoria.setText(producto.getCategoria());
        actualizarEstiloSeleccionTarjetas();
    }
 
    public void actualizarVista() {
        refrescarTarjetas();
    }
 
    private void refrescarTarjetas() {
        panelTarjetasProductos.removeAll();
        boolean seleccionSigueExistiendo = false;
        for (Producto producto : inventario.getListaProductos()) {
            if (producto.getId().equals(productoSeleccionadoId)) {
                seleccionSigueExistiendo = true;
                break;
            }
        }
        if (!seleccionSigueExistiendo) {
            productoSeleccionadoId = null;
        }
 
        if (inventario.getListaProductos().isEmpty()) {
            panelTarjetasProductos.setLayout(new GridBagLayout());
            JLabel sinProductos = new JLabel("Aún no hay productos en el inventario.");
            sinProductos.setFont(new Font("SansSerif", Font.PLAIN, 16));
            sinProductos.setForeground(TEXTO_CLARO);
            panelTarjetasProductos.add(sinProductos, new GridBagConstraints());
        } else {
            panelTarjetasProductos.setLayout(new GridLayout(0, 3, 14, 14));
            for (Producto producto : inventario.getListaProductos()) {
                panelTarjetasProductos.add(crearTarjetaProducto(producto));
            }
            int anchoDisponible = panelTarjetasProductos.getParent() == null
                    ? panelTarjetasProductos.getWidth() : panelTarjetasProductos.getParent().getWidth();
            actualizarColumnasTarjetas(anchoDisponible);
        }
        panelTarjetasProductos.revalidate();
        panelTarjetasProductos.repaint();
    }
 
    private void actualizarEstiloSeleccionTarjetas() {
        for (Component componente : panelTarjetasProductos.getComponents()) {
            if (componente instanceof JPanel) {
                JPanel tarjeta = (JPanel) componente;
                String id = (String) tarjeta.getClientProperty("productoId");
                tarjeta.setBorder(crearBordeTarjeta(productoSeleccionadoId.equals(id)));
            }
        }
        panelTarjetasProductos.repaint();
    }
 
    private javax.swing.border.Border crearBordeTarjeta(boolean seleccionada) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(seleccionada ? AZUL : new Color(220, 226, 233),
                        seleccionada ? 2 : 1),
                BorderFactory.createEmptyBorder(10, 10, 10, 10));
    }
 
    private void actualizarColumnasTarjetas(int anchoDisponible) {
        if (!(panelTarjetasProductos.getLayout() instanceof GridLayout)
                || panelTarjetasProductos.getComponentCount() == 0) {
            return;
        }
        int separacion = 14;
        int anchoTarjetaMinimo = 230;
        int ancho = anchoDisponible > 0 ? anchoDisponible : anchoTarjetaMinimo * 3 + separacion * 2;
        int columnas = Math.max(1, (ancho + separacion) / (anchoTarjetaMinimo + separacion));
        GridLayout distribucion = (GridLayout) panelTarjetasProductos.getLayout();
        if (distribucion.getColumns() != columnas) {
            distribucion.setColumns(columnas);
            panelTarjetasProductos.revalidate();
        }
    }
 
    private JPanel crearTarjetaProducto(Producto producto) {
        boolean seleccionado = producto.getId().equals(productoSeleccionadoId);
        JPanel tarjeta = new JPanel(new BorderLayout(0, 10));
        tarjeta.setBackground(SUPERFICIE);
        tarjeta.putClientProperty("productoId", producto.getId());
        tarjeta.setBorder(crearBordeTarjeta(seleccionado));
        tarjeta.setPreferredSize(new Dimension(220, 240));
        tarjeta.setToolTipText("Haz clic para seleccionar este producto");
 
        JLabel imagen = new JLabel("Sin imagen", JLabel.CENTER);
        imagen.setOpaque(true);
        imagen.setBackground(FONDO);
        imagen.setForeground(TEXTO_CLARO);
        imagen.setPreferredSize(new Dimension(170, 110));
        File archivoImagen = new File("imagenes", producto.getId() + ".png");
        if (archivoImagen.isFile()) {
            try {
                java.awt.image.BufferedImage imagenOriginal = ImageIO.read(archivoImagen);
                if (imagenOriginal != null) {
                        double escala = Math.min(160.0 / imagenOriginal.getWidth(),
                            100.0 / imagenOriginal.getHeight());
                    int ancho = Math.max(1, (int) (imagenOriginal.getWidth() * escala));
                    int alto = Math.max(1, (int) (imagenOriginal.getHeight() * escala));
                    Image imagenEscalada = imagenOriginal.getScaledInstance(ancho, alto, Image.SCALE_SMOOTH);
                    imagen.setText("");
                    imagen.setIcon(new ImageIcon(imagenEscalada));
                }
            } catch (IOException ex) {
                imagen.setText("Imagen no disponible");
            }
        }
        tarjeta.add(imagen, BorderLayout.NORTH);
 
        JPanel detalles = new JPanel();
        detalles.setLayout(new BoxLayout(detalles, BoxLayout.Y_AXIS));
        detalles.setBackground(SUPERFICIE);
        JLabel id = new JLabel("ID: " + producto.getId());
        id.setFont(new Font("SansSerif", Font.PLAIN, 11));
        id.setForeground(TEXTO_CLARO);
        JLabel nombre = new JLabel(producto.getNombre());
        nombre.setFont(new Font("SansSerif", Font.BOLD, 16));
        nombre.setForeground(TEXTO);
        JLabel categoria = new JLabel("Categoría: " + producto.getCategoria());
        categoria.setFont(new Font("SansSerif", Font.PLAIN, 12));
        categoria.setForeground(TEXTO_CLARO);
        JLabel precio = new JLabel("$" + producto.getPrecio());
        precio.setFont(new Font("SansSerif", Font.BOLD, 17));
        precio.setForeground(AZUL_MARINO);
        JLabel stock = new JLabel("Stock: " + producto.getStock());
        stock.setFont(new Font("SansSerif", Font.BOLD, 12));
        stock.setForeground(producto.getStock() > 0 ? new Color(35, 130, 85) : new Color(190, 62, 62));
        int esperando = GestorIntereses.contarSuscriptores(producto.getId());
        int deseos = GestorIntereses.contarDeseos(producto.getId());
        JLabel intereses = new JLabel(esperando + " esperando reposición | " + deseos + " en deseos");
        intereses.setFont(new Font("SansSerif", Font.PLAIN, 11));
        intereses.setForeground(esperando > 0 ? new Color(190, 62, 62) : TEXTO_CLARO);
        detalles.add(id);
        detalles.add(Box.createVerticalStrut(4));
        detalles.add(nombre);
        detalles.add(Box.createVerticalStrut(4));
        detalles.add(categoria);
        detalles.add(Box.createVerticalStrut(8));
        detalles.add(precio);
        detalles.add(Box.createVerticalStrut(4));
        detalles.add(stock);
        detalles.add(Box.createVerticalStrut(4));
        detalles.add(intereses);
        tarjeta.add(detalles, BorderLayout.CENTER);
 
        MouseAdapter selector = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                cargarSeleccion(producto);
            }
        };
        agregarListenerSeleccion(tarjeta, selector);
        return tarjeta;
    }
 
    private void agregarListenerSeleccion(Component componente, MouseAdapter selector) {
        componente.addMouseListener(selector);
        componente.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (componente instanceof Container) {
            for (Component hijo : ((Container) componente).getComponents()) {
                agregarListenerSeleccion(hijo, selector);
            }
        }
    }
 
    private String categoriaIngresada() {
        String categoria = txtCategoria.getText().trim();
        return categoria.isEmpty() ? "BASE" : categoria;
    }
 
    private void limpiarCampos() {
        txtNombre.setText("");
        txtPrecio.setText("");
        txtCantidad.setText("");
        txtCategoria.setText("");
        productoSeleccionadoId = null;
        refrescarTarjetas();
    }
 
    private void mostrarSeleccion() {
        JOptionPane.showMessageDialog(this, "Selecciona una tarjeta de producto.", "Falta selección",
                JOptionPane.WARNING_MESSAGE);
    }
 
    private void mostrarDatosInvalidos() {
        JOptionPane.showMessageDialog(this,
                "Ingresa un nombre, un precio válido y una cantidad entera no negativa.",
                "Datos inválidos", JOptionPane.WARNING_MESSAGE);
    }
 
    private static class PanelTarjetasProductos extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(720, 520);
        }
 
        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 20;
        }
 
        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(20, visibleRect.height - 20);
        }
 
        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }
 
        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
    private void mostrarDeseosAdmin() {
        inventario.recargarDesdeArchivo();
        recargarVistaDeseosAdmin();
        disenoVistas.show(panelVistas, "deseos");
    }

    private JPanel crearPanelDeseosAdmin() {
        JPanel principal = new JPanel(new BorderLayout(14, 14));
        principal.setBackground(FONDO);
        principal.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel barraSuperior = new JPanel(new BorderLayout(12, 0));
        barraSuperior.setBackground(FONDO);
        barraSuperior.add(crearEncabezado("Listas de deseos",
                "Explora los productos guardados por cada cliente y el ranking de artículos más deseados."),
                BorderLayout.CENTER);

        JButton btnRefrescarDeseos = new JButton("Actualizar datos");
        estilizarBotonStock(btnRefrescarDeseos);
        btnRefrescarDeseos.addActionListener(e -> mostrarDeseosAdmin());
        JPanel envoltorioBoton = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        envoltorioBoton.setBackground(FONDO);
        envoltorioBoton.add(btnRefrescarDeseos);
        barraSuperior.add(envoltorioBoton, BorderLayout.EAST);
        principal.add(barraSuperior, BorderLayout.NORTH);

        
        JPanel panelIzquierdo = new JPanel(new BorderLayout(10, 12));
        panelIzquierdo.setBackground(SUPERFICIE);
        panelIzquierdo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 226, 233)),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));

        JPanel cabeceraCliente = new JPanel(new BorderLayout(8, 6));
        cabeceraCliente.setBackground(SUPERFICIE);

        JPanel filaCombo = new JPanel(new BorderLayout(10, 0));
        filaCombo.setBackground(SUPERFICIE);
        JLabel lblCliente = new JLabel("Cliente:");
        lblCliente.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblCliente.setForeground(TEXTO);

        comboClientesDeseos = new JComboBox<>();
        comboClientesDeseos.setBackground(SUPERFICIE);
        comboClientesDeseos.setForeground(TEXTO);
        comboClientesDeseos.setFont(new Font("SansSerif", Font.PLAIN, 13));
        comboClientesDeseos.addActionListener(e -> mostrarTarjetasClienteSeleccionado());

        filaCombo.add(lblCliente, BorderLayout.WEST);
        filaCombo.add(comboClientesDeseos, BorderLayout.CENTER);

        resumenClienteDeseos = new JLabel("Selecciona un cliente para ver sus favoritos.");
        resumenClienteDeseos.setFont(new Font("SansSerif", Font.ITALIC, 12));
        resumenClienteDeseos.setForeground(TEXTO_CLARO);

        cabeceraCliente.add(filaCombo, BorderLayout.NORTH);
        cabeceraCliente.add(resumenClienteDeseos, BorderLayout.SOUTH);
        panelIzquierdo.add(cabeceraCliente, BorderLayout.NORTH);

        grillaTarjetasDeseosAdmin = new JPanel(new GridLayout(0, 2, 12, 12));
        grillaTarjetasDeseosAdmin.setBackground(SUPERFICIE);

        JPanel envoltorioNorte = new JPanel(new BorderLayout());
        envoltorioNorte.setBackground(SUPERFICIE);
        envoltorioNorte.add(grillaTarjetasDeseosAdmin, BorderLayout.NORTH);

        JScrollPane scrollTarjetas = new JScrollPane(envoltorioNorte);
        scrollTarjetas.setBorder(BorderFactory.createEmptyBorder());
        scrollTarjetas.getViewport().setBackground(SUPERFICIE);
        scrollTarjetas.getVerticalScrollBar().setUnitIncrement(16);
        panelIzquierdo.add(scrollTarjetas, BorderLayout.CENTER);

        
        JPanel panelDerecho = new JPanel(new BorderLayout(8, 10));
        panelDerecho.setBackground(SUPERFICIE);
        panelDerecho.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 226, 233)),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));

        JPanel encabezadoGrafico = new JPanel();
        encabezadoGrafico.setBackground(SUPERFICIE);
        encabezadoGrafico.setLayout(new BoxLayout(encabezadoGrafico, BoxLayout.Y_AXIS));

        JLabel tituloGrafico = new JLabel("Ranking de productos más deseados");
        tituloGrafico.setFont(new Font("SansSerif", Font.BOLD, 16));
        tituloGrafico.setForeground(AZUL_MARINO);

        JLabel subGrafico = new JLabel("Cantidad de clientes que guardaron cada producto");
        subGrafico.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subGrafico.setForeground(TEXTO_CLARO);

        encabezadoGrafico.add(tituloGrafico);
        encabezadoGrafico.add(Box.createVerticalStrut(2));
        encabezadoGrafico.add(subGrafico);
        panelDerecho.add(encabezadoGrafico, BorderLayout.NORTH);

        panelGraficoDeseos = new GraficoProductosDeseos();
        panelDerecho.add(panelGraficoDeseos, BorderLayout.CENTER);

        JPanel centro = new JPanel(new GridBagLayout());
        centro.setBackground(FONDO);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.56;
        gbc.insets = new Insets(0, 0, 0, 8);
        centro.add(panelIzquierdo, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.44;
        gbc.insets = new Insets(0, 8, 0, 0);
        centro.add(panelDerecho, gbc);

        principal.add(centro, BorderLayout.CENTER);
        recargarVistaDeseosAdmin();
        return principal;
    }

    private void recargarVistaDeseosAdmin() {
        mapaDeseosPorCorreo.clear();
        mapaNombresUsuarios.clear();

        File archivoUsuarios = new File("usuarios.csv");
        if (archivoUsuarios.isFile()) {
            try {
                for (String linea : java.nio.file.Files.readAllLines(archivoUsuarios.toPath())) {
                    String[] partes = linea.split("[;,]");
                    for (int i = 0; i < partes.length; i++) {
                        if (partes[i].contains("@")) {
                            String correo = partes[i].trim().toLowerCase(java.util.Locale.ROOT);
                            String nombre = (partes.length >= 2
                                    ? partes[0].trim() + " " + partes[1].trim()
                                    : partes[0].trim()).trim();
                            if (!nombre.isEmpty() && !nombre.contains("@")) {
                                mapaNombresUsuarios.put(correo, nombre);
                            }
                            break;
                        }
                    }
                }
            } catch (IOException ex) {
                System.err.println("No se pudo leer usuarios.csv: " + ex.getMessage());
            }
        }

        java.util.Map<String, Integer> conteoPorProducto = new java.util.HashMap<>();
        File archivoDeseos = new File("deseos.csv");
        if (archivoDeseos.isFile()) {
            try {
                for (String linea : java.nio.file.Files.readAllLines(archivoDeseos.toPath())) {
                    String[] partes = linea.split("[;,]");
                    if (partes.length >= 2) {
                        String correo = partes[0].trim().toLowerCase(java.util.Locale.ROOT);
                        String idProducto = partes[1].trim();
                        if (correo.isEmpty() || idProducto.isEmpty()) {
                            continue;
                        }
                        java.util.List<String> lista = mapaDeseosPorCorreo.computeIfAbsent(
                                correo, k -> new java.util.ArrayList<>());
                        if (!lista.contains(idProducto)) {
                            lista.add(idProducto);
                            conteoPorProducto.put(idProducto, conteoPorProducto.getOrDefault(idProducto, 0) + 1);
                        }
                    }
                }
            } catch (IOException ex) {
                System.err.println("No se pudo leer deseos.csv: " + ex.getMessage());
            }
        }

        String seleccionPrevia = comboClientesDeseos == null ? null : (String) comboClientesDeseos.getSelectedItem();
        if (comboClientesDeseos != null) {
            comboClientesDeseos.removeAllItems();
            for (java.util.Map.Entry<String, java.util.List<String>> entry : mapaDeseosPorCorreo.entrySet()) {
                String correo = entry.getKey();
                String nombre = mapaNombresUsuarios.get(correo);
                String etiquetaCliente = (nombre == null || nombre.isEmpty())
                        ? correo
                        : nombre + " (" + correo + ")";
                int total = entry.getValue().size();
                comboClientesDeseos.addItem(etiquetaCliente + " — " + total
                        + (total == 1 ? " producto" : " productos"));
            }
            if (seleccionPrevia != null) {
                comboClientesDeseos.setSelectedItem(seleccionPrevia);
            }
            if (comboClientesDeseos.getItemCount() == 0) {
                comboClientesDeseos.addItem("Sin listas de deseos registradas");
            }
        }

        if (panelGraficoDeseos != null) {
            java.util.List<Object[]> ranking = new java.util.ArrayList<>();
            int deseosAgotados = 0;
            for (java.util.Map.Entry<String, Integer> entry : conteoPorProducto.entrySet()) {
                Producto p = inventario.buscarProducto(entry.getKey());
                String nombreProd = (p != null) ? p.getNombre() : "Producto " + entry.getKey();
                int stockProd = (p != null) ? p.getStock() : 0;
                if (stockProd == 0) {
                    deseosAgotados++;
                }
                ranking.add(new Object[] { nombreProd, entry.getValue(), stockProd });
            }
            ranking.sort((a, b) -> Integer.compare((Integer) b[1], (Integer) a[1]));
            int totalDeseos = conteoPorProducto.values().stream().mapToInt(Integer::intValue).sum();
            panelGraficoDeseos.actualizarDatos(ranking, mapaDeseosPorCorreo.size(), totalDeseos, deseosAgotados);
        }

        mostrarTarjetasClienteSeleccionado();
    }

    private void mostrarTarjetasClienteSeleccionado() {
        if (grillaTarjetasDeseosAdmin == null || comboClientesDeseos == null) {
            return;
        }
        grillaTarjetasDeseosAdmin.removeAll();

        if (mapaDeseosPorCorreo.isEmpty() || comboClientesDeseos.getSelectedIndex() < 0) {
            grillaTarjetasDeseosAdmin.setLayout(new GridBagLayout());
            JLabel vacio = new JLabel("☆ Ningún cliente tiene productos guardados en deseos todavía.");
            vacio.setFont(new Font("SansSerif", Font.PLAIN, 14));
            vacio.setForeground(TEXTO_CLARO);
            grillaTarjetasDeseosAdmin.add(vacio, new GridBagConstraints());
            resumenClienteDeseos.setText("Sin registros disponibles en deseos.csv.");
            grillaTarjetasDeseosAdmin.revalidate();
            grillaTarjetasDeseosAdmin.repaint();
            return;
        }

        int indice = comboClientesDeseos.getSelectedIndex();
        java.util.List<String> correos = new java.util.ArrayList<>(mapaDeseosPorCorreo.keySet());
        if (indice >= correos.size()) {
            return;
        }

        GestorOfertas ofertasVigentes = null;
        try {
            ofertasVigentes = new GestorOfertas();
        } catch (IOException ex) {
            System.err.println("No se pudieron cargar las ofertas: " + ex.getMessage());
        }

        String correoSeleccionado = correos.get(indice);
        java.util.List<String> idsDeseados = mapaDeseosPorCorreo.get(correoSeleccionado);
        String nombreCliente = mapaNombresUsuarios.getOrDefault(correoSeleccionado, correoSeleccionado);
        resumenClienteDeseos.setText("Mostrando " + idsDeseados.size()
                + " producto(s) guardado(s) por " + nombreCliente + ".");

        grillaTarjetasDeseosAdmin.setLayout(new GridLayout(0, 2, 12, 12));
        for (String idProd : idsDeseados) {
            Producto p = inventario.buscarProducto(idProd);
            if (p != null) {
                grillaTarjetasDeseosAdmin.add(crearTarjetaDeseoAdmin(p, ofertasVigentes));
            }
        }

        grillaTarjetasDeseosAdmin.revalidate();
        grillaTarjetasDeseosAdmin.repaint();
    }

    private JPanel crearTarjetaDeseoAdmin(Producto producto, GestorOfertas ofertasVigentes) {
        JPanel tarjeta = new JPanel(new BorderLayout(8, 8));
        tarjeta.setBackground(SUPERFICIE);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AZUL, 2),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));

        boolean sinStock = producto.getStock() <= 0;
        double precioFinal = (ofertasVigentes != null)
                ? ofertasVigentes.obtenerPrecio(producto)
                : producto.getPrecio();
        boolean enOferta = precioFinal < producto.getPrecio();
        int totalInteresados = GestorIntereses.contarDeseos(producto.getId());

        JPanel filaSuperior = new JPanel(new BorderLayout(6, 0));
        filaSuperior.setBackground(SUPERFICIE);

        JLabel lblCat = new JLabel(producto.getCategoria().toUpperCase(java.util.Locale.ROOT));
        lblCat.setFont(new Font("SansSerif", Font.BOLD, 10));
        lblCat.setForeground(TEXTO_CLARO);

        JLabel badge = new JLabel(sinStock ? "AGOTADO" : (enOferta ? "EN OFERTA" : "DISPONIBLE"));
        badge.setFont(new Font("SansSerif", Font.BOLD, 10));
        badge.setOpaque(true);
        badge.setForeground(MARFIL);
        badge.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        badge.setBackground(sinStock ? new Color(190, 62, 62)
                : (enOferta ? new Color(244, 132, 54) : new Color(35, 130, 85)));

        filaSuperior.add(lblCat, BorderLayout.WEST);
        filaSuperior.add(badge, BorderLayout.EAST);
        tarjeta.add(filaSuperior, BorderLayout.NORTH);

        JPanel cuerpo = new JPanel(new BorderLayout(10, 0));
        cuerpo.setBackground(SUPERFICIE);

        JLabel imagen = new JLabel("Sin img", SwingConstants.CENTER);
        imagen.setOpaque(true);
        imagen.setBackground(FONDO);
        imagen.setForeground(TEXTO_CLARO);
        imagen.setFont(new Font("SansSerif", Font.PLAIN, 10));
        imagen.setPreferredSize(new Dimension(68, 68));
        File archivoImagen = new File("imagenes", producto.getId() + ".png");
        if (archivoImagen.isFile()) {
            try {
                java.awt.image.BufferedImage imgOriginal = ImageIO.read(archivoImagen);
                if (imgOriginal != null) {
                    double escala = Math.min(62.0 / imgOriginal.getWidth(), 62.0 / imgOriginal.getHeight());
                    int w = Math.max(1, (int) (imgOriginal.getWidth() * escala));
                    int h = Math.max(1, (int) (imgOriginal.getHeight() * escala));
                    imagen.setText("");
                    imagen.setIcon(new ImageIcon(imgOriginal.getScaledInstance(w, h, Image.SCALE_SMOOTH)));
                }
            } catch (IOException ex) {
                imagen.setText("Sin img");
            }
        }
        cuerpo.add(imagen, BorderLayout.WEST);

        JPanel datos = new JPanel();
        datos.setLayout(new BoxLayout(datos, BoxLayout.Y_AXIS));
        datos.setBackground(SUPERFICIE);

        JLabel lblNombre = new JLabel(producto.getNombre());
        lblNombre.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblNombre.setForeground(TEXTO);

        java.text.NumberFormat formatoClp = java.text.NumberFormat.getIntegerInstance(new java.util.Locale("es", "CL"));
        String textoPrecio = enOferta
                ? "<html>$" + formatoClp.format(Math.round(precioFinal))
                        + " <font color='gray'><strike>$" + formatoClp.format(Math.round(producto.getPrecio()))
                        + "</strike></font></html>"
                : "$" + formatoClp.format(Math.round(producto.getPrecio()));
        JLabel lblPrecio = new JLabel(textoPrecio);
        lblPrecio.setFont(new Font("SansSerif", Font.BOLD, 15));
        lblPrecio.setForeground(AZUL_MARINO);

        JLabel lblStock = new JLabel(sinStock
                ? "Stock: 0 u. (requiere reposición)"
                : "Stock: " + producto.getStock() + " u.");
        lblStock.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblStock.setForeground(sinStock ? new Color(190, 62, 62) : new Color(35, 130, 85));

        JLabel lblPopularidad = new JLabel("Deseado por " + totalInteresados
                + (totalInteresados == 1 ? " cliente" : " clientes"));
        lblPopularidad.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblPopularidad.setForeground(TEXTO_CLARO);

        datos.add(lblNombre);
        datos.add(Box.createVerticalStrut(2));
        datos.add(lblPrecio);
        datos.add(Box.createVerticalStrut(2));
        datos.add(lblStock);
        datos.add(Box.createVerticalStrut(2));
        datos.add(lblPopularidad);
        cuerpo.add(datos, BorderLayout.CENTER);

        tarjeta.add(cuerpo, BorderLayout.CENTER);
        return tarjeta;
    }

    private static class GraficoProductosDeseos extends JPanel {
        private java.util.List<Object[]> ranking = java.util.Collections.emptyList();
        private int totalClientes = 0;
        private int totalDeseos = 0;
        private int productosAgotadosDeseados = 0;

        public GraficoProductosDeseos() {
            setBackground(SUPERFICIE);
        }

        public void actualizarDatos(java.util.List<Object[]> nuevoRanking, int clientes, int deseos, int agotados) {
            this.ranking = nuevoRanking;
            this.totalClientes = clientes;
            this.totalDeseos = deseos;
            this.productosAgotadosDeseados = agotados;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int ancho = getWidth();
            int alto = getHeight();

            if (ranking.isEmpty()) {
                g2.setColor(TEXTO_CLARO);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
                String msg = "Aún no hay productos deseados para graficar.";
                int w = g2.getFontMetrics().stringWidth(msg);
                g2.drawString(msg, (ancho - w) / 2, alto / 2);
                g2.dispose();
                return;
            }

            int maxItems = Math.min(ranking.size(), 8);
            int maxVotos = (Integer) ranking.get(0)[1];
            int margenIzq = 6;
            int margenDer = 10;
            int alturaPie = 52;
            int areaBarras = Math.max(180, alto - alturaPie - 12);
            int espacioFila = Math.min(54, Math.max(38, areaBarras / maxItems));
            int y = 10;

            for (int i = 0; i < maxItems; i++) {
                String nombre = (String) ranking.get(i)[0];
                int votos = (Integer) ranking.get(i)[1];
                int stock = (Integer) ranking.get(i)[2];

                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                g2.setColor(TEXTO);
                String etiqueta = (i + 1) + ". " + nombre + (stock == 0 ? "  [AGOTADO]" : "");
                g2.drawString(etiqueta, margenIzq, y + 12);

                int barraY = y + 18;
                int barraAlto = 16;
                int barraMaxAncho = Math.max(60, ancho - margenIzq - margenDer - 82);

                g2.setColor(FONDO);
                g2.fillRoundRect(margenIzq, barraY, barraMaxAncho, barraAlto, 10, 10);

                int barraAncho = Math.max(14, (int) ((double) votos / maxVotos * barraMaxAncho));
                Color colorBarra = (i == 0) ? new Color(244, 132, 54)
                        : (stock == 0 ? new Color(190, 62, 62) : (i % 2 == 1 ? AZUL_MARINO : AZUL));
                g2.setColor(colorBarra);
                g2.fillRoundRect(margenIzq, barraY, barraAncho, barraAlto, 10, 10);

                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                g2.setColor(TEXTO);
                String textoValor = votos + (votos == 1 ? " deseo" : " deseos");
                g2.drawString(textoValor, margenIzq + barraMaxAncho + 10, barraY + 13);

                y += espacioFila;
            }

            
            int yPie = alto - 38;
            g2.setColor(new Color(220, 226, 233));
            g2.drawLine(margenIzq, yPie, ancho - margenDer, yPie);

            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.setColor(AZUL_MARINO);
            g2.drawString("Clientes con deseos: " + totalClientes + "   |   Total guardados: " + totalDeseos,
                    margenIzq, yPie + 16);

            g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g2.setColor(productosAgotadosDeseados > 0 ? new Color(190, 62, 62) : TEXTO_CLARO);
            g2.drawString("Productos deseados sin stock: " + productosAgotadosDeseados,
                    margenIzq, yPie + 32);

            g2.dispose();
        }
    }

    private static class RenderizadorTextoMultilinea extends JTextArea implements TableCellRenderer {
        public RenderizadorTextoMultilinea() {
            setLineWrap(true);
            setWrapStyleWord(true);
            setOpaque(true);
            setFont(new Font("SansSerif", Font.PLAIN, 12));
            setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            String texto = value == null ? "" : value.toString();
            setText(texto);
            setToolTipText(texto.isEmpty() ? null : texto);

            if (isSelected) {
                setBackground(table.getSelectionBackground());
                setForeground(table.getSelectionForeground());
            } else {
                setBackground(table.getBackground());
                setForeground(table.getForeground());
            }

            int anchoColumna = table.getColumnModel().getColumn(column).getWidth();
            setSize(new Dimension(Math.max(anchoColumna, 220), Short.MAX_VALUE));
            int alturaNecesaria = Math.max(32, getPreferredSize().height + 6);
            if (table.getRowHeight(row) < alturaNecesaria) {
                table.setRowHeight(row, alturaNecesaria);
            }
            return this;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new VentanaAdmin().setVisible(true));
    }
}
