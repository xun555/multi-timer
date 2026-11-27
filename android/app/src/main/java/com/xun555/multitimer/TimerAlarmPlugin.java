package com.xun555.multitimer;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/**
 * 系统级闹钟：用 AlarmManager.setAlarmClock 设置提醒。
 * 这是安卓系统会给"最高优先级"的定时方式（状态栏显示闹钟图标），
 * 息屏 / Doze / 应用被后台限制时依然准时触发。
 */
@CapacitorPlugin(name = "TimerAlarm")
public class TimerAlarmPlugin extends Plugin {

  public static final String ACTION_ALARM = "com.xun555.multitimer.ALARM";

  @PluginMethod
  public void schedule(PluginCall call) {
    Integer idRaw = call.getInt("id");
    Long atRaw = call.getLong("at");
    if (idRaw == null || atRaw == null || atRaw <= 0) {
      call.reject("bad args");
      return;
    }
    int id = idRaw;
    long at = atRaw;
    String title = call.getString("title", "计时提醒");
    String body = call.getString("body", "时间到！");

    Context ctx = getContext();
    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
    if (am == null) {
      call.reject("no alarm manager");
      return;
    }

    Intent intent = new Intent(ctx, TimerAlarmReceiver.class);
    intent.setAction(ACTION_ALARM);
    intent.putExtra("id", id);
    intent.putExtra("title", title);
    intent.putExtra("body", body);

    int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
    PendingIntent pi = PendingIntent.getBroadcast(ctx, id, intent, flags);

    try {
      // setAlarmClock 会被系统当作"闹钟"处理，最不容易被省电策略拦截
      AlarmManager.AlarmClockInfo info = new AlarmManager.AlarmClockInfo(at, pi);
      am.setAlarmClock(info, pi);
      JSObject ret = new JSObject();
      ret.put("ok", true);
      call.resolve(ret);
    } catch (SecurityException se) {
      // 没有精确闹钟权限时退化为 inexact 提醒（仍会在 Doze 里唤醒）
      try {
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        JSObject ret = new JSObject();
        ret.put("ok", true);
        ret.put("fallback", true);
        call.resolve(ret);
      } catch (Exception e) {
        call.reject("schedule failed: " + e.getMessage());
      }
    } catch (Exception e) {
      call.reject("schedule failed: " + e.getMessage());
    }
  }

  @PluginMethod
  public void cancel(PluginCall call) {
    Integer idRaw = call.getInt("id");
    if (idRaw == null) {
      call.reject("bad args");
      return;
    }
    int id = idRaw;
    Context ctx = getContext();
    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);

    Intent intent = new Intent(ctx, TimerAlarmReceiver.class);
    intent.setAction(ACTION_ALARM);
    int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
    PendingIntent pi = PendingIntent.getBroadcast(ctx, id, intent, flags);
    if (am != null) am.cancel(pi);
    pi.cancel();
    call.resolve();
  }
}
