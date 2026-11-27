package com.xun555.multitimer;

import android.os.Bundle;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
  @Override
  public void onCreate(Bundle savedInstanceState) {
    // 注册自定义系统闹钟插件（必须在 super.onCreate 之前）
    registerPlugin(TimerAlarmPlugin.class);
    super.onCreate(savedInstanceState);
  }
}
