package com.icsm.minicientificos_android.cart;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.icsm.minicientificos_android.R;
import com.icsm.minicientificos_android.data.local.AppDatabase;
import com.icsm.minicientificos_android.data.local.entity.CartItemEntity;
import com.icsm.minicientificos_android.models.Producto;
import com.icsm.minicientificos_android.models.ProductoCatalogData;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CartManager {

    private static CartManager instance;
    private final List<CartItem> items;
    private final List<OnCartChangeListener> listeners;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private Context appContext;
    private volatile boolean isInitialized = false;

    private String codigoCuponActivo;
    private double porcentajeDescuento;
    private double montoDescuentoFijo;

    public interface OnCartChangeListener {
        void onCartChanged();
    }

    private CartManager() {
        items = new ArrayList<>();
        listeners = new ArrayList<>();
        codigoCuponActivo = null;
        porcentajeDescuento = 0.0;
        montoDescuentoFijo = 0.0;
    }

    public static synchronized CartManager getInstance() {
        if (instance == null) {
            instance = new CartManager();
        }
        return instance;
    }

    public void init(Context context) {
        if (context == null) return;
        this.appContext = context.getApplicationContext();

        if (isInitialized) return;
        synchronized (this) {
            if (isInitialized) return;
            isInitialized = true;
        }

        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<CartItemEntity> guardados = AppDatabase.getInstance(appContext)
                    .cartDao()
                    .obtenerTodosSync();

            if (guardados != null && !guardados.isEmpty()) {
                synchronized (CartManager.this) {
                    for (CartItemEntity entity : guardados) {
                        boolean yaExiste = false;
                        for (CartItem existente : items) {
                            if (existente.getProducto().getId().equals(entity.productoId)) {
                                yaExiste = true;
                                break;
                            }
                        }
                        if (!yaExiste) {
                            Producto producto = reconstruirProducto(appContext, entity);
                            items.add(new CartItem(producto, Math.max(1, entity.cantidad)));
                        }
                    }
                }
                mainHandler.post(this::notifyListeners);
            }
        });
    }

    public void addListener(OnCartChangeListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(OnCartChangeListener listener) {
        if (listener != null) {
            listeners.remove(listener);
        }
    }

    private void notifyListeners() {
        List<OnCartChangeListener> copy = new ArrayList<>(listeners);
        for (OnCartChangeListener listener : copy) {
            listener.onCartChanged();
        }
    }

    public void agregarProducto(Producto p) {
        agregarProductoConCantidad(p, 1);
    }

    public void agregarProductoConCantidad(Producto p, int cantidadAgregar) {
        if (p == null || cantidadAgregar <= 0) return;
        CartItem targetItem = null;

        synchronized (this) {
            for (CartItem item : items) {
                if (item.getProducto().getId().equals(p.getId())) {
                    item.setCantidad(item.getCantidad() + cantidadAgregar);
                    targetItem = item;
                    break;
                }
            }
            if (targetItem == null) {
                targetItem = new CartItem(p, cantidadAgregar);
                items.add(targetItem);
            }
        }

        persistirItemAsync(targetItem);
        notifyListeners();
    }

    public void quitarProducto(String productoId) {
        if (productoId == null) return;
        synchronized (this) {
            for (int i = 0; i < items.size(); i++) {
                if (items.get(i).getProducto().getId().equals(productoId)) {
                    items.remove(i);
                    break;
                }
            }
        }
        eliminarItemAsync(productoId);
        notifyListeners();
    }

    public void actualizarCantidad(String productoId, int nuevaCantidad) {
        if (productoId == null) return;
        if (nuevaCantidad <= 0) {
            quitarProducto(productoId);
            return;
        }

        CartItem updatedItem = null;
        synchronized (this) {
            for (CartItem item : items) {
                if (item.getProducto().getId().equals(productoId)) {
                    item.setCantidad(nuevaCantidad);
                    updatedItem = item;
                    break;
                }
            }
        }

        if (updatedItem != null) {
            persistirItemAsync(updatedItem);
            notifyListeners();
        }
    }

    public void vaciarCarrito() {
        synchronized (this) {
            items.clear();
        }
        vaciarTablaAsync();
        removerCupon();
    }

    public synchronized int obtenerConteoTotal() {
        int total = 0;
        for (CartItem item : items) {
            total += item.getCantidad();
        }
        return total;
    }

    public synchronized double obtenerMontoTotal() {
        double total = 0;
        for (CartItem item : items) {
            total += item.getSubtotal();
        }
        return total;
    }

    public synchronized List<CartItem> obtenerListaItems() {
        return new ArrayList<>(items);
    }

    private void persistirItemAsync(CartItem item) {
        if (appContext == null || item == null) return;
        final CartItemEntity entity = convertirAEntity(appContext, item);
        AppDatabase.databaseWriteExecutor.execute(() ->
                AppDatabase.getInstance(appContext).cartDao().insertarOActualizar(entity)
        );
    }

    private void eliminarItemAsync(String productoId) {
        if (appContext == null || productoId == null) return;
        AppDatabase.databaseWriteExecutor.execute(() ->
                AppDatabase.getInstance(appContext).cartDao().eliminarPorId(productoId)
        );
    }

    private void vaciarTablaAsync() {
        if (appContext == null) return;
        AppDatabase.databaseWriteExecutor.execute(() ->
                AppDatabase.getInstance(appContext).cartDao().vaciarTablaCarrito()
        );
    }

    public static CartItemEntity convertirAEntity(Context context, CartItem item) {
        Producto p = item.getProducto();
        String drawableName = "ic_flask";
        if (context != null && p.getDrawableResId() != 0) {
            try {
                drawableName = context.getResources().getResourceEntryName(p.getDrawableResId());
            } catch (Exception ignored) {
                drawableName = "ic_flask";
            }
        }
        return new CartItemEntity(
                p.getId(),
                p.getNombre(),
                p.getPrecio(),
                item.getCantidad(),
                p.getCategoria(),
                drawableName,
                p.getBadgeChip()
        );
    }

    public static Producto reconstruirProducto(Context context, CartItemEntity entity) {
        for (Producto p : ProductoCatalogData.getCatalog()) {
            if (p.getId().equals(entity.productoId)) {
                return p;
            }
        }

        int resId = R.drawable.ic_flask;
        if (context != null && entity.drawableName != null && !entity.drawableName.trim().isEmpty()) {
            int resolved = context.getResources().getIdentifier(
                    entity.drawableName, "drawable", context.getPackageName()
            );
            if (resolved != 0) {
                resId = resolved;
            }
        }

        return new Producto(
                entity.productoId,
                entity.nombre != null ? entity.nombre : "Producto Científico",
                "Producto oficial Mini Científicos.",
                entity.precioUnitario,
                entity.categoria != null ? entity.categoria : "Accesorios",
                50,
                resId,
                null,
                entity.badgeChip
        );
    }

    // ==========================================
    // MOTOR OFICIAL DE CUPONES (FASE 4)
    // ==========================================

    public boolean aplicarCupon(String codigo) {
        if (codigo == null) return false;
        String codigoLimpio = codigo.trim().toUpperCase(Locale.US);

        if (codigoLimpio.equals("MINI10")) {
            codigoCuponActivo = "MINI10";
            porcentajeDescuento = 0.10; // 10%
            montoDescuentoFijo = 0.0;
            notifyListeners();
            return true;
        } else if (codigoLimpio.equals("CIENCIA20")) {
            codigoCuponActivo = "CIENCIA20";
            porcentajeDescuento = 0.20; // 20%
            montoDescuentoFijo = 0.0;
            notifyListeners();
            return true;
        } else if (codigoLimpio.equals("EXPLORADOR15")) {
            codigoCuponActivo = "EXPLORADOR15";
            porcentajeDescuento = 0.15; // 15%
            montoDescuentoFijo = 0.0;
            notifyListeners();
            return true;
        }

        return false;
    }

    public void removerCupon() {
        codigoCuponActivo = null;
        porcentajeDescuento = 0.0;
        montoDescuentoFijo = 0.0;
        notifyListeners();
    }

    public String getCodigoCuponActivo() {
        return codigoCuponActivo;
    }

    public double obtenerDescuentoCalculado() {
        if (codigoCuponActivo == null) return 0.0;
        double subtotal = obtenerMontoTotal();
        double descuento = (subtotal * porcentajeDescuento) + montoDescuentoFijo;
        return Math.min(subtotal, descuento);
    }

    public double obtenerTotalConDescuento() {
        double subtotal = obtenerMontoTotal();
        double descuento = obtenerDescuentoCalculado();
        return Math.max(0.0, subtotal - descuento);
    }
}
