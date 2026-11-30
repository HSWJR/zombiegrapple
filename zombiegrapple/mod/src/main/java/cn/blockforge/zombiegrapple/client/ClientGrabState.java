package cn.blockforge.zombiegrapple.client;

import cn.blockforge.zombiegrapple.FightMath;
import cn.blockforge.zombiegrapple.network.GrabSyncPacket;
import net.minecraft.Util;

public final class ClientGrabState {

    private static final int SAFETY_TICKS = 120;
    private static boolean active;
    private static int mobEntityId = -1;
    private static float progress;
    private static float visualProgress;
    private static long lastFrameMs;
    private static int drainTicks = 80;
    private static float pressGain = 0.07F;
    private static float lateMultiplier = 1.7F;
    private static int silentTicks;

    private ClientGrabState() {
    }

    public static void apply(GrabSyncPacket packet) {
        if (!packet.active) {
            finish(packet.result);
            return;
        }
        boolean first = !active;
        active = true;
        mobEntityId = packet.mobEntityId;
        progress = packet.progress;
        drainTicks = Math.max(1, packet.drainTicks);
        pressGain = packet.pressGain;
        lateMultiplier = packet.lateMultiplier;
        silentTicks = 0;
        if (first) {
            visualProgress = progress;
            lastFrameMs = Util.getMillis();
            MouseStruggle.reset();
            HudOutro.reset();
            ScreenFx.reset();
            ScreenFx.trigger();
            ScreenFx.beginTension();
            ScreenFx.setDanger(pressure());
            ViewLock.lock();
        }
    }

    private static void finish(int result) {
        if (!active) {
            return;
        }
        reset();
        ScreenFx.reset();
        ViewLock.unlock();
        if (result == GrabSyncPacket.RESULT_FAIL) {
            HudOutro.playFailure();
            ScreenFx.failFlash();
        }
    }

    static void noteCombo() {
        progress = Math.min(1.0F, progress + pressGain);
    }

    public static void tick() {
        if (!active) {
            return;
        }
        progress = Math.max(0.0F, progress - (float) (FightMath.drainFactor(progress, lateMultiplier) / drainTicks));
        if (++silentTicks > SAFETY_TICKS) {
            finish(GrabSyncPacket.RESULT_NONE);
        }
    }

    static void updateVisualProgress() {
        if (!active) {
            return;
        }
        long now = Util.getMillis();
        float blend = 1.0F - (float) Math.exp(-Math.min(80L, now - lastFrameMs) / 90.0D);
        visualProgress += (progress - visualProgress) * blend;
        lastFrameMs = now;
        ScreenFx.setDanger(pressure());
    }

    public static void reset() {
        active = false;
        mobEntityId = -1;
        progress = 0.0F;
        visualProgress = 0.0F;
        silentTicks = 0;
        MouseStruggle.reset();
        GrabInputLock.releaseCursor();
    }

    public static boolean isActive() {
        return active;
    }

    static int mobEntityId() {
        return mobEntityId;
    }

    static float pressure() {
        return 1.0F - progress();
    }

    static float progress() {
        return HudTheme.clamp01(visualProgress);
    }
}
