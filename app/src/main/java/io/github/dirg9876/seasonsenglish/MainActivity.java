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

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class MainActivity extends Activity {
    private static final int PAPER = 0xfff6f5ed;
    private static final int INK = 0xff172c24;
    private static final int MUTED = 0xff4c5f55;
    private static final int GREEN = 0xff16392e;
    private static final int MINT = 0xffd9edca;
    private static final int[] SEASON_COLORS = {0xffe6f0dc, 0xffffefc7, 0xfff7e1d4, 0xffe0edf1};
    private static final int INSTALL_SETTINGS = 1;

    private JSONArray lesson;
    private int question = 2;
    private boolean awaitingInstallPermission;
    private Button updateButton;
    private TextView updateStatus;
    private LinearLayout quiz;

    @Override public void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        if (savedState != null) {
            question = savedState.getInt("question", question);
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
        page.addView(header(installed.versionCode));

        updateStatus = label("", 14, MUTED, false);
        updateStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        updateStatus.setVisibility(View.GONE);
        add(page, updateStatus, 12);

        try {
            lesson = readLesson();
            add(page, label("Слова и примеры", 21, INK, true), 24);
            for (int i = 0; i < lesson.length(); i++) {
                add(page, seasonCard(lesson.getJSONObject(i), SEASON_COLORS[i]), 10);
            }
            quiz = column();
            add(page, quiz, 24);
            showQuestion();
        } catch (IOException | JSONException e) {
            add(page, label("Не удалось открыть урок.", 16, MUTED, false), 24);
        }

        Button ideas = button("Предложить улучшение ↗", GREEN, MINT);
        ideas.setOnClickListener(v -> openIdeas());
        add(page, ideas, 20);
        TextView version = label("Версия " + installed.versionName, 13, MUTED, false);
        version.setGravity(Gravity.CENTER);
        add(page, version, 10);
    }

    private LinearLayout header(int versionCode) {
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
        add(header, label("Seasons", 40, Color.WHITE, true), 10);
        add(header, label("Времена года", 18, MINT, false), 3);
        return header;
    }

    private JSONArray readLesson() throws IOException, JSONException {
        try (InputStream source = getAssets().open("lesson.json")) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int count;
            while ((count = source.read(chunk)) != -1) buffer.write(chunk, 0, count);
            return new JSONArray(new String(buffer.toByteArray(), StandardCharsets.UTF_8));
        }
    }

    private LinearLayout seasonCard(JSONObject season, int color) throws JSONException {
        LinearLayout card = column();
        card.setBackground(background(color, 18));
        card.setPadding(dp(16), dp(13), dp(16), dp(14));
        card.addView(label(season.getString("word") + " · " + season.getString("translation"), 22, INK, true));
        add(card, label(season.getString("example"), 16, INK, false), 6);
        add(card, label(season.getString("exampleTranslation"), 14, MUTED, false), 2);
        return card;
    }

    private void showQuestion() {
        quiz.removeAllViews();
        quiz.addView(label("Проверь себя", 21, INK, true));
        JSONObject season = lesson.optJSONObject(question);
        add(quiz, label("Как по-английски «" + season.optString("translation") + "»?", 16, INK, false), 8);
        TextView feedback = label("", 15, GREEN, true);
        feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Button next = button("Следующий вопрос", Color.WHITE, GREEN);
        next.setVisibility(View.GONE);
        next.setOnClickListener(v -> {
            question = (question + 1) % lesson.length();
            showQuestion();
        });
        LinearLayout choices = column();
        for (int i = 0; i < lesson.length(); i++) {
            Button option = button(lesson.optJSONObject(i).optString("word"), INK, Color.WHITE);
            boolean correct = i == question;
            option.setOnClickListener(v -> {
                feedback.setText(correct ? "Правильно!" : "Попробуй ещё раз.");
                feedback.setVisibility(View.VISIBLE);
                if (correct) {
                    for (int item = 0; item < choices.getChildCount(); item++) {
                        choices.getChildAt(item).setEnabled(false);
                    }
                    option.setBackground(buttonBackground(MINT));
                    next.setVisibility(View.VISIBLE);
                }
            });
            add(choices, option, 6);
        }
        add(quiz, choices, 4);
        feedback.setVisibility(View.GONE);
        add(quiz, feedback, 8);
        add(quiz, next, 10);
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
                status("Разреши установку приложений из Seasons в настройках Android.");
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
        outState.putInt("question", question);
        outState.putBoolean("awaitingInstallPermission", awaitingInstallPermission);
        super.onSaveInstanceState(outState);
    }

    private void openIdeas() {
        Intent ideas = new Intent(Intent.ACTION_VIEW, Uri.parse(Updates.REPO_URL + "/issues/new"));
        try {
            startActivity(ideas);
        } catch (ActivityNotFoundException e) {
            status("Открой dirg9876/seasons-english → Issues в браузере.");
        }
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
