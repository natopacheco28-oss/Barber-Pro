package com.barberpro.app;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Guarda y programa los recordatorios de citas con AlarmManager.
 * Las alarmas se conservan en SharedPreferences para reprogramarlas
 * después de reiniciar el teléfono, actualizar la app o cambiar la hora
 * o la zona horaria. La hora del aviso se calcula con la fecha y hora
 * local de la cita, no con una marca de tiempo fija.
 */
final class ReminderScheduler {
    static final String PREFS = "barber_reminders";
    static final String KEY_REMINDERS = "reminders";
    static final String KEY_PENDING = "pending_bell";
    static final String CHANNEL_ID = "barber_appointments";

    static class Reminder {
        String key = "";
        String appointmentId = "";
        String title = "";
        String body = "";
        String date = "";
        String startTime = "";
        int minutesBefore = -1;
        long triggerAt = 0;
    }

    private ReminderScheduler() {}

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null || nm.getNotificationChannel(CHANNEL_ID) != null) return;
        NotificationChannel channel = new NotificationChannel(
            CHANNEL_ID,
            "Recordatorios de citas",
            NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription("Avisos de citas próximas de Barber Pro");
        channel.enableVibration(true);
        channel.setShowBadge(true);
        nm.createNotificationChannel(channel);
    }

    private static List<Reminder> readReminders(Context context) {
        List<Reminder> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs(context).getString(KEY_REMINDERS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Reminder r = new Reminder();
                r.key = o.optString("key", "");
                r.appointmentId = o.optString("appointmentId", "");
                r.title = o.optString("title", "Recordatorio de cita");
                r.body = o.optString("body", "");
                r.date = o.optString("date", "");
                r.startTime = o.optString("startTime", "");
                r.minutesBefore = o.has("minutesBefore") ? o.optInt("minutesBefore", -1) : -1;
                r.triggerAt = o.optLong("triggerAt", 0);
                if (!r.appointmentId.isEmpty() && r.triggerAt > 0) list.add(r);
            }
        } catch (Exception ignored) {
            // Datos dañados: se empieza de cero.
        }
        return list;
    }

    private static void writeReminders(Context context, List<Reminder> reminders) {
        JSONArray arr = new JSONArray();
        for (Reminder r : reminders) {
            try {
                JSONObject o = new JSONObject();
                o.put("key", r.key);
                o.put("appointmentId", r.appointmentId);
                o.put("title", r.title);
                o.put("body", r.body);
                o.put("date", r.date);
                o.put("startTime", r.startTime);
                o.put("minutesBefore", r.minutesBefore);
                o.put("triggerAt", r.triggerAt);
                arr.put(o);
            } catch (Exception ignored) {
                // Registro inválido: se omite.
            }
        }
        prefs(context).edit().putString(KEY_REMINDERS, arr.toString()).apply();
    }

    /** Inicio de la cita en hora local del teléfono; 0 si los datos no son válidos. */
    private static long localStart(String date, String startTime) {
        try {
            if (date == null || startTime == null) return 0;
            String[] d = date.split("-");
            String[] t = startTime.split(":");
            if (d.length != 3 || t.length < 2) return 0;
            int year = Integer.parseInt(d[0]);
            int month = Integer.parseInt(d[1]);
            int day = Integer.parseInt(d[2]);
            int hour = Integer.parseInt(t[0]);
            int minute = Integer.parseInt(t[1]);
            Calendar cal = Calendar.getInstance();
            cal.clear();
            cal.setLenient(false);
            cal.set(year, month - 1, day, hour, minute, 0);
            return cal.getTimeInMillis();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Calcula cuándo debe sonar el aviso con la hora local actual del teléfono.
     * Si la cita ya cambió de fecha o de zona horaria, se recalcula. Si no hay
     * fecha/hora local guardada, se usa la marca de tiempo recibida.
     */
    private static long computeTriggerAt(Reminder r, long now) {
        long startAt = localStart(r.date, r.startTime);
        if (startAt <= 0 || r.minutesBefore < 0) return r.triggerAt;
        long triggerAt = startAt - r.minutesBefore * 60000L;
        if (triggerAt <= now) {
            // El aviso ya venció pero la cita sigue siendo futura: avisa enseguida.
            if (startAt > now) return now + 2000;
            return 0;
        }
        return triggerAt;
    }

    private static int requestCode(String appointmentId) {
        return appointmentId.hashCode() & 0x7fffffff;
    }

    static int notificationId(String appointmentId) {
        return appointmentId.hashCode() & 0x7fffffff;
    }

    private static PendingIntent alarmIntent(Context context, Reminder reminder, int flags) {
        Intent intent = new Intent(context, AppointmentReminderReceiver.class);
        intent.setAction("com.barberpro.app.REMINDER_" + reminder.appointmentId);
        intent.putExtra("key", reminder.key);
        intent.putExtra("appointmentId", reminder.appointmentId);
        intent.putExtra("title", reminder.title);
        intent.putExtra("body", reminder.body);
        return PendingIntent.getBroadcast(
            context,
            requestCode(reminder.appointmentId),
            intent,
            flags | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static void scheduleAlarm(Context context, Reminder reminder) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = alarmIntent(context, reminder, PendingIntent.FLAG_UPDATE_CURRENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAt, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAt, pi);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAt, pi);
        } else {
            am.set(AlarmManager.RTC_WAKEUP, reminder.triggerAt, pi);
        }
    }

    private static void cancelAlarm(Context context, Reminder reminder) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = alarmIntent(context, reminder, PendingIntent.FLAG_UPDATE_CURRENT);
        am.cancel(pi);
        pi.cancel();
    }

    /** Reemplaza todas las alarmas programadas por la lista nueva. */
    static synchronized void sync(Context context, List<Reminder> incoming) {
        Context app = context.getApplicationContext();
        ensureChannel(app);
        for (Reminder old : readReminders(app)) {
            cancelAlarm(app, old);
        }
        long now = System.currentTimeMillis();
        List<Reminder> active = new ArrayList<>();
        for (Reminder r : incoming) {
            if (r.appointmentId == null || r.appointmentId.isEmpty()) continue;
            long triggerAt = computeTriggerAt(r, now);
            if (triggerAt <= now) continue; // Solo avisos futuros.
            r.triggerAt = triggerAt;
            active.add(r);
            scheduleAlarm(app, r);
        }
        writeReminders(app, active);
    }

    /** Vuelve a programar las alarmas guardadas (reinicio, actualización o cambio de hora). */
    static synchronized void rescheduleAll(Context context) {
        Context app = context.getApplicationContext();
        ensureChannel(app);
        long now = System.currentTimeMillis();
        List<Reminder> stored = readReminders(app);
        List<Reminder> active = new ArrayList<>();
        boolean changed = false;
        for (Reminder r : stored) {
            long triggerAt = computeTriggerAt(r, now);
            if (triggerAt > now) {
                if (triggerAt != r.triggerAt) changed = true;
                r.triggerAt = triggerAt;
                active.add(r);
                scheduleAlarm(app, r);
            } else {
                cancelAlarm(app, r);
                changed = true;
            }
        }
        if (changed || active.size() != stored.size()) writeReminders(app, active);
    }

    static synchronized void removeReminder(Context context, String appointmentId) {
        List<Reminder> list = readReminders(context);
        List<Reminder> active = new ArrayList<>();
        for (Reminder r : list) {
            if (!r.appointmentId.equals(appointmentId)) active.add(r);
        }
        writeReminders(context, active);
    }

    /** Guarda el aviso para que la campanita lo muestre al abrir o usar la app. */
    static synchronized void addPendingBell(Context context, String key, String appointmentId, String title, String body, long createdAt) {
        try {
            SharedPreferences p = prefs(context);
            JSONArray arr = new JSONArray(p.getString(KEY_PENDING, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject existing = arr.optJSONObject(i);
                if (existing != null && !key.isEmpty() && key.equals(existing.optString("key", ""))) return;
            }
            JSONObject o = new JSONObject();
            o.put("key", key);
            o.put("appointmentId", appointmentId);
            o.put("title", title);
            o.put("body", body);
            o.put("createdAt", createdAt);
            arr.put(o);
            while (arr.length() > 50) arr.remove(0);
            p.edit().putString(KEY_PENDING, arr.toString()).apply();
        } catch (Exception ignored) {
            // Sin espacio o datos inválidos.
        }
    }

    static synchronized JSONArray takePendingBell(Context context) {
        SharedPreferences p = prefs(context);
        JSONArray arr = new JSONArray();
        try {
            arr = new JSONArray(p.getString(KEY_PENDING, "[]"));
        } catch (Exception ignored) {
            // Sin avisos pendientes.
        }
        p.edit().putString(KEY_PENDING, "[]").apply();
        return arr;
    }
}
