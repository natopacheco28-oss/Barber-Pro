package com.barberpro.app;

import android.Manifest;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

/**
 * Recibe la alarma de una cita y publica la notificación local en la barra
 * del teléfono. No abre la app: solo la abre si el usuario toca la notificación.
 */
public class AppointmentReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String appointmentId = intent.getStringExtra("appointmentId");
        if (appointmentId == null || appointmentId.isEmpty()) return;

        String key = intent.getStringExtra("key");
        if (key == null) key = "";
        String title = intent.getStringExtra("title");
        if (title == null || title.isEmpty()) title = "Recordatorio de cita";
        String body = intent.getStringExtra("body");
        if (body == null) body = "";

        ReminderScheduler.ensureChannel(context);
        ReminderScheduler.removeReminder(context, appointmentId);
        ReminderScheduler.addPendingBell(context, key, appointmentId, title, body, System.currentTimeMillis());
        postNotification(context, appointmentId, title, body);
    }

    private void postNotification(Context context, String appointmentId, String title, String body) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
            context,
            ReminderScheduler.notificationId(appointmentId),
            open,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent);
        nm.notify(ReminderScheduler.notificationId(appointmentId), builder.build());
    }
}
