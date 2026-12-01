package com.icsm.minicientificos_android.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.icsm.minicientificos_android.MainActivity;
import com.icsm.minicientificos_android.R;
import com.icsm.minicientificos_android.data.local.entity.AgendaTallerEntity;

public class CientificoNotificationHelper {

    private static final String TAG = "CientificoNotification";
    public static final String CHANNEL_ID = "canal_laboratorio_minicientificos";
    public static final String CHANNEL_NAME = "Alertas del Laboratorio Mini Científicos";

    public static void crearCanalNotificaciones(Context context) {
        if (context == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notificaciones de talleres guardados y experimentos de Titan y Tesla");
            channel.enableVibration(true);

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @SuppressWarnings("MissingPermission")
    public static void mostrarNotificacionTaller(Context context, AgendaTallerEntity item) {
        if (context == null || item == null) return;

        try {
            crearCanalNotificaciones(context);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(context, "android.permission.POST_NOTIFICATIONS")
                        != PackageManager.PERMISSION_GRANTED) {
                    Log.w(TAG, "Permiso POST_NOTIFICATIONS no concedido. Se omitió la notificación.");
                    return;
                }
            }

            Intent intent = new Intent(context, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent pendingIntent = PendingIntent.getActivity(
                    context,
                    (int) System.currentTimeMillis(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0)
            );

            String titulo = "🚀 ¡Recordatorio de Taller Mini Científicos!";
            String mensaje = "¡Hola futuro científico! Titan y Tesla te recuerdan que guardaste el taller «"
                    + item.tituloTaller + "» (" + item.horario + "). ¡Prepara tu curiosidad y tus materiales!";

            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_flask)
                    .setContentTitle(titulo)
                    .setContentText(mensaje)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(mensaje))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent);

            NotificationManagerCompat manager = NotificationManagerCompat.from(context);
            int notificationId = Math.abs(item.tallerId.hashCode());
            try {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(context, "android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED) {
                    manager.notify(notificationId, builder.build());
                }
            } catch (Throwable ignored) {
            }

        } catch (Throwable e) {
            Log.e(TAG, "Error al mostrar notificación: " + e.getMessage());
        }
    }
}
