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
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseExpandableListAdapter;
import android.widget.EditText;
import android.widget.ExpandableListView;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.radiobutton.MaterialRadioButton;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Settings — Material 3, single-activity sub-page navigation.
 * Main list: Appearance / Font / Language rows + About pinned at the bottom.
 * Tapping a row swaps the body for that sub-page; Back returns to the main list.
 */
public class SettingsActivity extends AppCompatActivity {

    private static final int GUTTER = 16;
    private static final int ROW_MIN = 60;
    private static final int CARD_RADIUS = 16;

    private static final int[] ACCENTS = {
            0xFFFF4C4C, 0xFFFF8C1A, 0xFF2FB65A, 0xFF17A2B8,
            0xFF2F6FED, 0xFF8E44AD, 0xFFE84393, 0xFF343A46
    };

    private static final String AUTHOR_URL = "https://github.com/Toushou-114514";
    private static final String REPO_URL = "https://github.com/Toushou-114514/Turbowarp_Android";

    private static final String PAGE_MAIN = "main";
    private static final String PAGE_APPEARANCE = "appearance";
    private static final String PAGE_FONT = "font";
    private static final String PAGE_LANGUAGE = "language";

    private String page = PAGE_MAIN;
    private String fontQuery = "";
    private int fontRequestGeneration;
    private MaterialToolbar bar;
    private LinearLayout body;
    private ScrollView scroll;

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
        if (!Ui.DARK && Build.VERSION.SDK_INT >= 23) {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(background());

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        bar = buildTopBar();
        col.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 56)));

        scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        int g = Ui.dp(this, GUTTER);
        body.setPadding(g, Ui.dp(this, 8), g, Ui.dp(this, 32));
        scroll.addView(body, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        if (savedInstanceState != null) {
            page = savedInstanceState.getString("page", PAGE_MAIN);
            fontQuery = savedInstanceState.getString("fontQuery", "");
        }
        render();
    }

    /* ------------------------------------------------------------------ theme */

    private int surface() { return Ui.attrColor(this, com.google.android.material.R.attr.colorSurface, Ui.BG); }
    private int container() { return Ui.attrColor(this, com.google.android.material.R.attr.colorSurfaceContainer, Ui.BG); }
    private int background() { return Ui.attrColor(this, android.R.attr.colorBackground, Ui.BG); }
    private int onSurface() { return Ui.attrColor(this, com.google.android.material.R.attr.colorOnSurface, Ui.TEXT); }
    private int onSurfaceVariant() { return Ui.attrColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant, Ui.TEXT_LIGHT); }
    private int outlineVariant() { return Ui.attrColor(this, com.google.android.material.R.attr.colorOutlineVariant, Ui.DIVIDER); }
    private int primary() { return Ui.attrColor(this, com.google.android.material.R.attr.colorPrimary, Ui.ACCENT); }

    /* ------------------------------------------------------------ navigation */

    private MaterialToolbar buildTopBar() {
        MaterialToolbar b = new MaterialToolbar(this);
        b.setTitleTextColor(onSurface());
        b.setBackgroundColor(surface());
        b.setElevation(Ui.dp(this, 2));
        b.setNavigationIcon(android.R.drawable.ic_menu_revert);
        b.setNavigationIconTint(onSurface());
        b.setNavigationOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onBackPressed(); }
        });
        return b;
    }

    private void setBar(String title, boolean root) {
        bar.setTitle(title);
        if (!root) {
            bar.setNavigationIcon(android.R.drawable.ic_menu_revert);
            bar.setNavigationIconTint(onSurface());
        }
    }

    private void render() {
        fontRequestGeneration++;
        body.removeAllViews();
        if (PAGE_APPEARANCE.equals(page)) showAppearance();
        else if (PAGE_FONT.equals(page)) showFont();
        else if (PAGE_LANGUAGE.equals(page)) showLanguage();
        else showMain();
        if (Ui.hasCustomFont()) {
            // Bundled/downloaded fonts report their true ascent/descent only
            // after first layout; force a re-measure so text does not clip.
            body.requestLayout();
        }
        scroll.post(new Runnable() {
            @Override public void run() { scroll.scrollTo(0, 0); }
        });
    }

    @Override
    public void onBackPressed() {
        if (!PAGE_MAIN.equals(page)) {
            page = PAGE_MAIN;
            render();
        } else {
            finish();
        }
    }

    private void go(String p) { page = p; render(); }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("page", page);
        out.putString("fontQuery", fontQuery);
    }

    /* -------------------------------------------------------------- main page */

    private void showMain() {
        setBar(getString(R.string.settings_title), true);

        body.addView(section(R.string.page_appearance, 0));
        body.addView(card(new View[]{
                navRow(R.string.page_appearance, appearanceSummary(), PAGE_APPEARANCE),
                divider(),
                navRow(R.string.page_font, fontSummary(), PAGE_FONT),
                divider(),
                navRow(R.string.page_language, languageSummary(), PAGE_LANGUAGE)
        }));

        // About is pinned at the bottom of the main page, never a sub-page.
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

    private String appearanceSummary() {
        String theme;
        String t = Prefs.theme(this);
        if ("dark".equals(t)) theme = getString(R.string.mode_dark);
        else if ("light".equals(t)) theme = getString(R.string.mode_light);
        else theme = getString(R.string.mode_auto);
        int color = Prefs.monet(this)
                ? Ui.attrColor(this, com.google.android.material.R.attr.colorPrimary, Ui.ACCENT)
                : Prefs.accent(this);
        return theme + " · " + String.format("#%06X", 0xFFFFFF & color);
    }

    private String fontSummary() {
        String k = Prefs.font(this);
        if (k == null || "system".equals(k)) return getString(R.string.font_system);
        int res = bundledLabelRes(k);
        if (res != 0) return getString(res);
        return k.startsWith("g:") ? k.substring(2) : k;
    }

    private static int bundledLabelRes(String key) {
        if ("sans".equals(key)) return R.string.font_sans;
        if ("serif".equals(key)) return R.string.font_serif;
        if ("round".equals(key)) return R.string.font_round;
        if ("roboto".equals(key)) return R.string.font_roboto;
        if ("lora".equals(key)) return R.string.font_lora;
        if ("montserrat".equals(key)) return R.string.font_montserrat;
        if ("code".equals(key)) return R.string.font_code;
        if ("pacifico".equals(key)) return R.string.font_pacifico;
        return 0;
    }

    private String languageSummary() {
        String l = Prefs.language(this);
        if ("zh".equals(l)) return getString(R.string.lang_zh);
        if ("en".equals(l)) return getString(R.string.lang_en);
        return getString(R.string.lang_auto);
    }

    /* --------------------------------------------------------- appearance page */

    private void showAppearance() {
        setBar(getString(R.string.page_appearance), false);
        body.addView(section(R.string.dark_mode, R.string.dark_mode_hint));
        body.addView(card(new View[]{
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

        body.addView(section(R.string.theme_color, R.string.theme_color_hint));
        body.addView(card(new View[]{accentBlock()}));

        boolean monetOn = Prefs.monet(this);
        boolean supported = Build.VERSION.SDK_INT >= 27; // wallpaper colors API
        body.addView(spacer(12));
        body.addView(card(new View[]{
                switchRow(getString(R.string.monet),
                        supported ? getString(R.string.monet_hint) : getString(R.string.monet_unsupported),
                        monetOn && supported, new OnToggle() {
                            @Override public void onChanged(boolean checked) {
                                Prefs.setMonet(SettingsActivity.this, checked);
                                recreate();
                            }
                        })
        }));
        // Disable the switch on unsupported devices.
        View monetRow = body.getChildAt(body.getChildCount() - 1);
        if (!supported && monetRow instanceof MaterialCardView) {
            ((MaterialCardView) monetRow).setAlpha(0.5f);
        }

        body.addView(spacer(12));
        body.addView(card(new View[]{
                switchRow(getString(R.string.high_contrast), getString(R.string.high_contrast_hint),
                        Prefs.highContrast(this), new OnToggle() {
                            @Override public void onChanged(boolean checked) {
                                Prefs.setHighContrast(SettingsActivity.this, checked);
                                recreate();
                            }
                        })
        }));
    }

    /* -------------------------------------------------------------- font page */

    private void showFont() {
        setBar(getString(R.string.page_font), false);
        body.addView(section(R.string.font_hint, R.string.font_online_hint));

        // Search box
        final EditText search = new EditText(this);
        search.setHint(R.string.font_search);
        search.setSingleLine(true);
        search.setTextColor(onSurface());
        search.setHintTextColor(onSurfaceVariant());
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(container());
        bg.setCornerRadius(Ui.dp(this, 12));
        bg.setStroke(Ui.dp(this, 1), outlineVariant());
        search.setBackground(bg);
        search.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        body.addView(search, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final LinearProgressIndicator loading = new LinearProgressIndicator(this);
        loading.setIndeterminate(true);
        loading.setVisibility(View.VISIBLE);
        body.addView(loading, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final LinearLayout listWrap = new LinearLayout(this);
        listWrap.setOrientation(LinearLayout.VERTICAL);
        body.addView(listWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Built-in fonts are visible immediately, even while offline or before
        // the live catalogue finishes loading.
        final List<FontRepo.Font> builtins = new ArrayList<>();
        String[] builtinKeys = {"system", "sans", "serif", "round", "roboto", "lora",
                "montserrat", "code", "pacifico"};
        String[] builtinLabels = {getString(R.string.font_system), getString(R.string.font_sans),
                getString(R.string.font_serif), getString(R.string.font_round),
                getString(R.string.font_roboto), getString(R.string.font_lora),
                getString(R.string.font_montserrat), getString(R.string.font_code),
                getString(R.string.font_pacifico)};
        for (int i = 0; i < builtinKeys.length; i++) {
            FontRepo.Font f = new FontRepo.Font(builtinLabels[i], "内置 / Built-in");
            f.key = builtinKeys[i];
            builtins.add(f);
        }

        final FontAdapter adapter = new FontAdapter();
        adapter.setGroups(groupBuiltins(builtins));
        final ExpandableListView ev = new ExpandableListView(this);
        ev.setAdapter(adapter);
        ev.setGroupIndicator(null);
        ev.setDividerHeight(Ui.dp(this, 1));
        listWrap.addView(ev, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 500)));
        if (fontQuery.length() > 0) search.setText(fontQuery);
        else if (adapter.getGroupCount() > 0) ev.expandGroup(0);

        final int requestGeneration = ++fontRequestGeneration;
        new Thread(new Runnable() {
            @Override public void run() {
                final Map<String, List<FontRepo.Font>> live = FontRepo.catalog();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (isFinishing() || isDestroyed()
                                || requestGeneration != fontRequestGeneration) return;
                        loading.setVisibility(View.GONE);
                        if (live == null || live.isEmpty()) {
                            TextView err = Ui.text(SettingsActivity.this,
                                    getString(R.string.font_failed), 14, onSurfaceVariant(), false);
                            err.setPadding(0, Ui.dp(SettingsActivity.this, 12), 0, Ui.dp(SettingsActivity.this, 8));
                            listWrap.addView(err);
                            TextView retry = Ui.text(SettingsActivity.this,
                                    getString(R.string.font_retry), 15, primary(), true);
                            retry.setPadding(0, 0, 0, Ui.dp(SettingsActivity.this, 12));
                            retry.setOnClickListener(new View.OnClickListener() {
                                @Override public void onClick(View v) { go(PAGE_FONT); }
                            });
                            listWrap.addView(retry);
                            return;
                        }
                        adapter.setGroups(merge(builtins, live));
                        adapter.filter(fontQuery);
                        if (fontQuery.length() == 0 && adapter.getGroupCount() > 0) {
                            ev.expandGroup(0);
                        }
                    }
                });
            }
        }).start();

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                fontQuery = s.toString();
                adapter.filter(fontQuery);
            }
        });
    }

    private Map<String, List<FontRepo.Font>> groupBuiltins(List<FontRepo.Font> fonts) {
        Map<String, List<FontRepo.Font>> m = new LinkedHashMap<>();
        m.put("内置 / Built-in", fonts);
        return m;
    }

    private Map<String, List<FontRepo.Font>> merge(List<FontRepo.Font> builtins,
                                                    Map<String, List<FontRepo.Font>> live) {
        Map<String, List<FontRepo.Font>> m = new LinkedHashMap<>();
        m.put("内置 / Built-in", builtins);
        m.putAll(live);
        return m;
    }

    private class FontAdapter extends BaseExpandableListAdapter {
        private Map<String, List<FontRepo.Font>> allGroups = new LinkedHashMap<>();
        private Map<String, List<FontRepo.Font>> groups = new LinkedHashMap<>();
        private List<String> keys = new ArrayList<>();

        void setGroups(Map<String, List<FontRepo.Font>> g) {
            allGroups = g;
            groups = g;
            keys = new ArrayList<>(g.keySet());
            notifyDataSetChanged();
        }

        void filter(String q) {
            String query = q == null ? "" : q.toLowerCase(Locale.US).trim();
            Map<String, List<FontRepo.Font>> out = new LinkedHashMap<>();
            for (Map.Entry<String, List<FontRepo.Font>> e : allGroups.entrySet()) {
                List<FontRepo.Font> keep = new ArrayList<>();
                for (FontRepo.Font f : e.getValue()) {
                    if (query.isEmpty() || f.family.toLowerCase(Locale.US).contains(query)) keep.add(f);
                }
                if (!keep.isEmpty()) out.put(e.getKey(), keep);
            }
            groups = out;
            keys = new ArrayList<>(groups.keySet());
            notifyDataSetChanged();
        }

        private void rebuildFilter() {
            keys = new ArrayList<>(groups.keySet());
            notifyDataSetChanged();
        }

        @Override public int getGroupCount() { return keys.size(); }
        @Override public int getChildrenCount(int g) { return groups.get(keys.get(g)).size(); }
        @Override public Object getGroup(int g) { return keys.get(g); }
        @Override public Object getChild(int g, int c) { return groups.get(keys.get(g)).get(c); }
        @Override public long getGroupId(int g) { return g; }
        @Override public long getChildId(int g, int c) { return c; }
        @Override public boolean hasStableIds() { return false; }
        @Override public boolean isChildSelectable(int g, int c) { return true; }

        @Override public View getGroupView(int g, boolean expanded, View conv, ViewGroup parent) {
            LinearLayout v;
            if (conv instanceof LinearLayout && conv.getTag() == Boolean.TRUE) {
                v = (LinearLayout) conv;
                v.removeAllViews();
            } else {
                v = new LinearLayout(SettingsActivity.this);
                v.setTag(Boolean.TRUE);
            }
            v.setOrientation(LinearLayout.HORIZONTAL);
            v.setGravity(Gravity.CENTER_VERTICAL);
            v.setPadding(Ui.dp(SettingsActivity.this, 4), Ui.dp(SettingsActivity.this, 12),
                    Ui.dp(SettingsActivity.this, 4), Ui.dp(SettingsActivity.this, 12));
            v.setBackgroundColor(container());
            String title = keys.get(g) + "  (" + getChildrenCount(g) + ")";
            TextView t = Ui.text(SettingsActivity.this, title, 15, primary(), true);
            v.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView arrow = Ui.text(SettingsActivity.this, expanded ? "▴" : "▾", 14, onSurfaceVariant(), false);
            v.addView(arrow);
            return v;
        }

        @Override public View getChildView(final int g, final int c, boolean last,
                                           View conv, ViewGroup parent) {
            LinearLayout v;
            if (conv instanceof LinearLayout && conv.getTag() == Boolean.TRUE) {
                v = (LinearLayout) conv;
                v.removeAllViews();
            } else {
                v = new LinearLayout(SettingsActivity.this);
                v.setTag(Boolean.TRUE);
            }
            v.setOrientation(LinearLayout.HORIZONTAL);
            v.setGravity(Gravity.CENTER_VERTICAL);
            v.setMinimumHeight(Ui.dp(SettingsActivity.this, 48));
            v.setPadding(Ui.dp(SettingsActivity.this, 12), Ui.dp(SettingsActivity.this, 8),
                    Ui.dp(SettingsActivity.this, 8), Ui.dp(SettingsActivity.this, 8));
            v.setBackground(ripple());

            final FontRepo.Font f = groups.get(keys.get(g)).get(c);
            boolean selected = f.key.equals(Prefs.font(SettingsActivity.this));

            TextView name = Ui.text(SettingsActivity.this, f.family, 16,
                    selected ? primary() : onSurface(), selected);
            try {
                java.io.File local = Ui.fontFile(SettingsActivity.this, f.key);
                if (Ui.isBundledFont(f.key)) {
                    name.setTypeface(Typeface.createFromAsset(getAssets(), "fonts/" + f.key + ".ttf"));
                } else if (local != null && local.exists()) {
                    name.setTypeface(Typeface.createFromFile(local));
                }
            } catch (Exception ignored) { }
            v.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            if (selected) {
                TextView tick = Ui.text(SettingsActivity.this, "✓", 16, primary(), true);
                v.addView(tick);
            }

            v.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) { pickFont(f); }
            });
            return v;
        }
    }

    private void pickFont(final FontRepo.Font f) {
        // Bundled / system fonts apply instantly.
        if ("system".equals(f.key) || Ui.isBundledFont(f.key)) {
            Prefs.setFont(this, f.key);
            recreate();
            return;
        }
        // Google font: download (blocking dialog) then apply to app + editor.
        final androidx.appcompat.app.AlertDialog pd = Ui.dialog(this)
                .setTitle(R.string.font_downloading)
                .setCancelable(false)
                .show();
        final int requestGeneration = ++fontRequestGeneration;
        new Thread(new Runnable() {
            @Override public void run() {
                final java.io.File file = FontRepo.fontFile(SettingsActivity.this, f.key);
                final boolean ok = file != null && file.exists();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (isFinishing() || isDestroyed()
                                || requestGeneration != fontRequestGeneration) return;
                        try { pd.dismiss(); } catch (Exception ignored) { }
                        if (ok) {
                            Prefs.setFont(SettingsActivity.this, f.key);
                            Ui.applyTheme(SettingsActivity.this); // reload FONT
                            recreate();
                        } else {
                            Ui.dialog(SettingsActivity.this)
                                    .setMessage(R.string.font_failed)
                                    .setPositiveButton(R.string.ok, null)
                                    .show();
                        }
                    }
                });
            }
        }).start();
    }

    /* -------------------------------------------------------------- language */

    private void showLanguage() {
        setBar(getString(R.string.page_language), false);
        body.addView(section(R.string.language_hint, 0));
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
        box.addView(Ui.text(this, getString(titleRes), 14, primary(), true));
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

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Ui.dp(this, ROW_MIN));
        r.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10));
        r.setBackground(ripple());
        return r;
    }

    private android.graphics.drawable.Drawable ripple() {
        if (Ui.HIGH_CONTRAST) return null;
        try {
            return new android.graphics.drawable.RippleDrawable(
                    ColorStateList.valueOf(withAlpha(primary(), 0x1F)), null, null);
        } catch (Exception e) { return null; }
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private interface OnToggle { void onChanged(boolean checked); }

    private View navRow(int labelRes, String value, final String target) {
        LinearLayout r = row();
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
            @Override public void onClick(View view) { go(target); }
        });
        return r;
    }

    private View radioRow(String label, boolean selected, final Runnable onPick) {
        LinearLayout r = row();
        r.addView(Ui.text(this, label, 15, onSurface(), false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        MaterialRadioButton radio = new MaterialRadioButton(this);
        radio.setChecked(selected);
        radio.setClickable(false);
        radio.setFocusable(false);
        radio.setContentDescription(label);
        r.addView(radio);
        r.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onPick.run(); }
        });
        return r;
    }

    private View switchRow(String label, String hint, boolean checked, final OnToggle cb) {
        LinearLayout r = row();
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
            @Override public void onCheckedChanged(android.widget.CompoundButton b, boolean value) {
                cb.onChanged(value);
            }
        });
        r.addView(sw);
        return r;
    }

    private View linkRow(int labelRes, String value, final String url) {
        LinearLayout r = row();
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
            @Override public void onClick(View x) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                catch (Exception ignored) { }
            }
        });
        return r;
    }

    /* ---------------------------------------------------------------- accents */

    private View accentBlock() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 6));

        android.widget.GridLayout grid = new android.widget.GridLayout(this);
        grid.setColumnCount(5);
        final int current = Prefs.monet(this) ? -1 : Prefs.accent(this);
        for (final int color : ACCENTS) grid.addView(swatch(color, color == current), swatchParams());
        grid.addView(monetSwatch(current == -1), swatchParams());
        grid.addView(customSwatch(current, current != -1 && !isPreset(current)), swatchParams());
        box.addView(grid);
        return box;
    }

    private boolean isPreset(int color) {
        for (int c : ACCENTS) if (c == color) return true;
        return false;
    }

    private android.widget.GridLayout.LayoutParams swatchParams() {
        int cell = Ui.dp(this, 44);
        android.widget.GridLayout.LayoutParams p = new android.widget.GridLayout.LayoutParams();
        p.width = android.widget.GridLayout.LayoutParams.WRAP_CONTENT;
        p.height = cell;
        p.columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f);
        return p;
    }

    private View swatch(final int color, boolean selected) {
        return colorCell(color, selected, "", new Runnable() {
            @Override public void run() {
                Prefs.setMonet(SettingsActivity.this, false);
                Prefs.setAccent(SettingsActivity.this, color);
                recreate();
            }
        });
    }

    private View monetSwatch(boolean selected) {
        int monetColor = Ui.attrColor(this, com.google.android.material.R.attr.colorPrimary, Ui.ACCENT);
        FrameLayout cell = colorCell(monetColor, selected, "◐", new Runnable() {
            @Override public void run() {
                if (Build.VERSION.SDK_INT >= 27) {
                    Prefs.setMonet(SettingsActivity.this, true);
                    recreate();
                } else {
                    Ui.dialog(SettingsActivity.this).setMessage(R.string.monet_unsupported)
                            .setPositiveButton(R.string.ok, null).show();
                }
            }
        });
        cell.setContentDescription(getString(R.string.monet));
        return cell;
    }

    private View customSwatch(final int current, boolean active) {
        FrameLayout cell = colorCell(active ? current : 0xFF777777, active, "+", new Runnable() {
            @Override public void run() { pickCustomColor(); }
        });
        cell.setContentDescription(getString(R.string.custom_color));
        return cell;
    }

    private FrameLayout colorCell(int color, boolean selected, String glyph, final Runnable onClick) {
        FrameLayout cell = new FrameLayout(this);
        cell.setLayoutParams(swatchParams());
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        if (selected) circle.setStroke(Ui.dp(this, 3), onSurface());
        int size = Ui.dp(this, 36);
        FrameLayout inner = new FrameLayout(this);
        inner.setBackground(circle);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(size, size);
        ip.gravity = Gravity.CENTER;
        cell.addView(inner, ip);
        if (selected || !glyph.isEmpty()) {
            TextView t = Ui.text(this, selected && glyph.isEmpty() ? "✓" : glyph, 16,
                    checkColorFor(color), true);
            t.setGravity(Gravity.CENTER);
            inner.addView(t, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        cell.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onClick.run(); }
        });
        return cell;
    }

    private static int checkColorFor(int color) {
        double lum = 0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color);
        return lum > 150 ? 0xFF000000 : 0xFFFFFFFF;
    }

    private void pickCustomColor() {
        final int seed = Prefs.monet(this)
                ? Ui.attrColor(this, com.google.android.material.R.attr.colorPrimary, Ui.ACCENT)
                : Prefs.accent(this);
        final int[] rgb = {Color.red(seed), Color.green(seed), Color.blue(seed)};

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

        String[] names = {"R", "G", "B"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.addView(Ui.text(this, names[i], 13, onSurface(), true),
                    new LinearLayout.LayoutParams(Ui.dp(this, 18), ViewGroup.LayoutParams.WRAP_CONTENT));
            SeekBar bar = new SeekBar(this);
            bar.setMax(255);
            bar.setProgress(rgb[i]);
            ColorStateList tint = ColorStateList.valueOf(primary());
            bar.setProgressTintList(tint);
            bar.setThumbTintList(tint);
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int v, boolean u) {
                    rgb[idx] = v;
                    previewBg.setColor(Color.rgb(rgb[0], rgb[1], rgb[2]));
                    hex.setText(hexOf(rgb));
                }
                @Override public void onStartTrackingTouch(SeekBar s) { }
                @Override public void onStopTrackingTouch(SeekBar s) { }
            });
            r.addView(bar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(r);
        }
        Ui.dialog(this).setTitle(R.string.custom_color).setView(box)
                .setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        Prefs.setMonet(SettingsActivity.this, false);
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

    /* ----------------------------------------------------------------- about */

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
        TextView ver = Ui.text(this, getString(R.string.version_label) + " " + versionName(),
                12, onSurfaceVariant(), false);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vp.topMargin = Ui.dp(this, 2);
        ver.setLayoutParams(vp);
        nameBox.addView(ver);
        head.addView(nameBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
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

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) { return ""; }
    }
}
