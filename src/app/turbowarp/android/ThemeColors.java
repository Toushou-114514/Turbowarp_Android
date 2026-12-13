package app.turbowarp.android;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;

import androidx.core.graphics.ColorUtils;

/**
 * Builds a full Material 3 tonal palette from a seed colour at runtime.
 *
 * The seed is either the user's manual accent or, on Android 12+ with the
 * "Monet" option enabled, the primary colour sampled from the system wallpaper.
 * Generating the palette ourselves keeps every colour under our control and
 * avoids fragile reflection into Resources.Theme.
 */
final class ThemeColors {

    int primary, onPrimary, primaryContainer, onPrimaryContainer;
    int secondary, onSecondary, secondaryContainer, onSecondaryContainer;
    int tertiary, onTertiary, tertiaryContainer, onTertiaryContainer;
    int surface, surfaceContainer, surfaceContainerLow, onSurface, onSurfaceVariant;
    int background, outlineVariant, inverseSurface, inverseOnSurface;

    static ThemeColors make(Context c, boolean dark) {
        ThemeColors p = new ThemeColors();
        int seed = seedColor(c);
        float[] h = new float[3];
        ColorUtils.colorToHSL(seed, h);
        float hue = h[0];
        float sat = clamp(h[1], 0.32f, 0.90f);
        float lig = clamp(h[2], 0.36f, 0.60f);
        float hue2 = (hue + 0.08f) % 1f;

        p.primary = ColorUtils.HSLToColor(new float[]{hue, sat, lig});
        p.onPrimary = onColor(p.primary);
        p.primaryContainer = ColorUtils.HSLToColor(new float[]{hue, sat * 0.55f, dark ? 0.28f : 0.90f});
        p.onPrimaryContainer = ColorUtils.HSLToColor(new float[]{hue, sat * 0.70f, dark ? 0.88f : 0.20f});

        p.secondary = ColorUtils.HSLToColor(new float[]{hue, sat * 0.34f, dark ? 0.74f : 0.43f});
        p.onSecondary = onColor(p.secondary);
        p.secondaryContainer = ColorUtils.HSLToColor(new float[]{hue, sat * 0.24f, dark ? 0.26f : 0.92f});
        p.onSecondaryContainer = ColorUtils.HSLToColor(new float[]{hue, sat * 0.34f, dark ? 0.86f : 0.22f});

        p.tertiary = ColorUtils.HSLToColor(new float[]{hue2, sat * 0.60f, dark ? 0.76f : 0.46f});
        p.onTertiary = onColor(p.tertiary);
        p.tertiaryContainer = ColorUtils.HSLToColor(new float[]{hue2, sat * 0.30f, dark ? 0.28f : 0.92f});
        p.onTertiaryContainer = ColorUtils.HSLToColor(new float[]{hue2, sat * 0.50f, dark ? 0.86f : 0.22f});

        // Neutral surfaces carry just a trace of the seed hue for a cohesive look.
        p.surface = ColorUtils.HSLToColor(new float[]{hue, 0.05f, dark ? 0.10f : 0.99f});
        p.background = p.surface;
        p.surfaceContainerLow = ColorUtils.HSLToColor(new float[]{hue, 0.05f, dark ? 0.14f : 0.97f});
        p.surfaceContainer = ColorUtils.HSLToColor(new float[]{hue, 0.06f, dark ? 0.18f : 0.95f});
        p.onSurface = dark ? Color.rgb(234, 230, 232) : Color.rgb(29, 25, 27);
        p.onSurfaceVariant = dark ? Color.rgb(202, 194, 197) : Color.rgb(76, 68, 71);
        p.outlineVariant = dark ? Color.rgb(88, 80, 84) : Color.rgb(220, 208, 211);
        p.inverseSurface = dark ? Color.rgb(234, 230, 232) : Color.rgb(52, 47, 50);
        p.inverseOnSurface = dark ? Color.rgb(52, 47, 50) : Color.rgb(250, 246, 248);
        return p;
    }

    /** Map a Material attr id to a generated colour, or MIN_VALUE when not ours. */
    int forAttr(int attr) {
        if (attr == com.google.android.material.R.attr.colorPrimary) return primary;
        if (attr == com.google.android.material.R.attr.colorOnPrimary) return onPrimary;
        if (attr == com.google.android.material.R.attr.colorPrimaryContainer) return primaryContainer;
        if (attr == com.google.android.material.R.attr.colorOnPrimaryContainer) return onPrimaryContainer;
        if (attr == com.google.android.material.R.attr.colorSecondary) return secondary;
        if (attr == com.google.android.material.R.attr.colorOnSecondary) return onSecondary;
        if (attr == com.google.android.material.R.attr.colorSecondaryContainer) return secondaryContainer;
        if (attr == com.google.android.material.R.attr.colorOnSecondaryContainer) return onSecondaryContainer;
        if (attr == com.google.android.material.R.attr.colorTertiary) return tertiary;
        if (attr == com.google.android.material.R.attr.colorOnTertiary) return onTertiary;
        if (attr == com.google.android.material.R.attr.colorTertiaryContainer) return tertiaryContainer;
        if (attr == com.google.android.material.R.attr.colorOnTertiaryContainer) return onTertiaryContainer;
        if (attr == com.google.android.material.R.attr.colorSurface) return surface;
        if (attr == com.google.android.material.R.attr.colorSurfaceContainerLow) return surfaceContainerLow;
        if (attr == com.google.android.material.R.attr.colorSurfaceContainer) return surfaceContainer;
        if (attr == com.google.android.material.R.attr.colorOnSurface) return onSurface;
        if (attr == com.google.android.material.R.attr.colorOnSurfaceVariant) return onSurfaceVariant;
        if (attr == com.google.android.material.R.attr.colorOutlineVariant) return outlineVariant;
        if (attr == com.google.android.material.R.attr.colorSurfaceInverse) return inverseSurface;
        if (attr == com.google.android.material.R.attr.colorOnSurfaceInverse) return inverseOnSurface;
        if (attr == android.R.attr.colorBackground) return background;
        return Integer.MIN_VALUE;
    }

    private static int seedColor(Context c) {
        if (Prefs.monet(c) && Build.VERSION.SDK_INT >= 27) {
            try {
                WallpaperColors wc = WallpaperManager.getInstance(c)
                        .getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
                if (wc != null && wc.getPrimaryColor() != null) {
                    return wc.getPrimaryColor().toArgb();
                }
            } catch (Exception ignored) { }
        }
        return Prefs.accent(c);
    }

    private static int onColor(int color) {
        double lum = 0.299 * Color.red(color) + 0.587 * Color.green(color)
                + 0.114 * Color.blue(color);
        return lum > 150 ? 0xFF000000 : 0xFFFFFFFF;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
