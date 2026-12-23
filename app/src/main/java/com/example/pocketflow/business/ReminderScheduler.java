package com.example.pocketflow.business;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import com.example.pocketflow.R;
import com.example.pocketflow.model.RecurringSchedule;
import java.time.LocalDate;
import java.time.ZoneId;

/** Schedules local due reminders and reports notification-permission availability. */
public final class ReminderScheduler {
    public static final String CHANNEL_ID = "recurring_due";
    private ReminderScheduler() { }
    public static boolean hasPermission(Context context) {
        return Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }
    public static boolean schedule(Context context, RecurringSchedule schedule) {
        if (schedule == null || !RecurringSchedule.ACTIVE.equals(schedule.getStatus()) || !hasPermission(context)) return false;
        createChannel(context);
        long trigger = LocalDate.parse(schedule.getNextDueDate()).atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        if (trigger <= System.currentTimeMillis()) trigger = System.currentTimeMillis() + 60_000L;
        Intent intent = new Intent(context, RecurringReminderReceiver.class)
                .putExtra("schedule_id", schedule.getId()).putExtra("description", schedule.getDescription());
        PendingIntent pending = PendingIntent.getBroadcast(context, (int) schedule.getId(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending);
        return true;
    }
    public static void cancel(Context context, long scheduleId) {
        Intent intent = new Intent(context, RecurringReminderReceiver.class);
        PendingIntent pending = PendingIntent.getBroadcast(context, (int) scheduleId, intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pending != null) {
            AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            alarms.cancel(pending); pending.cancel();
        }
    }
    static void show(Context context, long id, String description) {
        if (!hasPermission(context)) return;
        createChannel(context);
        android.app.Notification notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(context.getString(R.string.recurring_reminder_title))
                .setContentText(context.getString(R.string.recurring_reminder_text, description))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT).setAutoCancel(true).build();
        NotificationManagerCompat.from(context).notify((int) id, notification);
    }
    private static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            manager.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                    context.getString(R.string.recurring_reminder_channel), NotificationManager.IMPORTANCE_DEFAULT));
        }
    }
}
