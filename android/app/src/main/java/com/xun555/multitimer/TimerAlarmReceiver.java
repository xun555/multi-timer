package com.xun555.multitimer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;

import androidx.core.app.NotificationCompat;

/**
 * 闹钟触发时执行：亮屏 + 响铃（闹钟音量）+ 全屏通知。
 */
public class TimerAlarmReceiver extends BroadcastReceiver {

  /** 使用独立渠道，保证是"闹钟音量 + 强提醒"，不受旧渠道影响 */
  public static final String CHANNEL_ID = "timer_alarm_v2";

  @Override
  public void onReceive(Context context, Intent intent) {
    int id = intent.getIntExtra("id", 0);
    String title = intent.getStringExtra("title");
    String body = intent.getStringExtra("body");
    if (title == null || title.isEmpty()) title = "⏰ 计时提醒";
    if (body == null || body.isEmpty()) body = "时间到！";

    NotificationManager nm =
        (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    if (nm == null) return;

    // 1) 创建闹钟级通知渠道（声音走"闹钟音量"，振动更长）
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      NotificationChannel ch =
          new NotificationChannel(CHANNEL_ID, "倒计时闹钟", NotificationManager.IMPORTANCE_HIGH);
      ch.setDescription("倒计时结束时的响铃提醒");
      ch.enableVibration(true);
      ch.setVibrationPattern(new long[] {0, 600, 400, 600, 400, 600});
      ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
      AudioAttributes attrs =
          new AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ALARM)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build();
      Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
      if (sound == null) sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
      if (sound != null) ch.setSound(sound, attrs);
      nm.createNotificationChannel(ch);
    }

    // 2) 点通知 → 打开 APP
    Intent openIntent = new Intent(context, MainActivity.class);
    openIntent.setFlags(
        Intent.FLAG_ACTIVITY_NEW_TASK
            | Intent.FLAG_ACTIVITY_CLEAR_TOP
            | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    openIntent.putExtra("alarm_task_id", id);
    int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
    PendingIntent contentPi = PendingIntent.getActivity(context, id, openIntent, piFlags);

    // 3) 组装通知
    NotificationCompat.Builder b =
        new NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .setFullScreenIntent(contentPi, true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true);

    int notifyId = id == 0 ? 20260001 : id;
    try {
      nm.notify(notifyId, b.build());
    } catch (SecurityException ignored) {
      // 通知权限被拒时无法弹出，但闹钟已触发
    }

    // 4) 尝试点亮屏幕（部分系统在高优先级通知下会自动亮屏）
    try {
      PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
      if (pm != null) {
        PowerManager.WakeLock wl =
            pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK
                    | PowerManager.ACQUIRE_CAUSES_WAKEUP
                    | PowerManager.ON_AFTER_RELEASE,
                "MultiTimer:alarmScreen");
        wl.acquire(8000);
      }
    } catch (Exception ignored) {
    }
  }
}
