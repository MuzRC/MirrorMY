package top.saymzx.easycontrol.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import top.saymzx.easycontrol.app.databinding.ActivitySetBinding;
import top.saymzx.easycontrol.app.entity.AppData;
import top.saymzx.easycontrol.app.helper.PublicTools;
import top.saymzx.easycontrol.app.helper.UpdateHelper;
import top.saymzx.easycontrol.app.helper.ViewTools;

public class SetActivity extends Activity {
  private ActivitySetBinding activitySetBinding;

  @Override
  public void onCreate(Bundle savedInstanceState) {
    AppData.ensureInit(this);
    ViewTools.applyTheme(this);
    ViewTools.setLocale(this);
    super.onCreate(savedInstanceState);
    ViewTools.setStatusAndNavBar(this);
    activitySetBinding = ActivitySetBinding.inflate(this.getLayoutInflater());
    setContentView(activitySetBinding.getRoot());
    drawUi();
    setButtonListener();
  }

  private void drawUi() {
    activitySetBinding.setOther.addView(ViewTools.createTextCard(this, getString(R.string.set_other_guide), this::showGuideDialog).getRoot());
    activitySetBinding.setOther.addView(ViewTools.createTextCard(this, getString(R.string.set_other_ip), () -> startActivity(new Intent(this, IpActivity.class))).getRoot());
    activitySetBinding.setOther.addView(ViewTools.createTextCard(this, getString(R.string.set_other_custom_key), () -> startActivity(new Intent(this, AdbKeyActivity.class))).getRoot());
    activitySetBinding.setOther.addView(ViewTools.createTextCard(this, getString(R.string.set_other_reset_key), () -> {
      AppData.keyPair = PublicTools.reGenerateAdbKeyPair();
      Toast.makeText(this, getString(R.string.toast_success), Toast.LENGTH_SHORT).show();
    }).getRoot());

    activitySetBinding.setOther.addView(ViewTools.createTextCard(this, getString(R.string.set_other_theme) + " (" + getCurrentThemeLabel() + ")", this::showThemeDialog).getRoot());

    activitySetBinding.setOther.addView(ViewTools.createTextCard(this, getString(R.string.set_other_locale), () -> {
      String current = AppData.setting.getLocale();
      AppData.setting.setLocale("en".equals(current) ? "ms" : "en");
      Toast.makeText(this, getString(R.string.toast_change_locale), Toast.LENGTH_SHORT).show();
      recreate();
    }).getRoot());

    activitySetBinding.setAbout.addView(ViewTools.createTextCard(this, getString(R.string.set_about_check_update), () -> UpdateHelper.checkForUpdate(this)).getRoot());
    activitySetBinding.setAbout.addView(ViewTools.createTextCard(this, getString(R.string.set_about_website), () -> PublicTools.startUrl(this, "https://github.com/MuzRC/MirrorMY")).getRoot());
    activitySetBinding.setAbout.addView(ViewTools.createTextCard(this, getString(R.string.set_about_privacy), null).getRoot());
    activitySetBinding.setAbout.addView(ViewTools.createTextCard(this, getString(R.string.set_about_version) + BuildConfig.VERSION_NAME, () -> UpdateHelper.checkForUpdate(this)).getRoot());
  }

  private void showGuideDialog() {
    new AlertDialog.Builder(this)
      .setTitle(R.string.set_other_guide)
      .setMessage(R.string.guide_content)
      .setPositiveButton(android.R.string.ok, null)
      .show();
  }

  private String getCurrentThemeLabel() {
    switch (AppData.setting.getTheme()) {
      case "black_gold":
        return getString(R.string.theme_black_gold);
      case "amoled":
        return getString(R.string.theme_amoled);
      case "light":
        return getString(R.string.theme_light);
      case "cyber_sapphire":
      default:
        return getString(R.string.theme_cyber_sapphire);
    }
  }

  private void showThemeDialog() {
    final String[] themeKeys = {"cyber_sapphire", "black_gold", "amoled", "light"};
    final String[] themeLabels = {
      getString(R.string.theme_cyber_sapphire),
      getString(R.string.theme_black_gold),
      getString(R.string.theme_amoled),
      getString(R.string.theme_light)
    };
    int checked = 0;
    String current = AppData.setting.getTheme();
    for (int i = 0; i < themeKeys.length; i++) {
      if (themeKeys[i].equals(current)) {
        checked = i;
        break;
      }
    }
    new AlertDialog.Builder(this)
      .setTitle(R.string.set_other_theme)
      .setSingleChoiceItems(themeLabels, checked, (dialog, which) -> {
        AppData.setting.setTheme(themeKeys[which]);
        dialog.dismiss();
        Toast.makeText(this, getString(R.string.toast_change_theme), Toast.LENGTH_SHORT).show();
        recreate();
      })
      .setNegativeButton(android.R.string.cancel, null)
      .show();
  }

  private void setButtonListener() {
    activitySetBinding.backButton.setOnClickListener(v -> finish());
  }
}
