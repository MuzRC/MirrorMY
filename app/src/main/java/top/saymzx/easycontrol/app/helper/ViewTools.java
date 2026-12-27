package top.saymzx.easycontrol.app.helper;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Build;
import android.util.Pair;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewPropertyAnimator;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ScrollView;

import java.util.Locale;

import top.saymzx.easycontrol.app.R;
import top.saymzx.easycontrol.app.databinding.ItemLoadingBinding;
import top.saymzx.easycontrol.app.databinding.ItemSpinnerBinding;
import top.saymzx.easycontrol.app.databinding.ItemSwitchBinding;
import top.saymzx.easycontrol.app.databinding.ItemTextBinding;
import top.saymzx.easycontrol.app.databinding.ModuleDialogBinding;
import top.saymzx.easycontrol.app.entity.AppData;
import top.saymzx.easycontrol.app.entity.MyInterface;

public class ViewTools {

  public static int getThemeResId(String themeKey) {
    if (themeKey == null) return R.style.Theme_MirrorMY_CyberSapphire;
    switch (themeKey) {
      case "black_gold":
        return R.style.Theme_MirrorMY_BlackGold;
      case "amoled":
        return R.style.Theme_MirrorMY_Amoled;
      case "light":
        return R.style.Theme_MirrorMY_Light;
      case "cyber_sapphire":
      default:
        return R.style.Theme_MirrorMY_CyberSapphire;
    }
  }

  public static void applyTheme(Activity context) {
    AppData.ensureInit(context);
    if (AppData.setting == null) return;
    context.setTheme(getThemeResId(AppData.setting.getTheme()));
  }

  public static int resolveThemeColor(Context context, int attrResId, int fallbackColor) {
    TypedValue typedValue = new TypedValue();
    if (context.getTheme().resolveAttribute(attrResId, typedValue, true)) {
      return typedValue.data;
    }
    return fallbackColor;
  }

  public static boolean resolveThemeBoolean(Context context, int attrResId, boolean fallback) {
    TypedValue typedValue = new TypedValue();
    if (context.getTheme().resolveAttribute(attrResId, typedValue, true)) {
      return typedValue.data != 0;
    }
    return fallback;
  }

  private static int withAlpha(int color, int alpha) {
    return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
  }

  public static void setFullScreen(Activity context) {
    context.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
    context.getWindow().getDecorView().setSystemUiVisibility(
      View.SYSTEM_UI_FLAG_FULLSCREEN |
        View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
  }

  public static void setLocale(Activity context) {
    AppData.ensureInit(context);
    if (AppData.setting == null) return;
    Resources resources = context.getResources();
    Configuration config = resources.getConfiguration();
    String locale = AppData.setting.getLocale();
    Locale targetLocale = "en".equals(locale) ? Locale.ENGLISH : new Locale("ms", "MY");
    Locale.setDefault(targetLocale);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      config.setLocale(targetLocale);
    } else {
      config.locale = targetLocale;
    }
    resources.updateConfiguration(config, resources.getDisplayMetrics());
  }

  public static void setStatusAndNavBar(Activity context) {
    int bgColor = resolveThemeColor(context, R.attr.mmBackground, context.getResources().getColor(R.color.background));
    boolean isLight = resolveThemeBoolean(context, R.attr.mmIsLightTheme, false);

    context.getWindow().setNavigationBarColor(bgColor);
    context.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
    context.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
    context.getWindow().setStatusBarColor(bgColor);

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      int vis = context.getWindow().getDecorView().getSystemUiVisibility();
      if (isLight) {
        vis |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
      } else {
        vis &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
      }
      context.getWindow().getDecorView().setSystemUiVisibility(vis);
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      WindowManager.LayoutParams lp = context.getWindow().getAttributes();
      lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
      context.getWindow().setAttributes(lp);
    }
  }

  public static Dialog createDialog(Context context, boolean canCancel, View view) {
    AlertDialog.Builder builder = new AlertDialog.Builder(context);
    builder.setCancelable(canCancel);
    ScrollView dialogView = ModuleDialogBinding.inflate(LayoutInflater.from(context)).getRoot();
    dialogView.addView(view);
    builder.setView(dialogView);
    Dialog dialog = builder.create();
    dialog.setCanceledOnTouchOutside(canCancel);
    if (dialog.getWindow() != null) {
      dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    }
    return dialog;
  }

  public static Pair<ItemLoadingBinding, Dialog> createLoading(Context context) {
    ItemLoadingBinding loadingView = ItemLoadingBinding.inflate(LayoutInflater.from(context));
    return new Pair<>(loadingView, createDialog(context, false, loadingView.getRoot()));
  }

  public static ItemTextBinding createTextCard(
    Context context,
    String text,
    MyInterface.MyFunction function
  ) {
    ItemTextBinding textView = ItemTextBinding.inflate(LayoutInflater.from(context));
    textView.text.setText(text);
    if (function != null) textView.getRoot().setOnClickListener(v -> function.run());
    return textView;
  }

  public static ItemSwitchBinding createSwitchCard(
    Context context,
    String text,
    String textDetail,
    boolean config,
    MyInterface.MyFunctionBoolean function
  ) {
    ItemSwitchBinding switchView = ItemSwitchBinding.inflate(LayoutInflater.from(context));
    switchView.itemText.setText(text);
    switchView.itemDetail.setText(textDetail);
    switchView.itemSwitch.setChecked(config);

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      int accent = resolveThemeColor(context, R.attr.mmButton, Color.CYAN);
      boolean isLight = resolveThemeBoolean(context, R.attr.mmIsLightTheme, false);
      int offThumb = isLight ? Color.parseColor("#9CA3AF") : Color.parseColor("#6B7280");
      int offTrack = isLight ? Color.parseColor("#D1D5DB") : Color.parseColor("#374151");
      int[][] states = new int[][]{
        new int[]{android.R.attr.state_checked},
        new int[]{}
      };
      switchView.itemSwitch.setThumbTintList(new ColorStateList(states, new int[]{accent, offThumb}));
      switchView.itemSwitch.setTrackTintList(new ColorStateList(states, new int[]{withAlpha(accent, 128), offTrack}));
    }

    if (function != null) switchView.itemSwitch.setOnCheckedChangeListener((buttonView, checked) -> function.run(checked));
    return switchView;
  }

  public static ItemSpinnerBinding createSpinnerCard(
    Context context,
    String text,
    String textDetail,
    String config,
    ArrayAdapter<String> adapter,
    MyInterface.MyFunctionString function
  ) {
    ItemSpinnerBinding spinnerView = ItemSpinnerBinding.inflate(LayoutInflater.from(context));
    spinnerView.itemText.setText(text);
    spinnerView.itemDetail.setText(textDetail);
    spinnerView.itemSpinner.setAdapter(adapter);
    spinnerView.itemSpinner.setSelection(Math.max(0, adapter.getPosition(config)));
    spinnerView.itemSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
      @Override
      public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
        if (function != null)
          function.run(spinnerView.itemSpinner.getSelectedItem().toString());
      }

      @Override
      public void onNothingSelected(AdapterView<?> parent) {
      }
    });
    return spinnerView;
  }

  public static void viewAnim(View view, boolean toShowView, int translationX, int translationY, MyInterface.MyFunctionBoolean action) {
    view.setTranslationX(toShowView ? translationX : 0);
    float endX = toShowView ? 0 : translationX;
    view.setTranslationY(toShowView ? translationY : 0);
    float endY = toShowView ? 0 : translationY;
    view.setAlpha(toShowView ? 0f : 1f);
    float endAlpha = toShowView ? 1f : 0f;

    ViewPropertyAnimator animator = view.animate()
      .translationX(endX)
      .translationY(endY)
      .alpha(endAlpha)
      .setDuration(toShowView ? 300 : 200)
      .setInterpolator(toShowView ? new OvershootInterpolator() : new DecelerateInterpolator());
    animator.withStartAction(() -> {
      if (action != null) action.run(true);
    });
    animator.withEndAction(() -> {
      if (action != null) action.run(false);
    });
    animator.start();
  }
}
