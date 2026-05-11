package logic;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import ui.MainActivity;
import data.Habit;

public class AlarmReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "HabitIndividualChannel";

    @Override
    public void onReceive(Context context, Intent intent) {
        int habitId = intent.getIntExtra("HABIT_ID", -1);
        String habitName = intent.getStringExtra("HABIT_NAME");

        if (habitId == -1 || habitName == null) return;

        HabitManager manager = new HabitManager();
        manager.init(context);

        HabitItem targetItem = null;
        for (HabitItem item : manager.getHabits()) {
            if (item.habit != null && item.habit.id == habitId) {
                targetItem = item;
                break;
            }
        }

        if (targetItem != null && !targetItem.habit.isArchived) {
            if (!targetItem.isCompletedToday()) {
                sendNotification(context, habitId, habitName);
            }

            rescheduleForNextDay(context, targetItem.habit);
        }
    }

    private void rescheduleForNextDay(Context context, Habit habit) {
        if (habit.notificationTime == null || habit.notificationTime.isEmpty()) return;

        String[] timeParts = habit.notificationTime.split(":");
        int hour = Integer.parseInt(timeParts[0]);
        int minute = Integer.parseInt(timeParts[1]);

        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.set(java.util.Calendar.HOUR_OF_DAY, hour);
        calendar.set(java.util.Calendar.MINUTE, minute);
        calendar.set(java.util.Calendar.SECOND, 0);

        calendar.add(java.util.Calendar.DAY_OF_YEAR, 1);

        android.app.AlarmManager alarmManager = (android.app.AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent nextIntent = new Intent(context, AlarmReceiver.class);
        nextIntent.putExtra("HABIT_ID", habit.id);
        nextIntent.putExtra("HABIT_NAME", habit.name);

        android.app.PendingIntent pendingIntent = android.app.PendingIntent.getBroadcast(
                context,
                habit.id,
                nextIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            } else {
                alarmManager.setExact(android.app.AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            }
        }
    }

    private void sendNotification(Context context, int habitId, String habitName) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Персональные напоминания",
                    NotificationManager.IMPORTANCE_HIGH
            );
            nm.createNotificationChannel(channel);
        }

        Intent mainIntent = new Intent(context, MainActivity.class);
        mainIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                habitId,
                mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String messageText = "Не забудь выполнить привычку: " + habitName;

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Время пришло!")
                .setContentText(messageText)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(messageText));

        nm.notify(habitId, builder.build());
    }
}