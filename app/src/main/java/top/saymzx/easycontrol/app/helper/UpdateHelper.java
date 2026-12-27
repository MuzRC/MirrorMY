package top.saymzx.easycontrol.app.helper;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

import top.saymzx.easycontrol.app.BuildConfig;
import top.saymzx.easycontrol.app.R;

public class UpdateHelper {
  private static final String VERSION_JSON_URL = "https://raw.githubusercontent.com/MuzRC/MirrorMY/main/version.json";
  private static final int REQ_POST_NOTIFICATIONS = 2027;

  public static void checkForUpdate(Activity activity) {
    if (UpdateService.isBusy()) {
      Toast.makeText(activity, activity.getString(R.string.update_in_progress), Toast.LENGTH_SHORT).show();
      return;
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
        activity.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_POST_NOTIFICATIONS);
      }
    }
    Toast.makeText(activity, activity.getString(R.string.update_checking), Toast.LENGTH_SHORT).show();
    new Thread(() -> {
      HttpURLConnection conn = null;
      try {
        URL url = new URL(VERSION_JSON_URL);
        conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.connect();

        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();

        JSONObject json = new JSONObject(sb.toString());
        String latestVersion = json.optString("latestVersion", json.optString("versionName", BuildConfig.VERSION_NAME));
        int latestCode = json.optInt("versionCode", BuildConfig.VERSION_CODE);
        String apkUrl = json.optString("downloadUrl", json.optString("apkUrl", json.optString("url", "")));
        String notes = json.optString("releaseNotes", "");

        activity.runOnUiThread(() -> {
          if (activity.isFinishing()) return;
          if (latestCode > BuildConfig.VERSION_CODE && !apkUrl.isEmpty()) {
            new AlertDialog.Builder(activity)
              .setTitle(activity.getString(R.string.update_available) + " v" + latestVersion)
              .setMessage(notes.isEmpty() ? activity.getString(R.string.update_confirm_msg) : notes)
              .setPositiveButton(R.string.update_download_now, (d, w) -> checkInstallPermissionAndDownload(activity, apkUrl, latestVersion))
              .setNegativeButton(android.R.string.cancel, null)
              .show();
          } else {
            Toast.makeText(activity, activity.getString(R.string.update_up_to_date), Toast.LENGTH_SHORT).show();
          }
        });
      } catch (Exception e) {
        activity.runOnUiThread(() -> {
          if (!activity.isFinishing()) {
            Toast.makeText(activity, activity.getString(R.string.update_check_failed), Toast.LENGTH_SHORT).show();
          }
        });
      } finally {
        if (conn != null) conn.disconnect();
      }
    }).start();
  }

  private static void checkInstallPermissionAndDownload(Activity activity, String apkUrl, String version) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.getPackageManager().canRequestPackageInstalls()) {
      new AlertDialog.Builder(activity)
        .setTitle(R.string.update_install_perm_title)
        .setMessage(R.string.update_install_perm_msg)
        .setPositiveButton(R.string.main_float_permission_button, (d, w) -> {
          try {
            Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(intent);
          } catch (Exception ignored) {
          }
        })
        .setNeutralButton(R.string.update_download_anyway, (d, w) -> startDownload(activity, apkUrl, version))
        .setNegativeButton(android.R.string.cancel, null)
        .show();
      return;
    }
    startDownload(activity, apkUrl, version);
  }

  private static void startDownload(Activity activity, String apkUrl, String version) {
    Intent intent = new Intent(activity, UpdateService.class);
    intent.setAction(UpdateService.ACTION_START_DOWNLOAD);
    intent.putExtra(UpdateService.EXTRA_URL, apkUrl);
    intent.putExtra(UpdateService.EXTRA_VERSION, version);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      activity.startForegroundService(intent);
    } else {
      activity.startService(intent);
    }
    Toast.makeText(activity, activity.getString(R.string.update_started_bg), Toast.LENGTH_SHORT).show();
  }
}
