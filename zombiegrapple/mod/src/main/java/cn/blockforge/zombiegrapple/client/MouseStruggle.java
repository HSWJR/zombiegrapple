package cn.blockforge.zombiegrapple.client;

import cn.blockforge.zombiegrapple.network.GrabPressPacket;
import cn.blockforge.zombiegrapple.network.ModNetwork;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;

/** Pairs each new movement key press with mouse movement at most once. */
final class MouseStruggle {

    private static final double DISTANCE_PER_PULSE = 32.0D;
    /** Lets mouse motion pair with a tap immediately after the key is released. */
    private static final long TAP_WINDOW_MS = 200L;
    private static double activity;
    private static double comboEnergy;
    private static long tapWindowEnds;
    private static boolean pendingTap;
    private static float yaw;
    private static float pitch;
    private static int cooldown;

    private MouseStruggle() {
    }

    static void noteMovementPress(Minecraft mc) {
        if (!canStruggle(mc)) {
            return;
        }
        long now = Util.getMillis();
        if (now >= tapWindowEnds) {
            comboEnergy = 0.0D;
        }
        pendingTap = true;
        tapWindowEnds = now + TAP_WINDOW_MS;
    }

    static void move(double dx, double dy) {
        double distance = Math.hypot(dx, dy);
        if (!Double.isFinite(distance) || distance <= 0.0D) {
            return;
        }
        double amount = distance / DISTANCE_PER_PULSE;
        activity = Math.min(1.0D, activity + amount);
        yaw = clampAngle(yaw + dx * 0.035D);
        pitch = clampAngle(pitch + dy * 0.035D);
        if (pendingTap && Util.getMillis() < tapWindowEnds) {
            comboEnergy = Math.min(1.0D, comboEnergy + amount);
        }
    }

    static void tick(Minecraft mc) {
        if (!canStruggle(mc)) {
            reset();
            return;
        }
        yaw *= 0.65F;
        pitch *= 0.65F;
        activity *= 0.78D;
        if (cooldown > 0) {
            cooldown--;
        }
        if (Util.getMillis() >= tapWindowEnds) {
            pendingTap = false;
            comboEnergy = 0.0D;
        } else if (pendingTap && cooldown == 0 && comboEnergy >= 1.0D) {
            pendingTap = false;
            comboEnergy = 0.0D;
            cooldown = GrabPressPacket.INTERVAL_TICKS;
            ClientGrabState.noteCombo();
            ModNetwork.CHANNEL.sendToServer(new GrabPressPacket());
        }
    }

    private static boolean canStruggle(Minecraft mc) {
        return ClientGrabState.isActive() && mc.screen == null && mc.isWindowActive()
                && mc.mouseHandler.isMouseGrabbed();
    }

    static float keyboardActivity() {
        return Math.max(0L, tapWindowEnds - Util.getMillis()) / (float) TAP_WINDOW_MS;
    }

    static float activity() {
        return (float) activity;
    }

    static float yaw() {
        return yaw;
    }

    static float pitch() {
        return pitch;
    }

    static void reset() {
        activity = 0.0D;
        comboEnergy = 0.0D;
        tapWindowEnds = 0L;
        pendingTap = false;
        yaw = 0.0F;
        pitch = 0.0F;
        cooldown = 0;
    }

    private static float clampAngle(double angle) {
        return (float) Math.max(-2.0D, Math.min(2.0D, angle));
    }
}
