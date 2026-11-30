package com.icsm.minicientificos_android.utils;

import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.icsm.minicientificos_android.data.local.entity.CartItemEntity;
import com.icsm.minicientificos_android.data.local.entity.PedidoHistorialEntity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OrdenCompraPdfGenerator {

    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;
    private static final int MARGIN = 32;

    private static final int COLOR_NAVY = Color.parseColor("#0B2C5E");
    private static final int COLOR_NAVY_DARK = Color.parseColor("#081E4A");
    private static final int COLOR_YELLOW = Color.parseColor("#FDC500");
    private static final int COLOR_SKY_BG = Color.parseColor("#EAF6FF");
    private static final int COLOR_SKY_BORDER = Color.parseColor("#B8E8FF");
    private static final int COLOR_ROW_ALT = Color.parseColor("#F8FAFC");
    private static final int COLOR_TEXT_DARK = Color.parseColor("#0F172A");
    private static final int COLOR_TEXT_MUTED = Color.parseColor("#475569");
    private static final int COLOR_GREEN = Color.parseColor("#16A34A");

    public static void generarYCompartirPdf(Context context, PedidoHistorialEntity pedido) {
        if (context == null || pedido == null) return;

        PdfDocument pdfDocument = new PdfDocument();
        try {
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create();
            PdfDocument.Page page = pdfDocument.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            dibujarOrdenCompraEnCanvas(canvas, pedido);

            pdfDocument.finishPage(page);

            String codigoLimpio = (pedido.codigoOrden != null ? pedido.codigoOrden : "MC-ORDEN")
                    .replace("#", "")
                    .replaceAll("[^a-zA-Z0-9_-]", "_");
            String fileName = "Orden_Compra_" + codigoLimpio + ".pdf";

            // 1. Guardar copia en CacheDir para FileProvider (100% compatible para compartir/abrir)
            File pdfsDir = new File(context.getCacheDir(), "pdfs");
            if (!pdfsDir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                pdfsDir.mkdirs();
            }
            File cachePdfFile = new File(pdfsDir, fileName);
            try (FileOutputStream fos = new FileOutputStream(cachePdfFile)) {
                pdfDocument.writeTo(fos);
            }

            // 2. Guardar copia en Descargas (MediaStore.Downloads en Android 10+)
            boolean guardadoEnDescargas = false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                guardadoEnDescargas = guardarEnMediaStoreDownloads(context, fileName, pdfDocument);
            }

            Uri shareUri = FileProvider.getUriForFile(
                    context,
                    context.getPackageName() + ".fileprovider",
                    cachePdfFile
            );

            String toastMsg = guardadoEnDescargas
                    ? "✅ PDF guardado en Descargas: " + fileName
                    : "✅ PDF generado con éxito: " + fileName;
            Toast.makeText(context, toastMsg, Toast.LENGTH_LONG).show();

            lanzarChooserPdf(context, shareUri, pedido, fileName);

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "Error al generar la Orden de Compra PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            pdfDocument.close();
        }
    }

    private static void dibujarOrdenCompraEnCanvas(Canvas canvas, PedidoHistorialEntity pedido) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);

        // Fondo blanco página
        canvas.drawColor(Color.WHITE);

        // 1. ENCABEZADO CORPORATIVO AZUL MARINO + FRANJA AMARILLA
        paint.setColor(COLOR_NAVY);
        canvas.drawRect(0, 0, PAGE_WIDTH, 114, paint);

        paint.setColor(COLOR_YELLOW);
        canvas.drawRect(0, 114, PAGE_WIDTH, 122, paint);

        // Título Corporativo
        textPaint.setColor(Color.WHITE);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextSize(12.5f);
        StaticLayout titleLayout = StaticLayout.Builder.obtain(
                        "INSTITUTO CIENTÍFICO SOSTENIBLE MINERO (ICSM) - MINI CIENTÍFICOS",
                        0,
                        "INSTITUTO CIENTÍFICO SOSTENIBLE MINERO (ICSM) - MINI CIENTÍFICOS".length(),
                        textPaint,
                        350
                )
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build();
        canvas.save();
        canvas.translate(MARGIN, 22);
        titleLayout.draw(canvas);
        canvas.restore();

        // Subtítulo
        paint.setColor(COLOR_YELLOW);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextSize(10.5f);
        canvas.drawText("ORDEN DE COMPRA OFICIAL & COMPROBANTE DE PEDIDO", MARGIN, 78, paint);

        paint.setColor(Color.parseColor("#CBD5E1"));
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        paint.setTextSize(9f);
        canvas.drawText("RUC Institucional · Lima, Perú · WhatsApp: +51 916 313 634", MARGIN, 96, paint);

        // Pill del Número de Orden a la derecha
        RectF orderBadge = new RectF(PAGE_WIDTH - MARGIN - 155, 24, PAGE_WIDTH - MARGIN, 94);
        paint.setColor(COLOR_YELLOW);
        canvas.drawRoundRect(orderBadge, 12, 12, paint);

        paint.setColor(COLOR_NAVY_DARK);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextSize(9f);
        canvas.drawText("N° DE ORDEN", orderBadge.centerX(), 44, paint);

        paint.setTextSize(14f);
        String codigo = pedido.codigoOrden != null ? pedido.codigoOrden : "#MC-2026-0001";
        canvas.drawText(codigo, orderBadge.centerX(), 66, paint);

        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        paint.setTextSize(8.5f);
        String fecha = pedido.fechaHora != null ? pedido.fechaHora : "";
        canvas.drawText(fecha, orderBadge.centerX(), 82, paint);
        paint.setTextAlign(Paint.Align.LEFT);

        // 2. CAJA DE DATOS DEL CLIENTE Y ENVÍO
        float y = 142f;
        RectF clientBox = new RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 112);
        paint.setColor(COLOR_SKY_BG);
        canvas.drawRoundRect(clientBox, 12, 12, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(COLOR_SKY_BORDER);
        canvas.drawRoundRect(clientBox, 12, 12, paint);
        paint.setStyle(Paint.Style.FILL);

        // Cabecera interna caja cliente
        paint.setColor(COLOR_NAVY);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextSize(10.5f);
        canvas.drawText("DATOS DEL CLIENTE Y DIRECCIÓN DE ENVÍO", MARGIN + 14, y + 20, paint);

        paint.setColor(COLOR_SKY_BORDER);
        canvas.drawLine(MARGIN + 14, y + 27, PAGE_WIDTH - MARGIN - 14, y + 27, paint);

        // Detalles cliente
        float cy = y + 44;
        paint.setTextSize(9.8f);
        drawLabelValue(canvas, paint, "Cliente:", safeStr(pedido.nombreCliente, "No especificado"), MARGIN + 14, cy);
        drawLabelValue(canvas, paint, "Celular:", safeStr(pedido.celularCliente, "No especificado"), MARGIN + 300, cy);

        cy += 18;
        drawLabelValue(canvas, paint, "Fecha emisión:", safeStr(pedido.fechaHora, "-"), MARGIN + 14, cy);
        String estadoText = "SINCRONIZADO_CLOUD".equals(pedido.estadoSincronizacion)
                ? "Sincronizado Cloud + SQLite"
                : "Respaldado en SQLite Local";
        drawLabelValue(canvas, paint, "Estado:", estadoText, MARGIN + 300, cy);

        cy += 18;
        paint.setColor(COLOR_TEXT_MUTED);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText("Dirección:", MARGIN + 14, cy, paint);

        textPaint.setColor(COLOR_TEXT_DARK);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        textPaint.setTextSize(9.5f);
        String dir = safeStr(pedido.direccionCompleta, "Recojo / A coordinar");
        StaticLayout dirLayout = StaticLayout.Builder.obtain(dir, 0, dir.length(), textPaint, PAGE_WIDTH - (MARGIN * 2) - 85)
                .setMaxLines(2)
                .build();
        canvas.save();
        canvas.translate(MARGIN + 70, cy - 10);
        dirLayout.draw(canvas);
        canvas.restore();

        // 3. TABLA DETALLADA DE PRODUCTOS
        y = clientBox.bottom + 20;
        paint.setColor(COLOR_NAVY);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextSize(11f);
        canvas.drawText("DETALLE DE PRODUCTOS CIENTÍFICOS", MARGIN, y, paint);
        y += 8;

        // Encabezado de tabla
        RectF tableHeader = new RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26);
        paint.setColor(COLOR_NAVY);
        canvas.drawRoundRect(tableHeader, 6, 6, paint);

        float colCantX = MARGIN + 12;
        float colDescX = MARGIN + 62;
        float colUnitX = PAGE_WIDTH - MARGIN - 115;
        float colSubX = PAGE_WIDTH - MARGIN - 14;

        paint.setColor(COLOR_YELLOW);
        paint.setTextSize(9.5f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText("CANT.", colCantX, y + 17, paint);
        canvas.drawText("DESCRIPCIÓN DEL PRODUCTO CIENTÍFICO", colDescX, y + 17, paint);
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText("P. UNIT.", colUnitX, y + 17, paint);
        canvas.drawText("SUBTOTAL", colSubX, y + 17, paint);
        paint.setTextAlign(Paint.Align.LEFT);

        y += 28;

        List<CartItemEntity> items = parsearItemsDesdeJson(pedido.resumenItemsJson);
        float maxTableBottom = PAGE_HEIGHT - 195;

        if (!items.isEmpty()) {
            for (int i = 0; i < items.size(); i++) {
                if (y > maxTableBottom) break;
                CartItemEntity item = items.get(i);

                float rowHeight = 26f;
                if (i % 2 == 1) {
                    paint.setColor(COLOR_ROW_ALT);
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, paint);
                }

                paint.setColor(COLOR_TEXT_DARK);
                paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
                paint.setTextSize(9.5f);
                canvas.drawText(String.valueOf(item.cantidad), colCantX + 8, y + 17, paint);

                paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
                String nombreProd = safeStr(item.nombre, "Producto Científico");
                if (nombreProd.length() > 42) {
                    nombreProd = nombreProd.substring(0, 39) + "...";
                }
                canvas.drawText(nombreProd, colDescX, y + 17, paint);

                paint.setTextAlign(Paint.Align.RIGHT);
                canvas.drawText(String.format(Locale.US, "S/ %.2f", item.precioUnitario), colUnitX, y + 17, paint);

                paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
                double sub = item.precioUnitario * item.cantidad;
                canvas.drawText(String.format(Locale.US, "S/ %.2f", sub), colSubX, y + 17, paint);
                paint.setTextAlign(Paint.Align.LEFT);

                // Línea separadora sutil
                paint.setColor(Color.parseColor("#E2E8F0"));
                paint.setStrokeWidth(0.8f);
                canvas.drawLine(MARGIN, y + rowHeight, PAGE_WIDTH - MARGIN, y + rowHeight, paint);

                y += rowHeight;
            }
        } else {
            paint.setColor(COLOR_ROW_ALT);
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 32, paint);
            paint.setColor(COLOR_TEXT_DARK);
            paint.setTextSize(9.5f);
            canvas.drawText(String.valueOf(Math.max(1, pedido.totalUnidades)), colCantX + 8, y + 20, paint);
            canvas.drawText(safeStr(pedido.resumenTextoLegible, "Productos científicos"), colDescX, y + 20, paint);
            paint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(String.format(Locale.US, "S/ %.2f", pedido.subtotal), colSubX, y + 20, paint);
            paint.setTextAlign(Paint.Align.LEFT);
            y += 32;
        }

        // 4. CUADRO INFERIOR DE LIQUIDACIÓN
        float summaryY = Math.max(y + 18, PAGE_HEIGHT - 205);
        float summaryLeft = PAGE_WIDTH - MARGIN - 255;
        RectF summaryBox = new RectF(summaryLeft, summaryY, PAGE_WIDTH - MARGIN, summaryY + 124);

        paint.setColor(COLOR_ROW_ALT);
        canvas.drawRoundRect(summaryBox, 12, 12, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(COLOR_YELLOW);
        canvas.drawRoundRect(summaryBox, 12, 12, paint);
        paint.setStyle(Paint.Style.FILL);

        float sy = summaryY + 22;
        float labelX = summaryLeft + 14;
        float valX = PAGE_WIDTH - MARGIN - 14;

        // Subtotal
        drawSummaryRow(canvas, paint, "SUBTOTAL (" + pedido.totalUnidades + " uds.):",
                String.format(Locale.US, "S/ %.2f", pedido.subtotal), labelX, valX, sy, COLOR_TEXT_MUTED, COLOR_TEXT_DARK);

        sy += 20;
        // Cupón
        String cuponLabel = (pedido.cuponAplicado != null && !pedido.cuponAplicado.trim().isEmpty())
                ? "CUPÓN (" + pedido.cuponAplicado + "):"
                : "CUPÓN DESCUENTO:";
        String cuponVal = pedido.descuento > 0
                ? String.format(Locale.US, "- S/ %.2f", pedido.descuento)
                : "S/ 0.00";
        int cuponColor = pedido.descuento > 0 ? COLOR_GREEN : COLOR_TEXT_MUTED;
        drawSummaryRow(canvas, paint, cuponLabel, cuponVal, labelX, valX, sy, COLOR_TEXT_MUTED, cuponColor);

        sy += 20;
        // Envío
        drawSummaryRow(canvas, paint, "ENVÍO:", "A coordinar", labelX, valX, sy, COLOR_TEXT_MUTED, COLOR_TEXT_DARK);

        // Franja Total Final
        RectF totalBar = new RectF(summaryLeft + 8, summaryY + 76, PAGE_WIDTH - MARGIN - 8, summaryY + 114);
        paint.setColor(COLOR_NAVY);
        canvas.drawRoundRect(totalBar, 8, 8, paint);

        paint.setColor(Color.WHITE);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextSize(9.5f);
        canvas.drawText("TOTAL ESTIMADO (S/)", totalBar.left + 10, totalBar.centerY() + 3, paint);

        paint.setColor(COLOR_YELLOW);
        paint.setTextAlign(Paint.Align.RIGHT);
        paint.setTextSize(14f);
        canvas.drawText(String.format(Locale.US, "S/ %.2f", pedido.totalFinal), totalBar.right - 10, totalBar.centerY() + 5, paint);
        paint.setTextAlign(Paint.Align.LEFT);

        // Nota al lado izquierdo del cuadro de liquidación
        RectF noteBox = new RectF(MARGIN, summaryY, summaryLeft - 14, summaryY + 124);
        paint.setColor(COLOR_SKY_BG);
        canvas.drawRoundRect(noteBox, 12, 12, paint);
        paint.setColor(COLOR_NAVY);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextSize(9.5f);
        canvas.drawText("NOTAS DEL PEDIDO", noteBox.left + 12, noteBox.top + 22, paint);

        textPaint.setColor(COLOR_TEXT_MUTED);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        textPaint.setTextSize(8.5f);
        String nota = "Este documento resume tu orden generada desde la app oficial Mini Científicos. "
                + "Puedes enviarlo por WhatsApp para coordinar el envío inmediato a tu domicilio.";
        StaticLayout noteLayout = StaticLayout.Builder.obtain(nota, 0, nota.length(), textPaint, (int) (noteBox.width() - 24))
                .build();
        canvas.save();
        canvas.translate(noteBox.left + 12, noteBox.top + 34);
        noteLayout.draw(canvas);
        canvas.restore();

        // 5. SELLO INFERIOR CORPORATIVO
        float sealY = PAGE_HEIGHT - 54;
        paint.setColor(COLOR_YELLOW);
        canvas.drawRect(MARGIN, sealY - 12, PAGE_WIDTH - MARGIN, sealY - 10, paint);

        paint.setColor(COLOR_NAVY);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextSize(10f);
        canvas.drawText("★ DOCUMENTO GENERADO POR APP MINI CIENTÍFICOS ★", PAGE_WIDTH / 2f, sealY + 6, paint);

        paint.setColor(COLOR_TEXT_MUTED);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        paint.setTextSize(8.5f);
        canvas.drawText("Persistencia Local AndroidX Room SQLite · Orden " + codigo, PAGE_WIDTH / 2f, sealY + 20, paint);
        paint.setTextAlign(Paint.Align.LEFT);
    }

    private static void drawLabelValue(Canvas canvas, Paint paint, String label, String value, float x, float y) {
        paint.setColor(COLOR_TEXT_MUTED);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText(label, x, y, paint);
        float labelWidth = paint.measureText(label + " ");
        paint.setColor(COLOR_TEXT_DARK);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        canvas.drawText(value, x + labelWidth, y, paint);
    }

    private static void drawSummaryRow(Canvas canvas, Paint paint, String label, String value,
                                       float leftX, float rightX, float y, int labelColor, int valColor) {
        paint.setColor(labelColor);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        paint.setTextSize(9.5f);
        canvas.drawText(label, leftX, y, paint);

        paint.setColor(valColor);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(value, rightX, y, paint);
        paint.setTextAlign(Paint.Align.LEFT);
    }

    private static boolean guardarEnMediaStoreDownloads(Context context, String fileName, PdfDocument pdfDocument) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false;
        ContentResolver resolver = context.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
        values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
        values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/MiniCientificos");

        Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) return false;
        try (OutputStream out = resolver.openOutputStream(uri)) {
            if (out != null) {
                pdfDocument.writeTo(out);
                return true;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return false;
    }

    private static void lanzarChooserPdf(Context context, Uri pdfUri, PedidoHistorialEntity pedido, String fileName) {
        Intent viewIntent = new Intent(Intent.ACTION_VIEW);
        viewIntent.setDataAndType(pdfUri, "application/pdf");
        viewIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("application/pdf");
        shareIntent.putExtra(Intent.EXTRA_STREAM, pdfUri);
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Orden de Compra Mini Científicos " + safeStr(pedido.codigoOrden, ""));
        shareIntent.putExtra(Intent.EXTRA_TEXT, "Adjunto Orden de Compra " + safeStr(pedido.codigoOrden, "") + " - Mini Científicos");
        shareIntent.setClipData(ClipData.newRawUri(fileName, pdfUri));
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        Intent chooser = Intent.createChooser(viewIntent, "Abrir o compartir Orden de Compra PDF");
        chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{shareIntent});
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(chooser);
    }

    public static List<CartItemEntity> parsearItemsDesdeJson(String json) {
        if (json == null || json.trim().isEmpty()) return new ArrayList<>();
        try {
            Type listType = new TypeToken<List<CartItemEntity>>() {}.getType();
            List<CartItemEntity> parsed = new Gson().fromJson(json, listType);
            return parsed != null ? parsed : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private static String safeStr(String value, String fallback) {
        return (value != null && !value.trim().isEmpty()) ? value.trim() : fallback;
    }
}
