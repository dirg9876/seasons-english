package io.github.dirg9876.seasonsenglish;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class ProfessionsActivity extends Activity {
    private static final int PAPER = 0xfff6f5ed;
    private static final int GREEN = 0xff16392e;
    private static final int MINT = 0xffd9edca;

    @Override public void onCreate(Bundle savedState) {
        super.onCreate(savedState);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(PAPER);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(16), dp(20), dp(28));
        scroll.addView(page);
        setContentView(scroll);

        Button back = new Button(this);
        back.setText("← К темам");
        back.setAllCaps(false);
        back.setTextSize(16);
        back.setTextColor(GREEN);
        back.setMinHeight(dp(48));
        back.setGravity(Gravity.CENTER);
        back.setPadding(dp(14), dp(8), dp(14), dp(8));
        GradientDrawable fill = new GradientDrawable();
        fill.setCornerRadius(dp(14));
        fill.setColor(MINT);
        back.setBackground(new RippleDrawable(ColorStateList.valueOf(0x28256451), fill, null));
        back.setOnClickListener(v -> finish());
        page.addView(back, new LinearLayout.LayoutParams(-2, -2));

        TextView title = new TextView(this);
        title.setText("Professions");
        title.setTextSize(32);
        title.setTextColor(GREEN);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(24);
        page.addView(title, titleParams);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(-1, -2);
        contentParams.topMargin = dp(16);
        page.addView(content, contentParams);
        populateContent(content);
    }

    private void populateContent(LinearLayout content) {
        Button flashcards = new Button(this);
        flashcards.setText("Flashcards");
        flashcards.setAllCaps(false);
        flashcards.setTextSize(26);
        flashcards.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        flashcards.setTextColor(GREEN);
        flashcards.setMinHeight(dp(96));
        flashcards.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        flashcards.setPadding(dp(20), dp(18), dp(20), dp(18));
        GradientDrawable fill = new GradientDrawable();
        fill.setCornerRadius(dp(14));
        fill.setColor(MINT);
        flashcards.setBackground(new RippleDrawable(ColorStateList.valueOf(0x28256451), fill, null));
        flashcards.setOnClickListener(v -> startActivity(new Intent(this, FlashcardsActivity.class)));
        content.addView(flashcards, new LinearLayout.LayoutParams(-1, -2));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
