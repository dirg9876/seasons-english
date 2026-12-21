package io.github.dirg9876.seasonsenglish;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private static final int PAPER = 0xfff6f5ed;
    private static final int MUTED = 0xff4c5f55;
    private static final int GREEN = 0xff16392e;
    private static final int MINT = 0xffd9edca;
    private static final int INSTALL_SETTINGS = 1;

    private boolean awaitingInstallPermission;
    private Button updateButton;
    private TextView updateStatus;

    @Override public void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        if (savedState != null) {
            awaitingInstallPermission = savedState.getBoolean("awaitingInstallPermission");
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(PAPER);
        LinearLayout page = column();
        page.setPadding(dp(20), dp(16), dp(20), dp(28));
        scroll.addView(page);
        setContentView(scroll);

        PackageInfo installed;
        try {
            installed = getPackageManager().getPackageInfo(getPackageName(), 0);
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException(e);
        }
        page.addView(header(installed.versionCode, installed.versionName));

        updateStatus = label("", 14, MUTED, false);
        updateStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        updateStatus.setVisibility(View.GONE);
        add(page, updateStatus, 12);

        add(page, label("Темы", 22, GREEN, true), 24);
        addTopicCard(page, "Professions", ProfessionsActivity.class);
    }

    private void addTopicCard(LinearLayout page, String title, Class<? extends Activity> activity) {
        Button card = button(title, GREEN, MINT);
        card.setTextSize(26);
        card.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        card.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        card.setMinHeight(dp(100));
        card.setPadding(dp(20), dp(18), dp(20), dp(18));
        card.setOnClickListener(v -> startActivity(new Intent(this, activity)));
        add(page, card, 12);
    }

    private LinearLayout header(int versionCode, String versionName) {
        LinearLayout header = column();
        header.setBackground(background(GREEN, 26));
        header.setPadding(dp(20), dp(20), dp(20), dp(21));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(label("Английский", 15, MINT, true), new LinearLayout.LayoutParams(0, -2, 1));
        updateButton = button("Updates", GREEN, MINT);
        updateButton.setOnClickListener(v -> checkForUpdate(versionCode));
        top.addView(updateButton, new LinearLayout.LayoutParams(-2, -2));
        header.addView(top);
        add(header, label("Приложение для Кати", 17, MINT, true), 6);
        add(header, label("Kate's Knowledge Box", 32, Color.WHITE, true), 10);
        add(header, label("Повторяем и закрепляем знания", 16, MINT, false), 3);
        add(header, label("Версия " + versionName, 13, MINT, false), 8);
        return header;
    }

    private void checkForUpdate(int installedCode) {
        updateButton.setEnabled(false);
        status("Проверяем обновления…");
        Updates.WORKER.execute(() -> {
            try {
                Updates.Release release = Updates.latest();
                if (release.versionCode <= installedCode) {
                    updateResult(() -> status("У тебя последняя версия."));
                    return;
                }
                runOnUiThread(() -> {
                    if (!isDestroyed() && !isFinishing()) status("Скачиваем версию " + release.versionName + "…");
                });
                Updates.download(getApplicationContext(), release);
                updateResult(this::requestInstall);
            } catch (Exception e) {
                android.util.Log.w("SeasonsUpdates", "GitHub update failed", e);
                updateResult(() -> status("Не удалось получить обновление. Проверь интернет и попробуй ещё раз."));
            }
        });
    }

    private void updateResult(Runnable result) {
        runOnUiThread(() -> {
            if (isDestroyed() || isFinishing()) return;
            updateButton.setEnabled(true);
            result.run();
        });
    }

    private void requestInstall() {
        try {
            if (!getPackageManager().canRequestPackageInstalls()) {
                status("Разреши установку приложений из Kate's Knowledge Box в настройках Android.");
                Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.fromParts("package", getPackageName(), null));
                awaitingInstallPermission = true;
                startActivityForResult(settings, INSTALL_SETTINGS);
                return;
            }
            Intent install = new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(UpdateProvider.uri(this), "application/vnd.android.package-archive");
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(install);
            status("Обновление скачано. Подтверди установку в Android.");
        } catch (ActivityNotFoundException | SecurityException e) {
            awaitingInstallPermission = false;
            status("Android не смог открыть установщик.");
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != INSTALL_SETTINGS || !awaitingInstallPermission) return;
        awaitingInstallPermission = false;
        if (getPackageManager().canRequestPackageInstalls() && UpdateProvider.apk(this).isFile()) {
            requestInstall();
        } else {
            status("Нажми Updates, чтобы повторить установку.");
        }
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean("awaitingInstallPermission", awaitingInstallPermission);
        super.onSaveInstanceState(outState);
    }

    private void status(String message) {
        updateStatus.setText(message);
        updateStatus.setVisibility(View.VISIBLE);
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private void add(LinearLayout parent, View child, int topMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(topMargin);
        parent.addView(child, params);
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(color);
        if (bold) label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return label;
    }

    private Button button(String text, int textColor, int fill) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextColor(textColor);
        button.setTextSize(15);
        button.setMinHeight(dp(48));
        button.setPadding(dp(14), dp(8), dp(14), dp(8));
        button.setBackground(buttonBackground(fill));
        return button;
    }

    private RippleDrawable buttonBackground(int fill) {
        return new RippleDrawable(ColorStateList.valueOf(0x28256451), background(fill, 14), null);
    }

    private GradientDrawable background(int fill, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
