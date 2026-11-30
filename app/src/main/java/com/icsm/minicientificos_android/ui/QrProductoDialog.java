package com.icsm.minicientificos_android.ui;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.DialogFragment;

import com.icsm.minicientificos_android.R;
import com.icsm.minicientificos_android.cart.CartManager;
import com.icsm.minicientificos_android.databinding.DialogQrProductoBinding;
import com.icsm.minicientificos_android.models.Producto;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class QrProductoDialog extends DialogFragment {

    private static final String BASE_PRODUCT_URL = "https://minicientificos-proces.vercel.app/productos?id=";

    private static final String ARG_ID = "arg_id";
    private static final String ARG_NOMBRE = "arg_nombre";
    private static final String ARG_DESCRIPCION = "arg_descripcion";
    private static final String ARG_PRECIO = "arg_precio";
    private static final String ARG_CATEGORIA = "arg_categoria";
    private static final String ARG_STOCK = "arg_stock";
    private static final String ARG_DRAWABLE = "arg_drawable";
    private static final String ARG_TOP_TAG = "arg_top_tag";
    private static final String ARG_BADGE_CHIP = "arg_badge_chip";

    private DialogQrProductoBinding binding;
    private Producto producto;
    private Bitmap tarjetaQrBitmap;

    public QrProductoDialog() {
        // Constructor vacío requerido por FragmentManager
    }

    public static QrProductoDialog newInstance(@NonNull Producto producto) {
        QrProductoDialog dialog = new QrProductoDialog();
        Bundle args = new Bundle();
        args.putString(ARG_ID, producto.getId());
        args.putString(ARG_NOMBRE, producto.getNombre());
        args.putString(ARG_DESCRIPCION, producto.getDescripcion());
        args.putDouble(ARG_PRECIO, producto.getPrecio());
        args.putString(ARG_CATEGORIA, producto.getCategoria());
        args.putInt(ARG_STOCK, producto.getStock());
        args.putInt(ARG_DRAWABLE, producto.getDrawableResId());
        args.putString(ARG_TOP_TAG, producto.getTopTag());
        args.putString(ARG_BADGE_CHIP, producto.getBadgeChip());
        dialog.setArguments(args);
        return dialog;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        if (args != null) {
            producto = new Producto(
                    args.getString(ARG_ID, "P001"),
                    args.getString(ARG_NOMBRE, "Producto Científico"),
                    args.getString(ARG_DESCRIPCION, ""),
                    args.getDouble(ARG_PRECIO, 0.0),
                    args.getString(ARG_CATEGORIA, "Accesorios"),
                    args.getInt(ARG_STOCK, 20),
                    args.getInt(ARG_DRAWABLE, R.drawable.ic_flask),
                    args.getString(ARG_TOP_TAG, null),
                    args.getString(ARG_BADGE_CHIP, null)
            );
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = DialogQrProductoBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            Window window = dialog.getWindow();
            window.setBackgroundDrawableResource(android.R.color.transparent);
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.94f);
            window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (producto == null) {
            dismiss();
            return;
        }

        String productoUrl = BASE_PRODUCT_URL + producto.getId();
        binding.tvQrUrlInfo.setText("🔗 " + productoUrl);

        tarjetaQrBitmap = generarTarjetaQrBitmap(producto, productoUrl);
        if (tarjetaQrBitmap != null) {
            binding.ivQrTarjetaPreview.setImageBitmap(tarjetaQrBitmap);
        }

        binding.btnCerrarQrDialog.setOnClickListener(v -> dismiss());

        binding.btnCompartirQrWhatsApp.setOnClickListener(v -> {
            binding.btnCompartirQrWhatsApp.setEnabled(false);
            compartirTarjetaQrWhatsApp(requireContext(), tarjetaQrBitmap, producto, productoUrl);
            binding.btnCompartirQrWhatsApp.postDelayed(() -> {
                if (binding != null) {
                    binding.btnCompartirQrWhatsApp.setEnabled(true);
                }
            }, 800);
        });

        binding.btnAgregarCarritoQr.setOnClickListener(v -> {
            CartManager.getInstance().agregarProducto(producto);
            if (getActivity() != null) {
                CustomTopSnackbar.show(requireActivity(), producto.getNombre());
            }
            dismiss();
        });
    }

    /**
     * Dibuja en alta resolución (900x1180) la Tarjeta QR Científica Oficial usando android.graphics.Canvas.
     */
    private Bitmap generarTarjetaQrBitmap(@NonNull Producto prod, @NonNull String productUrl) {
        final int w = 900;
        final int h = 1180;
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        // 1. Fondo blanco redondeado + borde celeste oficial
        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(Color.WHITE);
        RectF cardRect = new RectF(16f, 16f, w - 16f, h - 16f);
        canvas.drawRoundRect(cardRect, 40f, 40f, bgPaint);

        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(6f);
        borderPaint.setColor(Color.parseColor("#B8E8FF"));
        canvas.drawRoundRect(cardRect, 40f, 40f, borderPaint);

        // 2. Cabecera Azul Marino Oficial (#0B2C5E) con franja amarilla (#FDC500)
        canvas.save();
        android.graphics.Path clipPath = new android.graphics.Path();
        clipPath.addRoundRect(cardRect, 40f, 40f, android.graphics.Path.Direction.CW);
        canvas.clipPath(clipPath);

        Paint headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerPaint.setColor(Color.parseColor("#0B2C5E"));
        canvas.drawRect(16f, 16f, w - 16f, 210f, headerPaint);

        // Decoración de burbujas sutiles en cabecera
        Paint bubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bubblePaint.setColor(Color.parseColor("#16FFFFFF"));
        canvas.drawCircle(110f, 65f, 70f, bubblePaint);
        canvas.drawCircle(w - 90f, 165f, 85f, bubblePaint);

        Paint yellowStrip = new Paint(Paint.ANTI_ALIAS_FLAG);
        yellowStrip.setColor(Color.parseColor("#FDC500"));
        canvas.drawRect(16f, 200f, w - 16f, 214f, yellowStrip);

        Paint titleTopPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titleTopPaint.setColor(Color.parseColor("#FDC500"));
        titleTopPaint.setTextSize(34f);
        titleTopPaint.setTextAlign(Paint.Align.CENTER);
        titleTopPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        canvas.drawText("★ MINI CIENTÍFICOS ★", w / 2f, 96f, titleTopPaint);

        Paint subTopPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subTopPaint.setColor(Color.parseColor("#EAF6FF"));
        subTopPaint.setTextSize(26f);
        subTopPaint.setTextAlign(Paint.Align.CENTER);
        subTopPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        canvas.drawText("TARJETA QR CIENTÍFICA OFICIAL", w / 2f, 148f, subTopPaint);

        Paint miniCaptionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        miniCaptionPaint.setColor(Color.parseColor("#93C5FD"));
        miniCaptionPaint.setTextSize(20f);
        miniCaptionPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("CATÁLOGO VERIFICADO 2026 · ICSM", w / 2f, 182f, miniCaptionPaint);

        canvas.restore();

        // 3. Contenedor de la Matriz QR Geométrica Determinista
        float qrBoxSize = 510f;
        float qrBoxLeft = (w - qrBoxSize) / 2f;
        float qrBoxTop = 250f;
        RectF qrContainer = new RectF(qrBoxLeft, qrBoxTop, qrBoxLeft + qrBoxSize, qrBoxTop + qrBoxSize);

        Paint qrBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        qrBgPaint.setColor(Color.parseColor("#F8FAFC"));
        canvas.drawRoundRect(qrContainer, 28f, 28f, qrBgPaint);

        Paint qrBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        qrBorderPaint.setStyle(Paint.Style.STROKE);
        qrBorderPaint.setStrokeWidth(4f);
        qrBorderPaint.setColor(Color.parseColor("#00A8E8"));
        canvas.drawRoundRect(qrContainer, 28f, 28f, qrBorderPaint);

        dibujarMatrizQrDeterminista(canvas, prod.getId() + "|" + productUrl,
                qrBoxLeft + 30f, qrBoxTop + 30f, qrBoxSize - 60f);

        // 4. Píldoras de Categoría y Código SKU
        float pillsTop = qrBoxTop + qrBoxSize + 34f;
        String categoriaText = (prod.getCategoria() != null ? prod.getCategoria().toUpperCase(Locale.ROOT) : "CIENCIA");
        String skuText = "SKU: " + (prod.getId() != null ? prod.getId().toUpperCase(Locale.ROOT) : "MC-000");

        Paint pillTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pillTextPaint.setTextSize(24f);
        pillTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        float catWidth = pillTextPaint.measureText(categoriaText) + 46f;
        float skuWidth = pillTextPaint.measureText(skuText) + 46f;
        float gap = 18f;
        float totalPillsWidth = catWidth + skuWidth + gap;
        float startX = (w - totalPillsWidth) / 2f;

        Paint catPillBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        catPillBg.setColor(Color.parseColor("#EAF6FF"));
        RectF catRect = new RectF(startX, pillsTop, startX + catWidth, pillsTop + 48f);
        canvas.drawRoundRect(catRect, 24f, 24f, catPillBg);
        pillTextPaint.setColor(Color.parseColor("#0B2C5E"));
        pillTextPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(categoriaText, catRect.centerX(), catRect.centerY() + 9f, pillTextPaint);

        Paint skuPillBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        skuPillBg.setColor(Color.parseColor("#FEF3C7"));
        RectF skuRect = new RectF(startX + catWidth + gap, pillsTop, startX + totalPillsWidth, pillsTop + 48f);
        canvas.drawRoundRect(skuRect, 24f, 24f, skuPillBg);
        pillTextPaint.setColor(Color.parseColor("#92400E"));
        canvas.drawText(skuText, skuRect.centerX(), skuRect.centerY() + 9f, pillTextPaint);

        // 5. Nombre del Producto (con ajuste automático multi-línea)
        Paint prodNamePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        prodNamePaint.setColor(Color.parseColor("#0B2C5E"));
        prodNamePaint.setTextSize(44f);
        prodNamePaint.setTextAlign(Paint.Align.CENTER);
        prodNamePaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        String nombreSeguro = prod.getNombre() != null ? prod.getNombre() : "Producto Mini Científicos";
        List<String> lineasNombre = dividirEnLineas(nombreSeguro, prodNamePaint, w - 120f, 2);
        float nameY = pillsTop + 105f;
        for (String linea : lineasNombre) {
            canvas.drawText(linea, w / 2f, nameY, prodNamePaint);
            nameY += 50f;
        }

        // 6. Precio Oficial en Soles (S/ XX.XX)
        String precioStr = String.format(Locale.US, "S/ %.2f", prod.getPrecio());
        Paint priceBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        priceBgPaint.setColor(Color.parseColor("#00A8E8"));
        float priceBoxW = 310f;
        float priceBoxH = 74f;
        float priceTop = Math.max(nameY + 8f, 965f);
        RectF priceRect = new RectF((w - priceBoxW) / 2f, priceTop, (w + priceBoxW) / 2f, priceTop + priceBoxH);
        canvas.drawRoundRect(priceRect, 37f, 37f, priceBgPaint);

        Paint priceTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        priceTextPaint.setColor(Color.WHITE);
        priceTextPaint.setTextSize(42f);
        priceTextPaint.setTextAlign(Paint.Align.CENTER);
        priceTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        canvas.drawText(precioStr, priceRect.centerX(), priceRect.centerY() + 15f, priceTextPaint);

        // 7. Pie de página con URL verificada
        Paint footerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        footerPaint.setColor(Color.parseColor("#64748B"));
        footerPaint.setTextSize(21f);
        footerPaint.setTextAlign(Paint.Align.CENTER);
        footerPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));
        canvas.drawText(productUrl, w / 2f, h - 56f, footerPaint);

        return bitmap;
    }

    /**
     * Genera y dibuja una matriz QR geométrica determinista 25x25 con:
     * - 3 cuadrados buscadores clásicos de 7x7 en las esquinas
     * - Patrón de alineación 5x5 + bandas de sincronización
     * - Módulos de datos deterministas a partir del hash SHA-256 del ID y URL
     * - Emblema científico central
     */
    private void dibujarMatrizQrDeterminista(Canvas canvas, String seedInput, float left, float top, float size) {
        final int gridCount = 25;
        final float cell = size / gridCount;
        boolean[][] matrix = new boolean[gridCount][gridCount];
        boolean[][] reserved = new boolean[gridCount][gridCount];

        // 1. Marcar zonas de los 3 buscadores clásicos (7x7 + 1 separador blanco)
        aplicarFinderPattern(matrix, reserved, 0, 0);
        aplicarFinderPattern(matrix, reserved, 0, gridCount - 7);
        aplicarFinderPattern(matrix, reserved, gridCount - 7, 0);

        // 2. Bandas de sincronización (fila 6 y columna 6)
        for (int i = 8; i < gridCount - 8; i++) {
            boolean dark = (i % 2 == 0);
            matrix[6][i] = dark;
            reserved[6][i] = true;
            matrix[i][6] = dark;
            reserved[i][6] = true;
        }

        // 3. Patrón de alineación clásico 5x5 cerca de la esquina inferior derecha
        int alignCenter = gridCount - 7;
        for (int dr = -2; dr <= 2; dr++) {
            for (int dc = -2; dc <= 2; dc++) {
                int r = alignCenter + dr;
                int c = alignCenter + dc;
                int maxDist = Math.max(Math.abs(dr), Math.abs(dc));
                matrix[r][c] = (maxDist == 2 || maxDist == 0);
                reserved[r][c] = true;
            }
        }

        // 4. Reservar zona central 5x5 para el emblema científico
        int centerStart = (gridCount - 5) / 2;
        for (int r = centerStart; r < centerStart + 5; r++) {
            for (int c = centerStart; c < centerStart + 5; c++) {
                matrix[r][c] = false;
                reserved[r][c] = true;
            }
        }

        // 5. Rellenar módulos de datos de forma determinista con SHA-256
        byte[] hashBytes = generarHashDeterminista(seedInput);
        int bitIndex = 0;
        for (int r = 0; r < gridCount; r++) {
            for (int c = 0; c < gridCount; c++) {
                if (reserved[r][c]) continue;
                int bytePos = (bitIndex / 8) % hashBytes.length;
                int bitPos = bitIndex % 8;
                int extraMix = (r * 31 + c * 17 + bitIndex) & 0xFF;
                int value = (hashBytes[bytePos] ^ extraMix) & (1 << bitPos);
                matrix[r][c] = (value != 0);
                bitIndex++;
            }
        }

        // 6. Dibujar la matriz en el Canvas
        Paint modulePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        modulePaint.setColor(Color.parseColor("#0B2C5E"));

        for (int r = 0; r < gridCount; r++) {
            for (int c = 0; c < gridCount; c++) {
                if (!matrix[r][c]) continue;
                float cx = left + c * cell;
                float cy = top + r * cell;
                RectF rect = new RectF(cx + 0.8f, cy + 0.8f, cx + cell - 0.8f, cy + cell - 0.8f);
                canvas.drawRoundRect(rect, 3f, 3f, modulePaint);
            }
        }

        // 7. Dibujar emblema científico en el centro de la matriz QR
        float emblemLeft = left + centerStart * cell;
        float emblemTop = top + centerStart * cell;
        float emblemSize = 5 * cell;
        RectF emblemBgRect = new RectF(emblemLeft, emblemTop, emblemLeft + emblemSize, emblemTop + emblemSize);

        Paint emblemBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        emblemBg.setColor(Color.WHITE);
        canvas.drawRoundRect(emblemBgRect, 16f, 16f, emblemBg);

        Paint emblemCircle = new Paint(Paint.ANTI_ALIAS_FLAG);
        emblemCircle.setColor(Color.parseColor("#FDC500"));
        canvas.drawCircle(emblemBgRect.centerX(), emblemBgRect.centerY(), emblemSize * 0.40f, emblemCircle);

        Paint emblemStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        emblemStroke.setStyle(Paint.Style.STROKE);
        emblemStroke.setStrokeWidth(4f);
        emblemStroke.setColor(Color.parseColor("#0B2C5E"));
        canvas.drawCircle(emblemBgRect.centerX(), emblemBgRect.centerY(), emblemSize * 0.40f, emblemStroke);

        Paint emojiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        emojiPaint.setTextSize(emblemSize * 0.44f);
        emojiPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("🔬", emblemBgRect.centerX(), emblemBgRect.centerY() + (emblemSize * 0.16f), emojiPaint);
    }

    private void aplicarFinderPattern(boolean[][] matrix, boolean[][] reserved, int startRow, int startCol) {
        int n = matrix.length;
        for (int r = startRow - 1; r <= startRow + 7; r++) {
            for (int c = startCol - 1; c <= startCol + 7; c++) {
                if (r < 0 || r >= n || c < 0 || c >= n) continue;
                reserved[r][c] = true;
                int localR = r - startRow;
                int localC = c - startCol;
                if (localR < 0 || localR > 6 || localC < 0 || localC > 6) {
                    matrix[r][c] = false; // Separador blanco
                } else {
                    boolean outerBorder = (localR == 0 || localR == 6 || localC == 0 || localC == 6);
                    boolean innerSquare = (localR >= 2 && localR <= 4 && localC >= 2 && localC <= 4);
                    matrix[r][c] = outerBorder || innerSquare;
                }
            }
        }
    }

    private byte[] generarHashDeterminista(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] part1 = md.digest(input.getBytes(StandardCharsets.UTF_8));
            byte[] part2 = md.digest((input + "#MINICIENTIFICOS_QR_2026").getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[part1.length + part2.length];
            System.arraycopy(part1, 0, combined, 0, part1.length);
            System.arraycopy(part2, 0, combined, part1.length, part2.length);
            return combined;
        } catch (Exception e) {
            byte[] fallback = new byte[32];
            int h = input.hashCode();
            for (int i = 0; i < fallback.length; i++) {
                h = h * 31 + i * 17;
                fallback[i] = (byte) (h & 0xFF);
            }
            return fallback;
        }
    }

    private List<String> dividirEnLineas(String text, Paint paint, float maxWidth, int maxLines) {
        List<String> lines = new ArrayList<>();
        String[] words = text.trim().split("\\s+");
        StringBuilder current = new StringBuilder();

        for (String word : words) {
            String candidate = current.length() == 0 ? word : current + " " + word;
            if (paint.measureText(candidate) <= maxWidth) {
                current = new StringBuilder(candidate);
            } else {
                if (current.length() > 0) {
                    lines.add(current.toString());
                    if (lines.size() == maxLines - 1) {
                        current = new StringBuilder(word);
                    } else if (lines.size() >= maxLines) {
                        break;
                    } else {
                        current = new StringBuilder(word);
                    }
                } else {
                    lines.add(word);
                }
            }
        }
        if (current.length() > 0 && lines.size() < maxLines) {
            lines.add(current.toString());
        }
        return lines;
    }

    private void compartirTarjetaQrWhatsApp(Context context, Bitmap bitmap, Producto prod, String productUrl) {
        if (context == null || bitmap == null || prod == null) return;

        try {
            File cacheImagesDir = new File(context.getCacheDir(), "images");
            if (!cacheImagesDir.exists()) {
                cacheImagesDir.mkdirs();
            }

            String safeId = prod.getId() != null ? prod.getId().replaceAll("[^A-Za-z0-9_-]", "") : "PROD";
            File qrFile = new File(cacheImagesDir, "QR_MiniCientificos_" + safeId + ".png");
            try (FileOutputStream fos = new FileOutputStream(qrFile)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
                fos.flush();
            }

            Uri contentUri = FileProvider.getUriForFile(
                    context,
                    context.getPackageName() + ".fileprovider",
                    qrFile
            );

            String textoCompartir = "🔬 *Mini Científicos · Ficha QR Oficial*\n"
                    + "🧪 *Producto:* " + prod.getNombre() + "\n"
                    + "🏷️ *Categoría:* " + prod.getCategoria() + " (SKU: " + prod.getId() + ")\n"
                    + "💰 *Precio Oficial:* S/ " + String.format(Locale.US, "%.2f", prod.getPrecio()) + "\n"
                    + "🔗 *Ver ficha:* " + productUrl;

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("image/png");
            shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
            shareIntent.putExtra(Intent.EXTRA_TEXT, textoCompartir);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            if (estaInstalado(context, "com.whatsapp")) {
                shareIntent.setPackage("com.whatsapp");
                context.startActivity(shareIntent);
            } else if (estaInstalado(context, "com.whatsapp.w4b")) {
                shareIntent.setPackage("com.whatsapp.w4b");
                context.startActivity(shareIntent);
            } else {
                context.startActivity(Intent.createChooser(shareIntent, "📤 Compartir Ficha QR Científica"));
            }
        } catch (Exception e) {
            Toast.makeText(context, "No se pudo compartir la ficha QR: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private boolean estaInstalado(Context context, String packageName) {
        try {
            context.getPackageManager().getPackageInfo(packageName, PackageManager.GET_ACTIVITIES);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        if (tarjetaQrBitmap != null && !tarjetaQrBitmap.isRecycled()) {
            tarjetaQrBitmap.recycle();
            tarjetaQrBitmap = null;
        }
    }
}
