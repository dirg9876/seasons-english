package io.github.dirg9876.seasonsenglish;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;

public final class FlashcardsActivity extends Activity {
    private static final int PAPER = 0xfff6f5ed;
    private static final int GREEN = 0xff16392e;
    private static final int MUTED = 0xff4c5f55;
    private static final int MINT = 0xffd9edca;
    private static final int IMAGE_WHITE = 0xfffefefe;

    private static final class Word {
        final String english;
        final String russian;
        final Rect region;

        Word(String english, String russian, int left, int top, int right, int bottom) {
            this.english = english;
            this.russian = russian;
            this.region = new Rect(left, top, right, bottom);
        }
    }

    private static final Word[] WORDS = {
        new Word("doctor", "врач", 96, 0, 274, 225),
        new Word("teacher", "учитель", 398, 1, 677, 225),
        new Word("dancer", "танцовщик, танцовщица", 768, 2, 999, 225),
        new Word("singer", "певец, певица", 80, 225, 311, 429),
        new Word("football player", "футболист", 411, 225, 630, 429),
        new Word("tennis player", "теннисист", 761, 227, 989, 429),
        new Word("mechanic", "механик", 73, 429, 284, 640),
        new Word("engineer", "инженер", 408, 429, 641, 640),
        new Word("firefighter", "пожарный", 767, 429, 992, 640),
        new Word("policeman", "полицейский (мужчина)", 101, 640, 262, 877),
        new Word("policewoman", "полицейский (женщина)", 423, 640, 596, 877),
        new Word("nurse", "медсестра", 791, 640, 968, 877),
        new Word("student", "студент", 72, 877, 265, 1088),
        new Word("bus driver", "водитель автобуса", 363, 877, 653, 1088),
        new Word("taxi driver", "водитель такси", 738, 877, 1047, 1088),
        new Word("postman", "почтальон", 45, 1088, 258, 1287),
        new Word("pilot", "лётчик, пилот", 359, 1088, 666, 1287),
        new Word("astronaut", "космонавт", 766, 1088, 973, 1287),
        new Word("businessman", "бизнесмен", 70, 1287, 225, 1492),
        new Word("businesswoman", "бизнесвумен", 413, 1287, 570, 1492),
        new Word("dentist", "стоматолог", 750, 1287, 999, 1492)
    };

    private final Bitmap[] images = new Bitmap[WORDS.length];
    private int index;
    private boolean flipped;
    private boolean animating;

    private FrameLayout card;
    private ImageView image;
    private LinearLayout answer;
    private TextView english;
    private TextView russian;
    private TextView counter;
    private TextView hint;
    private Button previous;
    private Button next;

    @Override public void onCreate(Bundle savedState) {
        super.onCreate(savedState);

        if (savedState != null) {
            index = Math.max(0, Math.min(WORDS.length - 1, savedState.getInt("index")));
            flipped = savedState.getBoolean("flipped");
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(PAPER);

        LinearLayout page = column();
        page.setPadding(dp(20), dp(16), dp(20), dp(24));
        scroll.addView(page);
        setContentView(scroll);

        Button back = button("← Professions");
        back.setOnClickListener(v -> finish());
        page.addView(back, new LinearLayout.LayoutParams(-2, -2));

        add(page, label("Flashcards", 32, GREEN, true), 18);
        counter = label("", 17, MUTED, true);
        counter.setGravity(Gravity.CENTER);
        add(page, counter, 12);

        card = new FrameLayout(this);
        card.setBackground(background(IMAGE_WHITE, 24));
        card.setClipToOutline(true);
        card.setElevation(dp(2));
        card.setCameraDistance(dp(8000));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> flip());
        int cardHeight = Math.max(260, Math.min(410,
                getResources().getConfiguration().screenHeightDp - 260));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, dp(cardHeight));
        cardParams.topMargin = dp(12);
        page.addView(card, cardParams);

        image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setPadding(dp(16), dp(16), dp(16), dp(16));
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.addView(image, new FrameLayout.LayoutParams(-1, -1));

        answer = column();
        answer.setPadding(dp(20), dp(16), dp(20), dp(16));
        answer.setGravity(Gravity.CENTER);
        answer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        english = label("", 34, GREEN, true);
        english.setGravity(Gravity.CENTER);
        answer.addView(english, new LinearLayout.LayoutParams(-1, -2));
        russian = label("", 24, GREEN, false);
        russian.setGravity(Gravity.CENTER);
        add(answer, russian, 14);
        card.addView(answer, new FrameLayout.LayoutParams(-1, -1));

        hint = label("Нажми на карточку, чтобы перевернуть", 15, MUTED, false);
        hint.setGravity(Gravity.CENTER);
        add(page, hint, 12);

        LinearLayout navigation = new LinearLayout(this);
        navigation.setGravity(Gravity.CENTER_VERTICAL);
        previous = button("← Назад");
        next = button("Дальше →");
        previous.setOnClickListener(v -> move(-1));
        next.setOnClickListener(v -> move(1));
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0, -2, 1);
        left.rightMargin = dp(6);
        navigation.addView(previous, left);
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, -2, 1);
        right.leftMargin = dp(6);
        navigation.addView(next, right);
        add(page, navigation, 16);

        if (loadImages()) {
            render();
        } else {
            card.setClickable(false);
            image.setVisibility(View.GONE);
            answer.setVisibility(View.VISIBLE);
            english.setText("Не удалось загрузить картинки");
            russian.setText("Попробуй переустановить обновление.");
            counter.setText("");
            hint.setVisibility(View.GONE);
            previous.setEnabled(false);
            next.setEnabled(false);
        }
    }

    private boolean loadImages() {
        // The original illustration sheet is packaged unchanged. Each card displays
        // a padded source region, without stretching or cutting the character.
        try (InputStream stream = getAssets().open("professions/flashcards.webp")) {
            Bitmap atlas = BitmapFactory.decodeStream(stream);
            if (atlas == null || atlas.getWidth() != 1054 || atlas.getHeight() != 1492) {
                return false;
            }
            for (int i = 0; i < WORDS.length; i++) {
                Rect region = WORDS[i].region;
                images[i] = Bitmap.createBitmap(atlas, region.left, region.top,
                        region.width(), region.height());
            }
            atlas.recycle();
            return true;
        } catch (IOException | IllegalArgumentException e) {
            android.util.Log.e("Flashcards", "Could not load profession illustrations", e);
            return false;
        }
    }

    private void render() {
        Word word = WORDS[index];
        image.setImageBitmap(images[index]);
        english.setText(word.english);
        russian.setText(word.russian);
        counter.setText((index + 1) + " / " + WORDS.length);
        image.setVisibility(flipped ? View.GONE : View.VISIBLE);
        answer.setVisibility(flipped ? View.VISIBLE : View.GONE);
        card.setBackground(background(flipped ? MINT : IMAGE_WHITE, 24));
        card.setContentDescription(flipped
                ? word.english + ". " + word.russian + ". Нажми, чтобы увидеть картинку."
                : "Карточка " + (index + 1) + " из " + WORDS.length + ". Нажми, чтобы увидеть слово.");
        hint.setText(flipped
                ? "Нажми ещё раз, чтобы увидеть картинку"
                : "Нажми на карточку, чтобы перевернуть");
        updateNavigation();
    }

    private void updateNavigation() {
        previous.setEnabled(!animating && index > 0);
        next.setEnabled(!animating && index < WORDS.length - 1);
        previous.setAlpha(previous.isEnabled() ? 1f : 0.45f);
        next.setAlpha(next.isEnabled() ? 1f : 0.45f);
    }

    private void move(int direction) {
        if (animating) return;
        int target = index + direction;
        if (target < 0 || target >= WORDS.length) return;
        index = target;
        flipped = false;
        card.setRotationY(0f);
        render();
    }

    private void flip() {
        if (animating) return;
        animating = true;
        flipped = !flipped;
        updateNavigation();
        card.animate().rotationY(90f).setDuration(150L).withEndAction(() -> {
            render();
            card.setRotationY(-90f);
            card.animate().rotationY(0f).setDuration(150L).withEndAction(() -> {
                animating = false;
                updateNavigation();
            }).start();
        }).start();
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("index", index);
        outState.putBoolean("flipped", flipped);
    }

    @Override protected void onDestroy() {
        if (card != null) card.animate().cancel();
        super.onDestroy();
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private void add(LinearLayout parent, View child, int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(margin);
        parent.addView(child, params);
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return text;
    }

    private Button button(String value) {
        Button button = new Button(this);
        button.setText(value);
        button.setAllCaps(false);
        button.setTextSize(17);
        button.setTextColor(GREEN);
        button.setMinHeight(dp(52));
        button.setPadding(dp(14), dp(8), dp(14), dp(8));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x28256451),
                background(MINT, 14), null));
        return button;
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
