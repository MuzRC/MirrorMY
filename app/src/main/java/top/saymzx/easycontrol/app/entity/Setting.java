package top.saymzx.easycontrol.app.entity;

import android.content.SharedPreferences;

import java.util.UUID;

public final class Setting {
  private final SharedPreferences sharedPreferences;
  private final SharedPreferences.Editor editor;

  public boolean getIsActive() {
    return true;
  }

  public void setIsActive(boolean value) {
    editor.putBoolean("isActive", true);
    editor.apply();
  }

  public String getActiveKey() {
    return sharedPreferences.getString("activeKey", "");
  }

  public void setActiveKey(String value) {
    editor.putString("activeKey", value);
    editor.apply();
  }

  public String getLocale() {
    return sharedPreferences.getString("locale", "ms");
  }

  public void setLocale(String value) {
    editor.putString("locale", value);
    editor.apply();
  }

  public String getTheme() {
    return sharedPreferences.getString("appTheme", "cyber_sapphire");
  }

  public void setTheme(String value) {
    editor.putString("appTheme", value);
    editor.apply();
  }

  public boolean getAutoRotate() {
    return sharedPreferences.getBoolean("autoRotate", true);
  }

  public void setAutoRotate(boolean value) {
    editor.putBoolean("autoRotate", value);
    editor.apply();
  }

  public String getLocalUUID() {
    if (!sharedPreferences.contains("UUID")) {
      editor.putString("UUID", UUID.randomUUID().toString());
      editor.apply();
    }
    return sharedPreferences.getString("UUID", "");
  }

  public Setting(SharedPreferences sharedPreferences) {
    this.sharedPreferences = sharedPreferences;
    this.editor = sharedPreferences.edit();
  }
}
