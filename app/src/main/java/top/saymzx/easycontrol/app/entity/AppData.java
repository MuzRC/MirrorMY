package top.saymzx.easycontrol.app.entity;

import android.annotation.SuppressLint;
import android.content.ClipboardManager;
import android.content.Context;
import android.hardware.SensorManager;
import android.hardware.usb.UsbManager;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.view.WindowManager;

import top.saymzx.easycontrol.app.MainActivity;
import top.saymzx.easycontrol.app.adb.AdbKeyPair;
import top.saymzx.easycontrol.app.helper.DbHelper;
import top.saymzx.easycontrol.app.helper.PublicTools;

public class AppData {
  @SuppressLint("StaticFieldLeak")
  public static Context applicationContext;
  @SuppressLint("StaticFieldLeak")
  public static MainActivity mainActivity;
  public static Handler uiHandler;

  public static DbHelper dbHelper;
  public static AdbKeyPair keyPair;

  public static ClipboardManager clipBoard;
  public static WifiManager wifiManager;
  public static UsbManager usbManager;
  public static WindowManager windowManager;
  public static SensorManager sensorManager;

  public static Setting setting;

  public static void init(MainActivity m) {
    mainActivity = m;
    ensureInit(m);
  }

  public static void ensureInit(Context context) {
    if (context == null) return;
    if (applicationContext == null) applicationContext = context.getApplicationContext();
    if (uiHandler == null) uiHandler = new Handler(applicationContext.getMainLooper());
    if (dbHelper == null) dbHelper = new DbHelper(applicationContext);
    if (clipBoard == null) clipBoard = (ClipboardManager) applicationContext.getSystemService(Context.CLIPBOARD_SERVICE);
    if (wifiManager == null) wifiManager = (WifiManager) applicationContext.getSystemService(Context.WIFI_SERVICE);
    if (usbManager == null) usbManager = (UsbManager) applicationContext.getSystemService(Context.USB_SERVICE);
    if (windowManager == null) windowManager = (WindowManager) applicationContext.getSystemService(Context.WINDOW_SERVICE);
    if (sensorManager == null) sensorManager = (SensorManager) applicationContext.getSystemService(Context.SENSOR_SERVICE);
    if (setting == null) setting = new Setting(applicationContext.getSharedPreferences("setting", Context.MODE_PRIVATE));
    if (keyPair == null) keyPair = PublicTools.readAdbKeyPair();
  }
}
