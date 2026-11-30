package com.icsm.minicientificos_android.utils;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.Toast;

import com.icsm.minicientificos_android.cart.CartItem;
import com.icsm.minicientificos_android.models.DatosEnvioCliente;
import com.icsm.minicientificos_android.models.Taller;

import java.net.URLEncoder;
import java.util.List;
import java.util.Locale;

public class WhatsAppHelper {

    private static final String WHATSAPP_NUMBER = "51916313634";

    public static void abrirInscripcionTaller(Context context, Taller taller) {
        String mensaje = "¡Hola Mini Científicos! 🔬 Deseo inscribirme en el taller de *" + taller.getTitulo() + "*.\n" +
                "Modalidad: " + taller.getModalidad() + "\n" +
                "Horario: " + taller.getHorario() + "\n" +
                "¿Me podrían brindar los medios de pago y requisitos?";
        enviarMensajeWhatsApp(context, mensaje);
    }

    public static void abrirPedidoCarrito(Context context, List<CartItem> items, double total, String notas) {
        StringBuilder sb = new StringBuilder();
        sb.append("¡Hola Mini Científicos! 🛒 Deseo realizar el siguiente pedido:\n\n");
        for (CartItem item : items) {
            sb.append("- ").append(item.getProducto().getNombre())
              .append(" x").append(item.getCantidad())
              .append(" (S/ ").append(String.format(Locale.US, "%.2f", item.getSubtotal())).append(")\n");
        }
        sb.append("\n*Total:* S/ ").append(String.format(Locale.US, "%.2f", total));
        if (notas != null && !notas.trim().isEmpty()) {
            sb.append("\n*Notas:* ").append(notas);
        }
        enviarMensajeWhatsApp(context, sb.toString());
    }

    public static void abrirPedidoCheckoutCompleto(Context context, List<CartItem> items, double subtotal,
                                                    String cupon, double descuento, double totalFinal,
                                                    DatosEnvioCliente envio) {
        StringBuilder sb = new StringBuilder();
        sb.append("¡Hola Mini Científicos! 🚀 Deseo confirmar mi pedido con los siguientes datos:\n\n");

        sb.append("🛒 *DETALLE DEL PEDIDO:*\n");
        if (items != null) {
            for (CartItem item : items) {
                sb.append("• ").append(item.getProducto().getNombre())
                  .append(" x").append(item.getCantidad())
                  .append(" - S/ ").append(String.format(Locale.US, "%.2f", item.getSubtotal())).append("\n");
            }
        }

        sb.append("\n*Subtotal:* S/ ").append(String.format(Locale.US, "%.2f", subtotal));
        if (cupon != null && !cupon.trim().isEmpty() && descuento > 0) {
            sb.append("\n*🏷️ Cupón aplicado:* ").append(cupon)
              .append(" (-S/ ").append(String.format(Locale.US, "%.2f", descuento)).append(")");
        }
        sb.append("\n*💰 TOTAL ESTIMADO:* S/ ").append(String.format(Locale.US, "%.2f", totalFinal));

        if (envio != null) {
            sb.append("\n\n📦 *DATOS DE ENVÍO:*\n");
            sb.append("👤 *Nombre:* ").append(envio.getNombreCompleto()).append("\n");
            sb.append("📞 *Celular:* ").append(envio.getCelular()).append("\n");
            if (envio.getCorreo() != null && !envio.getCorreo().trim().isEmpty()) {
                sb.append("✉️ *Correo:* ").append(envio.getCorreo()).append("\n");
            }
            sb.append("📍 *Dirección:* ").append(envio.getDireccion()).append("\n");
            sb.append("🏙️ *Ubicación:* ").append(envio.getDistrito())
              .append(", ").append(envio.getProvincia())
              .append(", ").append(envio.getDepartamento()).append("\n");
        }

        sb.append("\n🚚 *Nota:* Por favor confirmemos la disponibilidad y costo exacto de envío.");

        enviarMensajeWhatsApp(context, sb.toString());
    }

    public static void abrirConsultaContacto(Context context, String nombre, String email, String celular, String motivo, String mensajeLocal) {
        String mensaje = "🚀 *Transmisión Espacial de:* " + nombre + "\n" +
                "📧 *Email:* " + email + "\n" +
                "📱 *Celular:* " + celular + "\n" +
                "🎯 *Asunto:* " + motivo + "\n\n" +
                "📝 *Mensaje:* " + mensajeLocal;
        enviarMensajeWhatsApp(context, mensaje);
    }

    public static void reenviarPedidoHistorial(Context context,
                                               com.icsm.minicientificos_android.data.local.entity.PedidoHistorialEntity pedido,
                                               List<com.icsm.minicientificos_android.data.local.entity.CartItemEntity> items) {
        if (context == null || pedido == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append("¡Hola Mini Científicos! 🚀 Reenvío el detalle de mi pedido *")
                .append(pedido.codigoOrden != null ? pedido.codigoOrden : "").append("*:\n\n");

        sb.append("🛒 *DETALLE DEL PEDIDO:*\n");
        if (items != null && !items.isEmpty()) {
            for (com.icsm.minicientificos_android.data.local.entity.CartItemEntity item : items) {
                double sub = item.precioUnitario * item.cantidad;
                sb.append("• ").append(item.nombre)
                        .append(" x").append(item.cantidad)
                        .append(" - S/ ").append(String.format(Locale.US, "%.2f", sub)).append("\n");
            }
        } else if (pedido.resumenTextoLegible != null) {
            sb.append("• ").append(pedido.resumenTextoLegible).append("\n");
        }

        sb.append("\n*Subtotal:* S/ ").append(String.format(Locale.US, "%.2f", pedido.subtotal));
        if (pedido.cuponAplicado != null && !pedido.cuponAplicado.trim().isEmpty() && pedido.descuento > 0) {
            sb.append("\n*🏷️ Cupón aplicado:* ").append(pedido.cuponAplicado)
                    .append(" (-S/ ").append(String.format(Locale.US, "%.2f", pedido.descuento)).append(")");
        }
        sb.append("\n*💰 TOTAL ESTIMADO:* S/ ").append(String.format(Locale.US, "%.2f", pedido.totalFinal));

        sb.append("\n\n📦 *DATOS DE ENVÍO:*\n");
        sb.append("👤 *Nombre:* ").append(pedido.nombreCliente != null ? pedido.nombreCliente : "").append("\n");
        sb.append("📞 *Celular:* ").append(pedido.celularCliente != null ? pedido.celularCliente : "").append("\n");
        sb.append("📍 *Dirección:* ").append(pedido.direccionCompleta != null ? pedido.direccionCompleta : "").append("\n");
        sb.append("🕒 *Fecha de orden:* ").append(pedido.fechaHora != null ? pedido.fechaHora : "");

        enviarMensajeWhatsApp(context, sb.toString());
    }

    public static void abrirSoporteDirecto(Context context, String mensaje) {
        enviarMensajeWhatsApp(context, mensaje);
    }

    private static void enviarMensajeWhatsApp(Context context, String mensaje) {
        try {
            String url = "https://wa.me/" + WHATSAPP_NUMBER + "?text=" + URLEncoder.encode(mensaje, "UTF-8");
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));

            boolean isWhatsappInstalled = isPackageInstalled(context, "com.whatsapp") || isPackageInstalled(context, "com.whatsapp.w4b");

            if (isWhatsappInstalled) {
                intent.setPackage(isPackageInstalled(context, "com.whatsapp") ? "com.whatsapp" : "com.whatsapp.w4b");
            }

            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "No se pudo abrir WhatsApp", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    private static boolean isPackageInstalled(Context context, String packageName) {
        try {
            context.getPackageManager().getPackageInfo(packageName, PackageManager.GET_ACTIVITIES);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}