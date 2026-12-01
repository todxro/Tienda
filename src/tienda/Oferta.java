package tienda;

import java.time.LocalDate;

// Modelo de oferta temporal: objetivo producto/categoría, tipo, valor y vigencia.
public final class Oferta {
    public static final String PRODUCTO = "PRODUCTO";
    public static final String CATEGORIA = "CATEGORIA";
    public static final String PRECIO_FIJO = "PRECIO_FIJO";
    public static final String PORCENTAJE = "PORCENTAJE";

    private final String tipoObjetivo;
    private final String objetivo;
    private final String tipoOferta;
    private final double valor;
    private final LocalDate fechaInicio;
    private final LocalDate fechaFin;

    public Oferta(String tipoObjetivo, String objetivo, String tipoOferta, double valor,
                  LocalDate fechaInicio, LocalDate fechaFin) {
        this.tipoObjetivo = tipoObjetivo == null ? "" : tipoObjetivo.trim().toUpperCase(java.util.Locale.ROOT);
        this.objetivo = objetivo == null ? "" : objetivo.trim();
        this.tipoOferta = tipoOferta == null ? "" : tipoOferta.trim().toUpperCase(java.util.Locale.ROOT);
        this.valor = valor;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        validar();
    }

    private void validar() {
        if ((!PRODUCTO.equals(tipoObjetivo) && !CATEGORIA.equals(tipoObjetivo))
                || objetivo.isEmpty()
                || (PRODUCTO.equals(tipoObjetivo) && !PRECIO_FIJO.equals(tipoOferta))
                || (CATEGORIA.equals(tipoObjetivo) && !PORCENTAJE.equals(tipoOferta))
                || !Double.isFinite(valor) || valor <= 0
                || (PORCENTAJE.equals(tipoOferta) && valor > 100)
                || fechaInicio == null || fechaFin == null || fechaFin.isBefore(fechaInicio)) {
            throw new IllegalArgumentException("Los datos de la oferta no son válidos.");
        }
    }

    public String getTipoObjetivo() { return tipoObjetivo; }
    public String getObjetivo() { return objetivo; }
    public String getTipoOferta() { return tipoOferta; }
    public double getValor() { return valor; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }

    public boolean estaVigente(LocalDate fecha) {
        return !fecha.isBefore(fechaInicio) && !fecha.isAfter(fechaFin);
    }

    public boolean aplicaA(Producto producto) {
        if (PRODUCTO.equals(tipoObjetivo)) {
            return producto.getId().equalsIgnoreCase(objetivo);
        }
        return producto.getCategoria().equalsIgnoreCase(objetivo);
    }

    public double obtenerPrecio(Producto producto) {
        if (PRECIO_FIJO.equals(tipoOferta)) {
            return Math.min(producto.getPrecio(), valor);
        }
        return producto.getPrecio() * (1 - valor / 100);
    }

    public String toCSV() {
        return escapar(tipoObjetivo) + "," + escapar(objetivo) + "," + escapar(tipoOferta) + ","
                + valor + "," + fechaInicio + "," + fechaFin;
    }

    public static Oferta desdeCSV(String linea) {
        java.util.List<String> campos = separarCSV(linea);
        if (campos.size() != 6) {
            throw new IllegalArgumentException("La fila de oferta debe tener seis campos.");
        }
        return new Oferta(campos.get(0), campos.get(1), campos.get(2),
                Double.parseDouble(campos.get(3)), LocalDate.parse(campos.get(4)),
                LocalDate.parse(campos.get(5)));
    }

    private static String escapar(String valor) {
        if (valor.contains(",") || valor.contains("\"") || valor.contains("\n") || valor.contains("\r")) {
            return "\"" + valor.replace("\"", "\"\"") + "\"";
        }
        return valor;
    }

    private static java.util.List<String> separarCSV(String linea) {
        java.util.List<String> campos = new java.util.ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < linea.length(); i++) {
            char actual = linea.charAt(i);
            if (actual == '"') {
                if (entreComillas && i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                    campo.append('"');
                    i++;
                } else {
                    entreComillas = !entreComillas;
                }
            } else if (actual == ',' && !entreComillas) {
                campos.add(campo.toString().trim());
                campo.setLength(0);
            } else {
                campo.append(actual);
            }
        }
        campos.add(campo.toString().trim());
        return campos;
    }
}
