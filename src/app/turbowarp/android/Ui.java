package app.turbowarp.android;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Shared Material Design 3 styling helpers.
 * Colours are resolved from the active Material3 DayNight theme, so light/dark
 * and dynamic-colour roles come straight from the M3 colour scheme.
 */
public class Ui {

    /* Live theme colours - recomputed by applyTheme() from the M3 theme. */
    public static int ACCENT = 0xFFBA3141;      // colorPrimary
    public static int ACCENT_DARK = 0xFF8F1526; // colorPrimaryContainer
    public static int BG = 0xFFFDF9F8;          // android:colorBackground
    public static int CARD = 0xFFFFFFFF;        // colorSurfaceContainerLowest
    public static int TEXT = 0xFF241A1B;        // colorOnSurface
    public static int TEXT_LIGHT = 0xFF534346;  // colorOnSurfaceVariant
    public static int DIVIDER = 0xFFD8C2C4;     // colorOutlineVariant
    public static int ON_PRIMARY = 0xFFFFFFFF;  // colorOnPrimary
    public static boolean HIGH_CONTRAST = false;
    public static boolean DARK = false;
    public static int THUMB_BG = 0xFFF5EBEA;    // colorSurfaceContainer

    /* Bundled UI font, loaded once per selection and reused by text(). */
    private static Typeface FONT = null;
    private static String loadedFont = null;

    public static boolean isDark(Context c) {
        String t = Prefs.theme(c);
        if ("dark".equals(t)) return true;
        if ("light".equals(t)) return false;
        int mode = c.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return mode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    /** Resolve an M3 theme attribute colour with a safe fallback. */
    public static int attrColor(Context c, int attr, int fallback) {
        return attr(c, attr, fallback);
    }

    private static int attr(Context c, int attr, int fallback) {
        try {
            TypedValue v = new TypedValue();
            // resolveRefs=true so ?attr chains such as colorPrimary -> @color/md_primary
            // are followed to a real ARGB value instead of a resource id.
            if (c.getTheme().resolveAttribute(attr, v, true)) {
                if (v.type >= TypedValue.TYPE_FIRST_COLOR_INT
                        && v.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                    return v.data;
                }
                if (v.resourceId != 0) {
                    try {
                        return c.getResources().getColor(v.resourceId);
                    } catch (Exception ignored) { }
                }
            }
        } catch (Exception ignored) { }
        return fallback;
    }

    /** Desired AppCompat night mode for the stored preference. */
    private static int nightModeFor(Context c) {
        String mode = Prefs.theme(c);
        if ("dark".equals(mode)) return androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES;
        if ("light".equals(mode)) return androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO;
        return androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    }

    /**
     * Apply the preference to AppCompat exactly once per change.
     * Setting the same value repeatedly is a no-op here, which prevents the
     * recreate loop that came from unconditionally calling setDefaultNightMode
     * inside every Activity#onCreate.
     */
    public static void syncNightMode(Context c) {
        int wanted = nightModeFor(c);
        if (androidx.appcompat.app.AppCompatDelegate.getDefaultNightMode() != wanted) {
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(wanted);
        }
    }

    public static void applyTheme(Context c) {
        HIGH_CONTRAST = Prefs.highContrast(c);
        syncNightMode(c);
        DARK = isDark(c);
        loadFont(c);

        ACCENT = attr(c, com.google.android.material.R.attr.colorPrimary, 0xFFBA3141);
        ACCENT_DARK = attr(c, com.google.android.material.R.attr.colorPrimaryContainer, 0xFF8F1526);
        BG = attr(c, android.R.attr.colorBackground, 0xFFFDF9F8);
        CARD = attr(c, com.google.android.material.R.attr.colorSurfaceContainerLowest, 0xFFFFFFFF);
        TEXT = attr(c, com.google.android.material.R.attr.colorOnSurface, 0xFF241A1B);
        TEXT_LIGHT = attr(c, com.google.android.material.R.attr.colorOnSurfaceVariant, 0xFF534346);
        DIVIDER = attr(c, com.google.android.material.R.attr.colorOutlineVariant, 0xFFD8C2C4);
        ON_PRIMARY = attr(c, com.google.android.material.R.attr.colorOnPrimary, 0xFFFFFFFF);
        THUMB_BG = attr(c, com.google.android.material.R.attr.colorSurfaceContainer, 0xFFF5EBEA);

        if (HIGH_CONTRAST) {
            // M3 high contrast: force maximum contrast on every role we expose,
            // including the ones the accent/primary surfaces use.
            int fg = DARK ? 0xFFFFFFFF : 0xFF000000;
            int bg = DARK ? 0xFF000000 : 0xFFFFFFFF;
            ACCENT = fg;
            ACCENT_DARK = fg;
            ON_PRIMARY = bg;
            BG = bg;
            CARD = bg;
            TEXT = fg;
            TEXT_LIGHT = fg;
            DIVIDER = fg;
            THUMB_BG = bg;
        }
    }

    /** Load the bundled typeface for the stored font preference (cached). */
    private static void loadFont(Context c) {
        String key = Prefs.font(c);
        if (key == null) key = "system";
        if (key.equals(loadedFont)) return;
        loadedFont = key;
        FONT = null;
        if ("system".equals(key)) return;
        if (!"sans".equals(key) && !"serif".equals(key) && !"round".equals(key)) return;
        try {
            FONT = Typeface.createFromAsset(c.getAssets(), "fonts/" + key + ".ttf");
        } catch (Exception e) {
            FONT = null;
        }
    }

    public static int darken(int color, float f) {
        int r = Math.round(Color.red(color) * f);
        int g = Math.round(Color.green(color) * f);
        int b = Math.round(Color.blue(color) * f);
        return Color.rgb(Math.min(r, 255), Math.min(g, 255), Math.min(b, 255));
    }

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }

    public static GradientDrawable round(int color, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable roundStroke(int color, float radiusDp, int strokeColor, Context c) {
        GradientDrawable d = round(color, radiusDp, c);
        d.setStroke(dp(c, HIGH_CONTRAST ? 2 : 1), strokeColor);
        return d;
    }

    /**
     * Text factory. The M3 textAppearance supplies font family, letter spacing
     * and line height; the explicit size and colour then win, so callers keep
     * full control while still getting Material metrics.
     */
    public static TextView text(Context c, String s, float sizeSp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        int appearance = textAppearance(sizeSp, bold);
        if (appearance != 0) {
            try {
                t.setTextAppearance(c, appearance);
            } catch (Exception ignored) { }
        }
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        t.setTextColor(color);
        if (FONT != null) {
            t.setTypeface(FONT, bold ? Typeface.BOLD : Typeface.NORMAL);
        } else if (bold) {
            t.setTypeface(t.getTypeface(), Typeface.BOLD);
        }
        t.setIncludeFontPadding(false);
        return t;
    }

    private static int textAppearance(float sizeSp, boolean bold) {
        // M3 type scale (titleLarge / titleMedium / bodyLarge / bodyMedium / labelMedium).
        if (sizeSp >= 20) return com.google.android.material.R.style.TextAppearance_Material3_TitleLarge;
        if (sizeSp >= 16) return bold
                ? com.google.android.material.R.style.TextAppearance_Material3_TitleMedium
                : com.google.android.material.R.style.TextAppearance_Material3_BodyLarge;
        if (sizeSp >= 13) return com.google.android.material.R.style.TextAppearance_Material3_BodyMedium;
        return com.google.android.material.R.style.TextAppearance_Material3_LabelMedium;
    }

    public static TextView iconButton(Context c, String glyph, float sizeSp) {
        TextView t = text(c, glyph, sizeSp, ON_PRIMARY, false);
        t.setGravity(Gravity.CENTER);
        int p = dp(c, 8);
        t.setPadding(p, p, p, p);
        return t;
    }

    /** M3 dialog: uses MaterialAlertDialogBuilder for ripple, shape and typography. */
    public static MaterialAlertDialogBuilder dialog(Context c) {
        return new MaterialAlertDialogBuilder(c);
    }
}
