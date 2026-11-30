package cn.blockforge.zombiegrapple.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent;

/** Holds the player rotation each tick and adjusts the camera separately each frame. */
public final class ViewLock {

    private static boolean locked;

    private static float yaw;
    private static float pitch;

    private static float cameraYaw;
    private static float cameraPitch;
    private static boolean cameraCaptured;

    private ViewLock() {
    }

    public static void lock() {
        if (locked) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        locked = true;
        yaw = mc.player.getYRot();
        pitch = mc.player.getXRot();
        cameraCaptured = false;
    }

    public static void unlock() {
        if (!locked) {
            return;
        }
        locked = false;
        cameraCaptured = false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yRotO = yaw;
        mc.player.xRotO = pitch;
        mc.player.setYHeadRot(yaw);
    }

    public static boolean isLocked() {
        return locked;
    }

    public static boolean capture(float currentYaw, float currentPitch) {
        if (!locked) {
            return false;
        }
        if (!cameraCaptured) {
            cameraYaw = currentYaw;
            cameraPitch = currentPitch;
            cameraCaptured = true;
        }
        return true;
    }

    static void applyCamera(Minecraft mc, ViewportEvent.ComputeCameraAngles event, float shake) {
        float renderYaw = cameraYaw;
        float renderPitch = cameraPitch;
        if (ClientGrabState.isActive()) {
            Entity mob = mc.level == null ? null : mc.level.getEntity(ClientGrabState.mobEntityId());
            if (mob != null && mc.options.getCameraType() != CameraType.THIRD_PERSON_FRONT) {
                Vec3 direction = mob.getEyePosition((float) event.getPartialTick())
                        .subtract(event.getCamera().getPosition());
                double horizontal = Math.hypot(direction.x, direction.z);
                if (horizontal > 0.01D) {
                    float targetYaw = (float) Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90.0F;
                    float targetPitch = (float) -Math.toDegrees(Math.atan2(direction.y, horizontal));
                    float focus = ClientGrabState.pressure() * 0.95F * ScreenFx.tension();
                    renderYaw += Mth.wrapDegrees(targetYaw - cameraYaw) * focus;
                    renderPitch = Mth.lerp(focus, cameraPitch, targetPitch);
                }
            }
            renderYaw += MouseStruggle.yaw();
            renderPitch += MouseStruggle.pitch();
        }
        event.setYaw(renderYaw + shake);
        event.setPitch(Mth.clamp(renderPitch + shake * 0.6F, -90.0F, 90.0F));
        event.setRoll(shake * 0.5F);
    }

    public static void holdPlayer() {
        if (!locked) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yRotO = yaw;
        mc.player.xRotO = pitch;
        mc.player.setYHeadRot(yaw);
    }

    public static void reset() {
        locked = false;
        cameraCaptured = false;
        yaw = 0.0F;
        pitch = 0.0F;
        cameraYaw = 0.0F;
        cameraPitch = 0.0F;
    }
}
