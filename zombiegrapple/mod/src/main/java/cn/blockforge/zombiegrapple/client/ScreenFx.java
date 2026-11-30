package cn.blockforge.zombiegrapple.client;

import cn.blockforge.zombiegrapple.GrabConfig;
import cn.blockforge.zombiegrapple.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

public final class ScreenFx {

    private static final long PUSH_MS = 90L;
    private static final long HOLD_MS = 120L;
    private static final long RELEASE_MS = 280L;
    private static final long TOTAL_MS = PUSH_MS + HOLD_MS + RELEASE_MS;

    private static final int HIT_VIGNETTE = 0xA8;

    private static final long TENSION_IN_MS = 260L;

    private static final int TENSION_VIGNETTE = 0x5A;
    private static final int TENSION_DANGER_VIGNETTE = 0x3E;

    private static final float SHAKE_DEG = 0.85F;

    private static final long IMPACT_MS = 260L;
    private static final float IMPACT_DEG = 1.8F;

    private static final long FLASH_MS = 340L;
    private static final int FLASH_FAIL_ALPHA = 0x6E;
    static final int FLASH_RGB = 0xFF3B30;

    private static long startMs = -1L;

    private static long tensionStartMs = -1L;

    private static float danger;

    private static long flashStartMs = -1L;

    private static long impactStartMs = -1L;

    private ScreenFx() {
    }

    public static void trigger() {
        if (!GrabConfig.cinematicEffect()) {
            return;
        }
        startMs = Util.getMillis();
        SoundEvent sound = ModSounds.SLOWMO.get();
        if (sound != null) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 0.75F, 0.55F));
        }
    }

    public static void beginTension() {
        if (!GrabConfig.cinematicEffect()) {
            return;
        }
        tensionStartMs = Util.getMillis();
        danger = 0.0F;
    }

    public static void setDanger(float value) {
        danger = Math.max(0.0F, Math.min(1.0F, value));
    }

    public static void failFlash() {
        if (!GrabConfig.cinematicEffect()) {
            return;
        }
        flashStartMs = Util.getMillis();
        impactStartMs = flashStartMs;
    }

    private static float strength() {
        if (startMs < 0L) {
            return 0.0F;
        }
        long elapsed = Util.getMillis() - startMs;
        if (elapsed >= TOTAL_MS) {
            startMs = -1L;
            return 0.0F;
        }
        if (elapsed < PUSH_MS) {
            return elapsed / (float) PUSH_MS;
        }
        if (elapsed < PUSH_MS + HOLD_MS) {
            return 1.0F;
        }
        return 1.0F - (elapsed - PUSH_MS - HOLD_MS) / (float) RELEASE_MS;
    }

    public static float tension() {
        if (tensionStartMs < 0L) {
            return 0.0F;
        }
        long elapsed = Util.getMillis() - tensionStartMs;
        if (elapsed >= TENSION_IN_MS) {
            return 1.0F;
        }
        return Math.max(0.0F, elapsed / (float) TENSION_IN_MS);
    }

    private static float pulse() {
        if (tensionStartMs < 0L) {
            return 0.0F;
        }
        long elapsed = Util.getMillis() - tensionStartMs;
        return (float) (0.5D + 0.5D * Math.sin(elapsed / 210.0D));
    }

    public static int vignetteAlpha() {
        float hit = strength() * HIT_VIGNETTE;
        float tension = tension();
        float hold = 0.0F;
        if (tension > 0.0F) {
            float base = TENSION_VIGNETTE + TENSION_DANGER_VIGNETTE * danger;
            hold = base * tension * (0.82F + 0.18F * pulse());
        }
        return Math.round(Math.min(255.0F, Math.max(hit, hold)));
    }

    public static int vignetteRgb() {
        float t = Math.max(0.0F, Math.min(1.0F, danger)) * (0.65F + 0.35F * pulse());
        int r = Math.round(0x0A + (0x4A - 0x0A) * t);
        int g = Math.round(0x0A + (0x08 - 0x0A) * t);
        int b = Math.round(0x0A + (0x08 - 0x0A) * t);
        return (r << 16) | (g << 8) | b;
    }

    public static float shake() {
        float tension = tension();
        float result = 0.0F;
        if (tension > 0.0F) {
            long elapsed = Util.getMillis() - tensionStartMs;
            double n1 = Math.sin(elapsed / 47.0D) * 0.6D + Math.sin(elapsed / 23.0D) * 0.4D;
            float amplitude = SHAKE_DEG * tension * (0.25F + 0.75F * danger);
            result += (float) (n1 * amplitude);
        }

        if (impactStartMs >= 0L) {
            long elapsed = Util.getMillis() - impactStartMs;
            if (elapsed >= IMPACT_MS) {
                impactStartMs = -1L;
            } else {
                float left = 1.0F - elapsed / (float) IMPACT_MS;
                float n = (float) (Math.sin(elapsed / 21.0D) * 0.7D + Math.sin(elapsed / 11.0D) * 0.3D);
                result += n * IMPACT_DEG * left * left;
            }
        }
        return result;
    }

    public static int flashAlpha() {
        if (flashStartMs < 0L) {
            return 0;
        }
        long elapsed = Util.getMillis() - flashStartMs;
        if (elapsed >= FLASH_MS) {
            flashStartMs = -1L;
            return 0;
        }
        float left = 1.0F - elapsed / (float) FLASH_MS;
        return Math.round(FLASH_FAIL_ALPHA * left * left);
    }

    public static void reset() {
        startMs = -1L;
        tensionStartMs = -1L;
        danger = 0.0F;
        flashStartMs = -1L;
        impactStartMs = -1L;
    }
}
