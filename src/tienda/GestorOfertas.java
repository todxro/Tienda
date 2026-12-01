package tienda;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Índice: carga y persistencia en ofertas.csv; vigencia y prioridad producto/categoría;
// CRUD de ofertas temporales.
public class GestorOfertas {
    private static final Path ARCHIVO = Path.of("ofertas.csv");
    private static final String ENCABEZADO = "tipoObjetivo,objetivo,tipoOferta,valor,fechaInicio,fechaFin";

    private final List<Oferta> ofertas = new ArrayList<>();

    public GestorOfertas() throws IOException {
        cargar();
    }

    public GestorOfertas(List<Oferta> iniciales) {
        ofertas.addAll(iniciales);
    }

    public synchronized void cargar() throws IOException {
        ofertas.clear();
        if (!Files.exists(ARCHIVO)) {
            return;
        }
        List<String> lineas = Files.readAllLines(ARCHIVO, StandardCharsets.UTF_8);
        for (int i = 1; i < lineas.size(); i++) {
            if (lineas.get(i).isBlank()) {
                continue;
            }
            try {
                ofertas.add(Oferta.desdeCSV(lineas.get(i)));
            } catch (RuntimeException ex) {
                throw new IOException("La oferta en la línea " + (i + 1) + " no es válida.", ex);
            }
        }
    }

    public synchronized List<Oferta> getOfertas() {
        return new ArrayList<>(ofertas);
    }

    public synchronized void reemplazarTodas(List<Oferta> nuevas) {
        ofertas.clear();
        ofertas.addAll(nuevas);
    }

    public synchronized double obtenerPrecio(Producto producto) {
        LocalDate hoy = LocalDate.now();
        Oferta ofertaProducto = null;
        Oferta ofertaCategoria = null;
        for (Oferta oferta : ofertas) {
            if (!oferta.estaVigente(hoy) || !oferta.aplicaA(producto)) {
                continue;
            }
            if (Oferta.PRODUCTO.equals(oferta.getTipoObjetivo())) {
                ofertaProducto = oferta;
            } else {
                ofertaCategoria = oferta;
            }
        }
        Oferta elegida = ofertaProducto == null ? ofertaCategoria : ofertaProducto;
        return elegida == null ? producto.getPrecio() : elegida.obtenerPrecio(producto);
    }

    public synchronized void agregar(Oferta nueva) throws IOException {
        for (Oferta existente : ofertas) {
            if (existente.getTipoObjetivo().equals(nueva.getTipoObjetivo())
                    && existente.getObjetivo().equalsIgnoreCase(nueva.getObjetivo())
                    && !nueva.getFechaInicio().isAfter(existente.getFechaFin())
                    && !existente.getFechaInicio().isAfter(nueva.getFechaFin())) {
                throw new IllegalArgumentException("Ya existe una oferta con fechas que se superponen para ese objetivo.");
            }
        }
        ofertas.add(nueva);
        guardar();
    }

    public synchronized void eliminar(int indice) throws IOException {
        if (indice < 0 || indice >= ofertas.size()) {
            throw new IllegalArgumentException("Selecciona una oferta válida.");
        }
        ofertas.remove(indice);
        guardar();
    }

    private void guardar() throws IOException {
        List<String> lineas = new ArrayList<>();
        lineas.add(ENCABEZADO);
        for (Oferta oferta : ofertas) {
            lineas.add(oferta.toCSV());
        }
        Files.write(ARCHIVO, lineas, StandardCharsets.UTF_8);
    }
}
