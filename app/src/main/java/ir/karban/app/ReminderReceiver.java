package ir.karban.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class ReminderReceiver extends BroadcastReceiver {
    public static final String CHANNEL_ID = "karban_reminders";

    @Override public void onReceive(Context context, Intent intent) {
        String title = intent.getStringExtra("task_title");
        if (title == null || title.trim().isEmpty()) title = "یک کار در انتظار انجام است";
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "یادآوری کارها", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("یادآوری زمان انجام وظایف ثبت‌شده در کاربان");
            manager.createNotificationChannel(channel);
        }

        android.app.Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new android.app.Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new android.app.Notification.Builder(context);
        }
        builder.setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("یادآوری کاربان")
                .setContentText(title)
                .setAutoCancel(true)
                .setCategory(android.app.Notification.CATEGORY_REMINDER);
        manager.notify((int) intent.getLongExtra("task_id", System.currentTimeMillis()), builder.build());
    }
}
