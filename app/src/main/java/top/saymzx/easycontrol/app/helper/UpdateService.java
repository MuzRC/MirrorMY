package top.saymzx.easycontrol.app.helper;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;

import top.saymzx.easycontrol.app.R;

public class UpdateService extends Service {
  public static final String ACTION_START_DOWNLOAD = "top.saymzx.easycontrol.app.START_UPDATE_DOWNLOAD";
  public static final String EXTRA_URL = "apk_url";
  public static final String EXTRA_VERSION = "version_name";
  private static final String CHANNEL_ID = "mirrormy_updater";
  private static final int NOTIF_ID = 2026;

  private static final AtomicBoolean isDownloading = new AtomicBoolean(false);
  private static final AtomicBoolean isInstalling = new AtomicBoolean(false);

  private PowerManager.WakeLock wakeLock;
  private WifiManager.WifiLock wifiLock;

  public static boolean isBusy() {
    return isDownloading.get();
  }

  @Override
  public void onCreate() {
    super.onCreate();
    createNotificationChannel();
  }

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) {
    if (intent == null || !ACTION_START_DOWNLOAD.equals(intent.getAction())) {
      stopSelf();
      return START_NOT_STICKY;
    }
    String url = intent.getStringExtra(EXTRA_URL);
    String version = intent.getStringExtra(EXTRA_VERSION);
    if (url == null || url.isEmpty()) {
      stopSelf();
      return START_NOT_STICKY;
    }
    if (!isDownloading.compareAndSet(false, true)) {
      return START_NOT_STICKY;
    }
    isInstalling.set(false);

    Notification initialNotif = buildNotification(getString(R.string.update_downloading) + " " + (version != null ? version : ""), 0, true);
    if (Build.VERSION.SDK_INT >= 34) {
      startForeground(NOTIF_ID, initialNotif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
    } else {
      startForeground(NOTIF_ID, initialNotif);
    }

    acquireLocks();
    new Thread(() -> downloadAndInstall(url, version)).start();
    return START_NOT_STICKY;
  }

  private void acquireLocks() {
    try {
      PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
      if (pm != null) {
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MirrorMY:UpdateWakeLock");
        wakeLock.acquire(15 * 60 * 1000L);
      }
      WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
      if (wm != null) {
        wifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "MirrorMY:UpdateWifiLock");
        wifiLock.acquire();
      }
    } catch (Exception ignored) {
    }
  }

  private void releaseLocks() {
    try {
      if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
      if (wifiLock != null && wifiLock.isHeld()) wifiLock.release();
    } catch (Exception ignored) {
    }
  }

  private void downloadAndInstall(String apkUrl, String version) {
    HttpURLConnection conn = null;
    InputStream in = null;
    FileOutputStream out = null;
    try {
      File dir = new File(getFilesDir(), "updates");
      if (!dir.exists()) dir.mkdirs();
      File apkFile = new File(dir, "MirrorMY-update.apk");
      if (apkFile.exists()) apkFile.delete();

      URL url = new URL(apkUrl);
      conn = (HttpURLConnection) url.openConnection();
      conn.setConnectTimeout(15000);
      conn.setReadTimeout(30000);
      conn.setInstanceFollowRedirects(true);
      conn.connect();

      int total = conn.getContentLength();
      in = conn.getInputStream();
      out = new FileOutputStream(apkFile);

      byte[] buf = new byte[16384];
      long downloaded = 0;
      int len;
      int lastProgress = -1;
      NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

      while ((len = in.read(buf)) != -1) {
        out.write(buf, 0, len);
        downloaded += len;
        if (total > 0) {
          int progress = (int) ((downloaded * 100L) / total);
          if (progress != lastProgress && nm != null) {
            lastProgress = progress;
            nm.notify(NOTIF_ID, buildNotification(getString(R.string.update_downloading) + " " + progress + "%", progress, false));
          }
        }
      }
      out.flush();
      out.close();
      out = null;

      if (isInstalling.compareAndSet(false, true)) {
        triggerInstall(apkFile, version);
      }
    } catch (Exception e) {
      NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm != null) {
        nm.notify(NOTIF_ID, buildNotification(getString(R.string.update_failed), 0, false));
      }
    } finally {
      try { if (in != null) in.close(); } catch (Exception ignored) {}
      try { if (out != null) out.close(); } catch (Exception ignored) {}
      if (conn != null) conn.disconnect();
      isDownloading.set(false);
      releaseLocks();
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        stopForeground(STOP_FOREGROUND_DETACH);
      } else {
        stopForeground(false);
      }
      stopSelf();
    }
  }

  private void triggerInstall(File apkFile, String version) {
    try {
      Uri apkUri = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
        ? UpdateFileProvider.getUriForFile(this, apkFile)
        : Uri.fromFile(apkFile);

      Intent installIntent = new Intent(Intent.ACTION_VIEW);
      installIntent.setDataAndType(apkUri, "application/vnd.android.package-archive");
      installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      }

      PendingIntent pi = PendingIntent.getActivity(
        this, 0, installIntent,
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE : PendingIntent.FLAG_UPDATE_CURRENT
      );
      NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm != null) {
        Notification.Builder nb = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
          ? new Notification.Builder(this, CHANNEL_ID)
          : new Notification.Builder(this);
        nb.setContentTitle(getString(R.string.app_name))
          .setContentText(getString(R.string.update_ready_install) + (version != null ? " " + version : ""))
          .setSmallIcon(R.mipmap.ic_launcher)
          .setContentIntent(pi)
          .setAutoCancel(true);
        nm.notify(NOTIF_ID, nb.build());
      }
      startActivity(installIntent);
    } catch (Exception ignored) {
    }
  }

  private Notification buildNotification(String text, int progress, boolean indeterminate) {
    Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
      ? new Notification.Builder(this, CHANNEL_ID)
      : new Notification.Builder(this);
    builder.setContentTitle(getString(R.string.app_name))
      .setContentText(text)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setOngoing(isDownloading.get());
    if (isDownloading.get()) {
      builder.setProgress(100, progress, indeterminate);
    }
    return builder.build();
  }

  private void createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "MirrorMY Update", NotificationManager.IMPORTANCE_LOW);
      NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm != null) nm.createNotificationChannel(channel);
    }
  }

  @Override
  public void onDestroy() {
    releaseLocks();
    super.onDestroy();
  }

  @Override
  public IBinder onBind(Intent intent) {
    return null;
  }
}
