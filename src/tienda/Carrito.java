package tienda;

import java.util.ArrayList;

// Índice: 6-70 reserva y retiro de unidades; 75-119 consulta de productos;
// 124-166 cupones y despacho; 168-214 descuentos, envío, IVA y total;
// 217-243 finalización y vaciado del carrito.
public class Carrito {

// productos que fueron agregados
private ArrayList<Producto> productos;
// cantidad de cada producto
private ArrayList<Integer> cantidades;
// cupon aplicado al carrito, null si no hay
private Cupon cupon;
private Despacho despacho;
private GestorOfertas gestorOfertas;

public Carrito() {
    // inicia las listas del carrito
    productos = new ArrayList<>();
    cantidades = new ArrayList<>();
    despacho = new Despacho();
}

// agrega un producto al carrito    
public boolean agregarProducto(Producto producto) {

    // verifica que el producto exista
    if (producto == null) {
        return false;
    }

    // busca si el producto ya esta en el carrito
    for (int i = 0; i < productos.size(); i++) {

        if (productos.get(i).getId().equalsIgnoreCase(producto.getId())) {

            int cantidadActual = cantidades.get(i);

            // evita superar el stock disponible
            if (producto.getStock() <= 0) {
                return false;
            }

            // Reserva una unidad y aumenta la cantidad asociada al producto.
            cantidades.set(i, cantidadActual + 1);
            producto.setStock(producto.getStock() - 1);

            return true;
        }
    }

    // verifica el stock antes de agregar un producto nuevo
    if (producto.getStock() <= 0) {
        return false;
    }
    // Agrega el producto por primera vez y reserva su primera unidad.
    productos.add(producto);
    cantidades.add(1);
    producto.setStock(producto.getStock() - 1);

    return true;
}
// quita una unidad del producto y la devuelve al stock
public void quitarUnidad(int posicion) {
    productos.get(posicion).setStock(productos.get(posicion).getStock() + 1);
    if (cantidades.get(posicion) == 1) {
        productos.remove(posicion);
        cantidades.remove(posicion);
    } else {
        cantidades.set(posicion, cantidades.get(posicion) - 1);
    }
}

// entrega los productos del carrito
public ArrayList<Producto> getProductos() {
    return productos;
}


// busca la cantidad de un producto por su id
public int getCantidad(String id) {

    for (int i = 0; i < productos.size(); i++) {

        if (productos.get(i).getId().equalsIgnoreCase(id)) {

            return cantidades.get(i);
        }
    }

    return 0;
}


// calcula el subtotal de un producto
public double calcularSubtotal(String id) {

    for (int i = 0; i < productos.size(); i++) {

        if (productos.get(i).getId().equalsIgnoreCase(id)) {

            Producto producto = productos.get(i);

            return obtenerPrecio(producto) * cantidades.get(i);
        }
    }

    return 0;
}

public void setGestorOfertas(GestorOfertas gestorOfertas) {
    this.gestorOfertas = gestorOfertas;
}

public double obtenerPrecio(Producto producto) {
    return gestorOfertas == null ? producto.getPrecio() : gestorOfertas.obtenerPrecio(producto);
}


// tasa de iva en chile es de 19%
private static final double TASA_IVA = 0.19;

// suma los subtotales de todos los productos del carrito, sin IVA
public double calcularSubtotalCarrito() {

    double subtotal = 0;

    for (int i = 0; i < productos.size(); i++) {

        double subtotalProducto = productos.get(i).getPrecio()
                * cantidades.get(i);

        subtotal += subtotalProducto;
    }

    return subtotal;
}

// aplica un cupon al carrito, devuelve null si se pudo o el motivo si no
public String aplicarCupon(Cupon nuevo) {
    if (nuevo == null) {
        return "El cupón no existe.";
    }
    if (productos.isEmpty()) {
        return "Agrega productos al carrito antes de usar un cupón.";
    }
    String motivo = nuevo.validar();
    if (motivo != null) {
        return motivo;
    }
    cupon = nuevo;
    return null;
}

// quita el cupon del carrito
public void quitarCupon() {
    cupon = null;
}

// entrega el cupon aplicado, o null si no hay
public Cupon getCupon() {
    return cupon;
}
public Despacho getDespacho() {
    return despacho;
}
// monto que se descuenta del subtotal, 0 si no hay cupon
public double calcularDescuento() {
    return calcularDescuentoOferta() + calcularDescuentoCupon();
}

public double calcularDescuentoOferta() {
    double descuento = 0;
    for (int i = 0; i < productos.size(); i++) {
        Producto producto = productos.get(i);
        descuento += (producto.getPrecio() - obtenerPrecio(producto)) * cantidades.get(i);
    }
    return Math.max(0, descuento);
}

public double calcularSubtotalConOfertas() {
    return Math.max(0, calcularSubtotalCarrito() - calcularDescuentoOferta());
}

public double calcularDescuentoCupon() {
    return cupon == null ? 0 : cupon.calcularDescuento(calcularSubtotalConOfertas());
}

// subtotal despues de restar el descuento, base para el IVA
public double calcularSubtotalNeto() {
    return Math.max(0, calcularSubtotalConOfertas() - calcularDescuentoCupon());
}

public double calcularEnvio() {
    return despacho == null ? 0 : despacho.calcularCosto(calcularSubtotalNeto());
}

public void configurarDespacho(Direccion direccion, TarifaEnvio tarifa, double minimoEnvioGratis) {
    if (direccion == null || tarifa == null) {
        despacho.configurarRetiroEnTienda();
        return;
    }
    despacho.configurarDespachoDomicilio(direccion, tarifa, calcularSubtotalNeto(), minimoEnvioGratis);
}

// calcula el monto de IVA sobre el subtotal neto
public double calcularIVA() {
return (calcularSubtotalNeto() + calcularEnvio()) * TASA_IVA;
}

// calcula el precio total del carrito (subtotal neto + IVA)
public double calcularTotal() {
return calcularSubtotalNeto() + calcularEnvio() + calcularIVA();
}

// finaliza la compra y descuenta el stock
public boolean finalizarCompra() {

    // El stock ya se reservó al agregar; al finalizar solo se vacían las listas.
    productos.clear();
    cantidades.clear();
    cupon = null;
    despacho.configurarRetiroEnTienda();    

    return true;
}

// vacia el carrito sin modificar el stock
public void vaciarCarrito() {

    for (int i = 0; i < productos.size(); i++) {

        Producto producto = productos.get(i);
        int cantidad = cantidades.get(i);

        producto.setStock(producto.getStock() + cantidad);
    }

    productos.clear();
    cantidades.clear();
    cupon = null;
    despacho.configurarRetiroEnTienda();
 }
}