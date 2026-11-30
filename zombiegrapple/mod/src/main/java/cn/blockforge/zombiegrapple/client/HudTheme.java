package cn.blockforge.zombiegrapple.client;

import java.util.Locale;

import cn.blockforge.zombiegrapple.GrabConfig;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class HudTheme {

    public static final int TEXT = 0xFFEDEDED;

    public static final int KEY_BG = 0xB01A1A1A;
    public static final int KEY_BORDER = 0x80FFFFFF;
    public static final int KEY_TEXT = 0xFFF0F0F0;

    public static final int KEY_LIT_BG = 0xF2FFFFFF;
    public static final int KEY_LIT_BORDER = 0xFFFFFFFF;
    public static final int KEY_LIT_TEXT = 0xFF141414;

    public static final int FAIL_RED = 0xF2C63B3B;

    public static final int BAR_BG = 0x70101010;
    public static final int BAR_FILL = 0xFFF0F0F0;
    public static final int BAR_LOW = 0xFFFF5252;

    public static final float LOW_TIME_RATIO = 0.3F;

    private static final float BASE_W = 480.0F;
    private static final float BASE_H = 270.0F;

    private HudTheme() {
    }

    public static float sizeFactor(int guiWidth, int guiHeight) {
        float rel = Math.min(guiWidth / BASE_W, guiHeight / BASE_H);
        return Math.max(0.75F, Math.min(3.0F, rel));
    }

    public static float scale(int guiWidth, int guiHeight) {
        return Math.max(0.8F, Math.min(1.35F, sizeFactor(guiWidth, guiHeight)));
    }

    public static float drift(int guiWidth, int guiHeight) {
        return Math.max(5.0F, Math.min(28.0F, 7.5F * sizeFactor(guiWidth, guiHeight)));
    }

    public static float driftAmount(int guiWidth, int guiHeight, float spread) {
        return drift(guiWidth, guiHeight) * GrabConfig.hudDrift() * clamp01(spread);
    }

    public static int wobble(float time, float phase, float amplitude) {
        return Math.round((float) Math.sin(time * 1.9F + phase) * Math.max(0.0F, amplitude));
    }

    public static int px(float base, float scale) {
        return Math.max(1, Math.round(base * scale));
    }

    public static void keyCap(GuiGraphics graphics, Font font, int x, int y, int w, int h,
                              String label, int background, int border, int text) {
        graphics.fill(x, y, x + w, y + h, background);
        graphics.renderOutline(x, y, w, h, border);
        graphics.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, text);
    }

    public static void bar(GuiGraphics graphics, int x, int y, int w, int h,
                           float ratio, int color, boolean fromRight) {
        graphics.fill(x, y, x + w, y + h, BAR_BG);
        int fillW = Math.round(w * clamp01(ratio));
        if (fillW <= 0) {
            return;
        }
        if (fromRight) {
            graphics.fill(x + w - fillW, y, x + w, y + h, color);
        } else {
            graphics.fill(x, y, x + fillW, y + h, color);
        }
    }

    public static float clamp01(float ratio) {
        return Math.max(0.0F, Math.min(1.0F, ratio));
    }

    public static int mix(int from, int to, float t) {
        float k = clamp01(t);
        int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * k);
        int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * k);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * k);
        return ((to >>> 24) << 24) | (r << 16) | (g << 8) | b;
    }

    public static String keyLabel(KeyMapping mapping, String fallback) {
        try {
            String label = mapping.getTranslatedKeyMessage().getString().trim().toUpperCase(Locale.ROOT);
            if (!label.isEmpty()) {
                return label.length() > 4 ? label.substring(0, 4) : label;
            }
        } catch (Throwable ignored) {
        }
        return fallback;
    }

}
