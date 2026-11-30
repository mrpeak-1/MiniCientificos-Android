package com.icsm.minicientificos_android.data.local.entity;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import com.icsm.minicientificos_android.R;
import com.icsm.minicientificos_android.models.Producto;
import com.icsm.minicientificos_android.models.ProductoCatalogData;

import java.util.HashMap;
import java.util.Map;

@Entity(tableName = "productos_tienda")
public class ProductoEntity {

    @PrimaryKey
    @NonNull
    public String id = "";

    public String name;
    public String description;
    public double price;
    public String category;
    public int stock;
    public String drawableName;
    public String topTagText;
    public String badgeChipText;
    public boolean isFavorite;
    public long lastViewedTimestamp;

    @Ignore
    private static final Map<Integer, String> DRAWABLE_ID_TO_NAME = new HashMap<>();
    @Ignore
    private static final Map<String, Integer> DRAWABLE_NAME_TO_ID = new HashMap<>();

    static {
        registrarDrawable(R.drawable.amiguru_grande, "amiguru_grande");
        registrarDrawable(R.drawable.amiguru_pequeno, "amiguru_pequeno");
        registrarDrawable(R.drawable.agenda, "agenda");
        registrarDrawable(R.drawable.lampara_pequena, "lampara_pequena");
        registrarDrawable(R.drawable.neceser, "neceser");
        registrarDrawable(R.drawable.bolsa_de_tocuyo, "bolsa_de_tocuyo");
        registrarDrawable(R.drawable.brujula, "brujula");
        registrarDrawable(R.drawable.lupa, "lupa");
        registrarDrawable(R.drawable.lentes, "lentes");
        registrarDrawable(R.drawable.llavero, "llavero");
        registrarDrawable(R.drawable.polo, "polo");
        registrarDrawable(R.drawable.gorro, "gorro");
        registrarDrawable(R.drawable.tabla_periodica, "tabla_periodica");
        registrarDrawable(R.drawable.credenciales, "credenciales");
        registrarDrawable(R.drawable.miniposter_minicientifico, "miniposter_minicientifico");
        registrarDrawable(R.drawable.tarjeta_motivacional, "tarjeta_motivacional");
        registrarDrawable(R.drawable.certificado_minicientifico, "certificado_minicientifico");
        registrarDrawable(R.drawable.ic_flask, "ic_flask");
    }

    private static void registrarDrawable(int resId, String entryName) {
        DRAWABLE_ID_TO_NAME.put(resId, entryName);
        DRAWABLE_NAME_TO_ID.put(entryName, resId);
    }

    public ProductoEntity() {
    }

    @Ignore
    public ProductoEntity(@NonNull String id, String name, String description, double price,
                          String category, int stock, String drawableName,
                          String topTagText, String badgeChipText,
                          boolean isFavorite, long lastViewedTimestamp) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
        this.stock = stock;
        this.drawableName = drawableName;
        this.topTagText = topTagText;
        this.badgeChipText = badgeChipText;
        this.isFavorite = isFavorite;
        this.lastViewedTimestamp = lastViewedTimestamp;
    }

    public int resolveDrawableResId(Context context) {
        if (context != null && drawableName != null && !drawableName.trim().isEmpty()) {
            int resolved = context.getResources().getIdentifier(
                    drawableName.trim(), "drawable", context.getPackageName()
            );
            if (resolved != 0) {
                return resolved;
            }
        }
        return resolveDrawableResIdStatic();
    }

    private int resolveDrawableResIdStatic() {
        if (drawableName != null && DRAWABLE_NAME_TO_ID.containsKey(drawableName.trim())) {
            Integer mapped = DRAWABLE_NAME_TO_ID.get(drawableName.trim());
            if (mapped != null && mapped != 0) {
                return mapped;
            }
        }
        for (Producto p : ProductoCatalogData.getCatalog()) {
            if (p.getId() != null && p.getId().equalsIgnoreCase(this.id)) {
                return p.getDrawableResId();
            }
        }
        return R.drawable.ic_flask;
    }

    public Producto toProductoModel() {
        return toProductoModel(null);
    }

    public Producto toProductoModel(Context context) {
        int resId = resolveDrawableResId(context);
        return new Producto(
                id,
                name != null ? name : "Producto Científico",
                description != null ? description : "",
                price,
                category != null ? category : "Accesorios",
                stock > 0 ? stock : 10,
                resId,
                topTagText,
                badgeChipText
        );
    }

    public static ProductoEntity fromProductoModel(Producto p) {
        return fromProductoModel(null, p);
    }

    public static ProductoEntity fromProductoModel(Context context, Producto p) {
        if (p == null) {
            return new ProductoEntity();
        }
        String resolvedDrawableName = resolverNombreDrawable(context, p.getId(), p.getDrawableResId());
        String safeId = (p.getId() != null && !p.getId().trim().isEmpty()) ? p.getId().trim() : "PROD_UNKNOWN";
        return new ProductoEntity(
                safeId,
                p.getNombre() != null ? p.getNombre() : "Producto Científico",
                p.getDescripcion() != null ? p.getDescripcion() : "",
                p.getPrecio(),
                p.getCategoria() != null ? p.getCategoria() : "Accesorios",
                p.getStock() > 0 ? p.getStock() : 20,
                resolvedDrawableName,
                p.getTopTag(),
                p.getBadgeChip(),
                false,
                0L
        );
    }

    public static String resolverNombreDrawable(Context context, String productoId, int drawableResId) {
        if (context != null && drawableResId != 0) {
            try {
                return context.getResources().getResourceEntryName(drawableResId);
            } catch (Exception ignored) {
                // Continuar con fallback estático
            }
        }
        if (drawableResId != 0 && DRAWABLE_ID_TO_NAME.containsKey(drawableResId)) {
            return DRAWABLE_ID_TO_NAME.get(drawableResId);
        }
        if (productoId != null) {
            for (Producto local : ProductoCatalogData.getCatalog()) {
                if (productoId.equalsIgnoreCase(local.getId())) {
                    String mapped = DRAWABLE_ID_TO_NAME.get(local.getDrawableResId());
                    if (mapped != null) {
                        return mapped;
                    }
                }
            }
        }
        return "ic_flask";
    }
}
