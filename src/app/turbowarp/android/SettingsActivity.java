package app.turbowarp.android;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.radiobutton.MaterialRadioButton;

/**
 * Settings screen — full Material 3 list layout.
 *
 *   gutter 16dp | card radius 16dp | row height 60dp | 8dp spacing grid
 *
 * Each group lives in its own rounded card with a section header above it.
 * Rows are two-line (title + subtitle) with the control (radio/switch/value)
 * anchored on the right. Leading slot (24dp) holds icons or colour swatches.
 */
public class SettingsActivity extends AppCompatActivity {

    /* M3 spacing grid. */
    private static final int GUTTER = 16;
    private static final int ROW_MIN = 60;
    private static final int CARD_RADIUS = 16;

    private static final int[] ACCENTS = {
            0xFFFF4C4C, // TurboWarp red
            0xFFFF8C1A, // orange
            0xFF2FB65A, // green
            0xFF17A2B8, // teal
            0xFF2F6FED, // blue
            0xFF8E44AD, // purple
            0xFFE84393, // pink
            0xFF343A46  // graphite
    };

    private static final String AUTHOR_URL = "https://github.com/Toushou-114514";
    private static final String REPO_URL = "https://github.com/Toushou-114514/Turbowarp_Android";

    private LinearLayout body;

    @Override
    protected void attachBaseContext(Context base) {
        Context wrapped = Prefs.wrap(base);
        Ui.syncNightMode(wrapped);
        super.attachBaseContext(wrapped);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.applyTheme(this);

        android.view.Window w = getWindow();
        w.setStatusBarColor(surface());
        w.setNavigationBarColor(container());
        if (!Ui.DARK && android.os.Build.VERSION.SDK_INT >= 23) {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(background());

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        col.addView(buildTopBar());

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setClipToPadding(false);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        int g = Ui.dp(this, GUTTER);
        body.setPadding(g, Ui.dp(this, 8), g, Ui.dp(this, 32));
        sv.addView(body, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        buildBody();
        setContentView(root);
    }

    /* ------------------------------------------------------------------ theme */

    private int surface() {
        return Ui.attrColor(this, com.google.android.material.R.attr.colorSurface, Ui.BG);
    }

    private int container() {
        return Ui.attrColor(this,
                com.google.android.material.R.attr.colorSurfaceContainer, Ui.BG);
    }

    private int background() {
        return Ui.attrColor(this, android.R.attr.colorBackground, Ui.BG);
    }

    private int onSurface() {
        return Ui.attrColor(this, com.google.android.material.R.attr.colorOnSurface, Ui.TEXT);
    }

    private int onSurfaceVariant() {
        return Ui.attrColor(this,
                com.google.android.material.R.attr.colorOnSurfaceVariant, Ui.TEXT_LIGHT);
    }

    private int outlineVariant() {
        return Ui.attrColor(this,
                com.google.android.material.R.attr.colorOutlineVariant, Ui.DIVIDER);
    }

    private int primary() {
        return Ui.attrColor(this, com.google.android.material.R.attr.colorPrimary, Ui.ACCENT);
    }

    /* ------------------------------------------------------------------ chrome */

    private View buildTopBar() {
        MaterialToolbar bar = new MaterialToolbar(this);
        bar.setTitle(getString(R.string.settings_title));
        bar.setTitleTextColor(onSurface());
        bar.setBackgroundColor(surface());
        bar.setNavigationIcon(android.R.drawable.ic_menu_revert);
        bar.setNavigationIconTint(onSurface());
        bar.setElevation(Ui.dp(this, 2));
        bar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { finish(); }
        });
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 56)));
        return bar;
    }

    /* ------------------------------------------------------------------- body */

    private void buildBody() {
        body.removeAllViews();

        // ---- Look
        body.addView(section(R.string.settings_section_look, R.string.appearance_hint));
        body.addView(card(new View[]{
                accentBlock(),
                divider(),
                themeBlock()
        }));
        body.addView(spacer(8));
        body.addView(card(new View[]{
                fontBlock()
        }));

        // ---- Behavior
        body.addView(spacer(12));
        body.addView(section(R.string.settings_section_behavior, R.string.language_hint));
        body.addView(card(new View[]{
                switchRow(getString(R.string.high_contrast),
                        getString(R.string.high_contrast_hint),
                        Prefs.highContrast(this),
                        new OnToggle() {
                            @Override
                            public void onChanged(boolean checked) {
                                Prefs.setHighContrast(SettingsActivity.this, checked);
                                recreate();
                            }
                        }),
                divider(),
                radioRow(getString(R.string.mode_auto), "auto".equals(Prefs.theme(this)), new Runnable() {
                    @Override public void run() { Prefs.setTheme(SettingsActivity.this, "auto"); recreate(); }
                }),
                divider(),
                radioRow(getString(R.string.mode_light), "light".equals(Prefs.theme(this)), new Runnable() {
                    @Override public void run() { Prefs.setTheme(SettingsActivity.this, "light"); recreate(); }
                }),
                divider(),
                radioRow(getString(R.string.mode_dark), "dark".equals(Prefs.theme(this)), new Runnable() {
                    @Override public void run() { Prefs.setTheme(SettingsActivity.this, "dark"); recreate(); }
                })
        }));
        body.addView(spacer(8));
        body.addView(card(new View[]{
                radioRow(getString(R.string.lang_auto), "auto".equals(Prefs.language(this)), new Runnable() {
                    @Override public void run() { Prefs.setLanguage(SettingsActivity.this, "auto"); recreate(); }
                }),
                divider(),
                radioRow(getString(R.string.lang_zh), "zh".equals(Prefs.language(this)), new Runnable() {
                    @Override public void run() { Prefs.setLanguage(SettingsActivity.this, "zh"); recreate(); }
                }),
                divider(),
                radioRow(getString(R.string.lang_en), "en".equals(Prefs.language(this)), new Runnable() {
                    @Override public void run() { Prefs.setLanguage(SettingsActivity.this, "en"); recreate(); }
                })
        }));

        // ---- About
        body.addView(spacer(12));
        body.addView(section(R.string.settings_section_info, 0));
        body.addView(card(new View[]{
                aboutHeader(),
                divider(),
                linkRow(R.string.author_label, "Toushou", AUTHOR_URL),
                divider(),
                linkRow(R.string.repo_label, REPO_URL, REPO_URL)
        }));
        body.addView(spacer(8));
        body.addView(aboutFooter());
    }

    /* -------------------------------------------------------------- primitives */

    private View section(int titleRes, int hintRes) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = Ui.dp(this, 22);
        p.bottomMargin = Ui.dp(this, 10);
        p.leftMargin = Ui.dp(this, 4);
        p.rightMargin = Ui.dp(this, 4);
        box.setLayoutParams(p);

        TextView t = Ui.text(this, getString(titleRes), 14, primary(), true);
        box.addView(t);
        if (hintRes != 0) {
            TextView h = Ui.text(this, getString(hintRes), 12, onSurfaceVariant(), false);
            LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hp.topMargin = Ui.dp(this, 2);
            h.setLayoutParams(hp);
            box.addView(h);
        }
        return box;
    }

    private View spacer(int dp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, dp)));
        return v;
    }

    /** One rounded M3 card wrapping the supplied rows. */
    private View card(View[] rows) {
        MaterialCardView c = new MaterialCardView(this);
        c.setRadius(Ui.dp(this, CARD_RADIUS));
        c.setCardElevation(0f);
        c.setStrokeWidth(Ui.dp(this, 1));
        c.setStrokeColor(outlineVariant());
        c.setCardBackgroundColor(container());

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        int px = Ui.dp(this, 14);
        inner.setPadding(px, Ui.dp(this, 2), px, Ui.dp(this, 2));
        for (View row : rows) {
            if (row == null) continue;
            inner.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        c.addView(inner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return c;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(outlineVariant());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 0.5f)));
        p.leftMargin = Ui.dp(this, 2);
        v.setLayoutParams(p);
        return v;
    }

    /** Standard two-line row: 24dp leading slot, title+subtitle column, trailing control. */
    private LinearLayout row(boolean withLeading) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Ui.dp(this, ROW_MIN));
        int py = Ui.dp(this, 10);
        r.setPadding(withLeading ? Ui.dp(this, 4) : 0, py, Ui.dp(this, 4), py);
        r.setBackground(ripple());
        return r;
    }

    private android.graphics.drawable.Drawable ripple() {
        if (Ui.HIGH_CONTRAST) return null;
        try {
            return new android.graphics.drawable.RippleDrawable(
                    ColorStateList.valueOf(withAlpha(primary(), 0x1F)),
                    null, null);
        } catch (Exception e) {
            return null;
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    /* -------------------------------------------------------------------- rows */

    private interface OnToggle { void onChanged(boolean checked); }

    private View radioRow(String label, boolean selected, final Runnable onPick) {
        LinearLayout r = row(false);
        r.addView(Ui.text(this, label, 15, onSurface(), false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        MaterialRadioButton radio = new MaterialRadioButton(this);
        radio.setChecked(selected);
        radio.setClickable(false);
        radio.setFocusable(false);
        radio.setContentDescription(label);
        r.addView(radio, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { onPick.run(); }
        });
        return r;
    }

    private View switchRow(String label, String hint, boolean checked, final OnToggle cb) {
        LinearLayout r = row(false);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(Ui.text(this, label, 15, onSurface(), false));
        TextView h = Ui.text(this, hint, 12, onSurfaceVariant(), false);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Ui.dp(this, 2);
        h.setLayoutParams(hp);
        texts.addView(h);
        r.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        MaterialSwitch sw = new MaterialSwitch(this);
        sw.setChecked(checked);
        sw.setContentDescription(label);
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean value) {
                cb.onChanged(value);
            }
        });
        r.addView(sw);
        return r;
    }

    private View linkRow(int labelRes, String value, final String url) {
        LinearLayout r = row(false);
        r.addView(Ui.text(this, getString(labelRes), 15, onSurface(), false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView v = Ui.text(this, value, 13, onSurfaceVariant(), false);
        v.setSingleLine(true);
        r.addView(v);

        TextView chevron = Ui.text(this, "\u203A", 20, onSurfaceVariant(), false);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.leftMargin = Ui.dp(this, 8);
        chevron.setLayoutParams(cp);
        r.addView(chevron);

        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception ignored) { }
            }
        });
        return r;
    }

    /* ------------------------------------------------------------ accent block */

    private View accentBlock() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int py = Ui.dp(this, 12);
        box.setPadding(Ui.dp(this, 4), py, Ui.dp(this, 4), Ui.dp(this, 6));

        box.addView(Ui.text(this, getString(R.string.theme_color), 15, onSurface(), false));
        TextView hint = Ui.text(this, getString(R.string.theme_color_hint), 12, onSurfaceVariant(), false);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Ui.dp(this, 2);
        hint.setLayoutParams(hp);
        box.addView(hint);

        // 4-column grid keeps every swatch on an even rhythm without horizontal
        // scrolling, which used to clip the last colours on narrow phones.
        android.widget.GridLayout grid = new android.widget.GridLayout(this);
        grid.setColumnCount(4);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gp.topMargin = Ui.dp(this, 14);
        grid.setLayoutParams(gp);

        final int current = Prefs.accent(this);
        boolean isPreset = false;
        for (int c : ACCENTS) if (c == current) isPreset = true;

        for (final int color : ACCENTS) {
            grid.addView(swatch(color, color == current), swatchParams());
        }
        grid.addView(customSwatch(current, isPreset), swatchParams());
        box.addView(grid);
        return box;
    }

    private android.widget.GridLayout.LayoutParams swatchParams() {
        int cell = Ui.dp(this, 52);
        android.widget.GridLayout.LayoutParams p =
                new android.widget.GridLayout.LayoutParams();
        p.width = android.widget.GridLayout.LayoutParams.WRAP_CONTENT;
        p.height = cell;
        p.columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f);
        return p;
    }

    private View swatch(final int color, boolean selected) {
        FrameLayout cell = new FrameLayout(this);
        cell.setLayoutParams(swatchParams());

        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        if (selected) {
            circle.setStroke(Ui.dp(this, 3), Ui.HIGH_CONTRAST ? onSurface() : onSurface());
        }
        int size = Ui.dp(this, 36);
        FrameLayout inner = new FrameLayout(this);
        inner.setBackground(circle);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(size, size);
        ip.gravity = Gravity.CENTER;
        cell.addView(inner, ip);

        if (selected) {
            TextView check = Ui.text(this, "\u2713", 15, checkColorFor(color), true);
            check.setGravity(Gravity.CENTER);
            inner.addView(check, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        cell.setContentDescription("Theme colour " + String.format("#%06X", 0xFFFFFF & color));
        cell.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setAccent(SettingsActivity.this, color);
                recreate();
            }
        });
        return cell;
    }

    private View customSwatch(final int current, boolean isPreset) {
        FrameLayout cell = new FrameLayout(this);
        cell.setLayoutParams(swatchParams());

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        if (!isPreset) {
            bg.setColor(current);
            bg.setStroke(Ui.dp(this, 2), onSurfaceVariant());
        } else {
            bg.setColor(0x00000000);
            bg.setStroke(Ui.dp(this, 2), outlineVariant());
        }
        int size = Ui.dp(this, 36);
        FrameLayout inner = new FrameLayout(this);
        inner.setBackground(bg);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(size, size);
        ip.gravity = Gravity.CENTER;
        cell.addView(inner, ip);

        TextView glyph = Ui.text(this, isPreset ? "+" : "\u2713", 17,
                isPreset ? onSurfaceVariant() : checkColorFor(current), true);
        glyph.setGravity(Gravity.CENTER);
        inner.addView(glyph, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        cell.setContentDescription(getString(R.string.custom_color));
        cell.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { pickCustomColor(); }
        });
        return cell;
    }

    /** Pick black or white for a check mark based on the swatch luminance. */
    private static int checkColorFor(int color) {
        double lum = 0.299 * Color.red(color) + 0.587 * Color.green(color)
                + 0.114 * Color.blue(color);
        return lum > 150 ? 0xFF000000 : 0xFFFFFFFF;
    }

    /* ------------------------------------------------------------- font block */

    private View fontBlock() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(this, 4), Ui.dp(this, 2), Ui.dp(this, 4), Ui.dp(this, 2));

        String cur = Prefs.font(this);
        box.addView(fontRow("system", getString(R.string.font_system), "system".equals(cur)));
        box.addView(divider());
        box.addView(fontRow("sans", getString(R.string.font_sans), "sans".equals(cur)));
        box.addView(divider());
        box.addView(fontRow("serif", getString(R.string.font_serif), "serif".equals(cur)));
        box.addView(divider());
        box.addView(fontRow("round", getString(R.string.font_round), "round".equals(cur)));

        TextView hint = Ui.text(this, getString(R.string.font_hint), 12, onSurfaceVariant(), false);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Ui.dp(this, 10);
        hp.bottomMargin = Ui.dp(this, 6);
        hint.setLayoutParams(hp);
        box.addView(hint);
        return box;
    }

    private View fontRow(final String value, String label, boolean selected) {
        LinearLayout r = row(false);
        r.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));

        // Render each option in its own typeface so the choice is visible.
        TextView preview = new TextView(this);
        preview.setText(label);
        preview.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        preview.setTextColor(selected ? primary() : onSurface());
        preview.setIncludeFontPadding(false);
        applyPreviewFont(preview, value);
        r.addView(preview, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        MaterialRadioButton radio = new MaterialRadioButton(this);
        radio.setChecked(selected);
        radio.setClickable(false);
        radio.setFocusable(false);
        radio.setContentDescription(label);
        r.addView(radio, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setFont(SettingsActivity.this, value);
                recreate();
            }
        });
        return r;
    }

    private void applyPreviewFont(TextView t, String key) {
        if (key == null || "system".equals(key)) return;
        if (!"sans".equals(key) && !"serif".equals(key) && !"round".equals(key)) return;
        try {
            Typeface tf = Typeface.createFromAsset(getAssets(), "fonts/" + key + ".ttf");
            t.setTypeface(tf);
        } catch (Exception ignored) { }
    }

    /* ----------------------------------------------------------- theme block */

    private View themeBlock() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 4));
        head.addView(Ui.text(this, getString(R.string.dark_mode), 15, onSurface(), false));
        TextView h = Ui.text(this, getString(R.string.dark_mode_hint), 12, onSurfaceVariant(), false);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Ui.dp(this, 2);
        h.setLayoutParams(hp);
        head.addView(h);
        box.addView(head);

        String cur = Prefs.theme(this);
        box.addView(themeRow("auto", getString(R.string.mode_auto), "auto".equals(cur)));
        box.addView(divider());
        box.addView(themeRow("light", getString(R.string.mode_light), "light".equals(cur)));
        box.addView(divider());
        box.addView(themeRow("dark", getString(R.string.mode_dark), "dark".equals(cur)));
        return box;
    }

    private View themeRow(final String value, String label, boolean selected) {
        LinearLayout r = row(false);
        r.addView(Ui.text(this, label, 15, onSurface(), selected),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        MaterialRadioButton radio = new MaterialRadioButton(this);
        radio.setChecked(selected);
        radio.setClickable(false);
        radio.setFocusable(false);
        radio.setContentDescription(label);
        r.addView(radio, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setTheme(SettingsActivity.this, value);
                recreate();
            }
        });
        return r;
    }

    /* ------------------------------------------------------------ about block */

    private View aboutHeader() {
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setMinimumHeight(Ui.dp(this, 72));
        head.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12));

        MaterialCardView iconWrap = new MaterialCardView(this);
        iconWrap.setRadius(Ui.dp(this, 12));
        iconWrap.setCardElevation(0f);
        iconWrap.setCardBackgroundColor(withAlpha(primary(), 0x1F));
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.mipmap.ic_launcher);
        int iconSize = Ui.dp(this, 44);
        iconWrap.addView(icon, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        head.addView(iconWrap, new LinearLayout.LayoutParams(iconSize, iconSize));

        LinearLayout nameBox = new LinearLayout(this);
        nameBox.setOrientation(LinearLayout.VERTICAL);
        nameBox.setPadding(Ui.dp(this, 14), 0, 0, 0);
        nameBox.addView(Ui.text(this, getString(R.string.app_name), 16, onSurface(), true));
        TextView ver = Ui.text(this,
                getString(R.string.version_label) + " " + versionName(),
                12, onSurfaceVariant(), false);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vp.topMargin = Ui.dp(this, 2);
        ver.setLayoutParams(vp);
        nameBox.addView(ver);
        head.addView(nameBox, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return head;
    }

    private View aboutFooter() {
        TextView about = Ui.text(this, getString(R.string.about_text), 12, onSurfaceVariant(), false);
        about.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.leftMargin = Ui.dp(this, 4);
        p.rightMargin = Ui.dp(this, 4);
        p.topMargin = Ui.dp(this, 4);
        about.setLayoutParams(p);
        return about;
    }

    /* --------------------------------------------------------- custom colour */

    private void pickCustomColor() {
        final int current = Prefs.accent(this);
        final int[] rgb = {Color.red(current), Color.green(current), Color.blue(current)};

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(this, 20);
        box.setPadding(p, Ui.dp(this, 8), p, 0);

        final GradientDrawable previewBg = new GradientDrawable();
        previewBg.setShape(GradientDrawable.OVAL);
        previewBg.setColor(Color.rgb(rgb[0], rgb[1], rgb[2]));
        previewBg.setStroke(Ui.dp(this, 2), outlineVariant());
        View preview = new View(this);
        preview.setBackground(previewBg);
        int ps = Ui.dp(this, 64);
        box.addView(preview, new LinearLayout.LayoutParams(ps, ps));

        final TextView hex = Ui.text(this, hexOf(rgb), 13, onSurfaceVariant(), true);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Ui.dp(this, 10);
        hp.bottomMargin = Ui.dp(this, 8);
        box.addView(hex, hp);

        final String[] names = {"R", "G", "B"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout rowL = new LinearLayout(this);
            rowL.setOrientation(LinearLayout.HORIZONTAL);
            rowL.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = Ui.dp(this, 4);
            rowL.setLayoutParams(rowLp);

            TextView tag = Ui.text(this, names[i], 13, onSurface(), true);
            rowL.addView(tag, new LinearLayout.LayoutParams(Ui.dp(this, 18),
                    ViewGroup.LayoutParams.WRAP_CONTENT));

            SeekBar bar = new SeekBar(this);
            bar.setMax(255);
            bar.setProgress(rgb[i]);
            try {
                ColorStateList tint = ColorStateList.valueOf(primary());
                bar.setProgressTintList(tint);
                bar.setThumbTintList(tint);
            } catch (Exception ignored) { }

            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar sb, int value, boolean fromUser) {
                    rgb[idx] = value;
                    previewBg.setColor(Color.rgb(rgb[0], rgb[1], rgb[2]));
                    hex.setText(hexOf(rgb));
                }

                @Override public void onStartTrackingTouch(SeekBar sb) { }
                @Override public void onStopTrackingTouch(SeekBar sb) { }
            });
            rowL.addView(bar, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(rowL);
        }

        Ui.dialog(this)
                .setTitle(R.string.custom_color)
                .setView(box)
                .setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Prefs.setAccent(SettingsActivity.this, Color.rgb(rgb[0], rgb[1], rgb[2]));
                        recreate();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static String hexOf(int[] rgb) {
        return String.format("#%02X%02X%02X", rgb[0], rgb[1], rgb[2]);
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    @Override
    public void onBackPressed() {
        finish();
    }
}
