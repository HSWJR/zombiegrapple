package cn.blockforge.zombiegrapple.server;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import cn.blockforge.zombiegrapple.network.GrabFacingPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public final class MobFreezer {

    private static final String TAG_UNTIL = "zombiegrapple_freeze_until";
    private static final String TAG_AI = "zombiegrapple_freeze_ai";

    private static final Map<UUID, Frozen> FROZEN = new HashMap<>();

    private MobFreezer() {
    }

    public record Anchor(double x, double y, double z,
                         float yRot, float xRot, float headRot, float bodyRot) {

        public static Anchor of(Mob mob) {
            return new Anchor(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), mob.getXRot(),
                    mob.getYHeadRot(), mob.yBodyRot);
        }

        private void pin(Mob mob, float yaw, float headYaw, float bodyYaw) {
            mob.setNoAi(true);
            mob.getNavigation().stop();
            mob.setDeltaMovement(Vec3.ZERO);
            mob.zza = 0.0F;
            mob.xxa = 0.0F;

            if (!mob.isPassenger()) {
                mob.setPos(x, y, z);
            }
            mob.setYRot(yaw);
            mob.setXRot(xRot);
            mob.yRotO = yaw;
            mob.xRotO = xRot;
            mob.setYHeadRot(headYaw);
            mob.yHeadRotO = headYaw;
            mob.yBodyRot = bodyYaw;
            mob.yBodyRotO = bodyYaw;

            mob.walkAnimation.update(0.0F, 1.0F);
            mob.walkAnimation.setSpeed(0.0F);
        }
    }

    private static final class Frozen {
        final Mob mob;
        final ServerLevel level;
        final Anchor anchor;

        final boolean restoreAi;
        long untilTick;
        Float facing;
        float yaw;
        float headYaw;
        float bodyYaw;

        Frozen(Mob mob, Anchor anchor, boolean restoreAi, long untilTick) {
            this.mob = mob;
            this.level = (ServerLevel) mob.level();
            this.anchor = anchor;
            this.restoreAi = restoreAi;
            this.untilTick = untilTick;
            this.yaw = anchor.yRot();
            this.headYaw = anchor.headRot();
            this.bodyYaw = anchor.bodyRot();
        }

        void tickTurn() {
            if (facing != null) {
                yaw = GrabFacingPacket.turnToward(yaw, facing);
                headYaw = GrabFacingPacket.turnToward(headYaw, facing);
                bodyYaw = GrabFacingPacket.turnToward(bodyYaw, facing);
            }
        }

        void pin() {
            anchor.pin(mob, yaw, headYaw, bodyYaw);
        }
    }

    public static void freeze(Mob mob, int ticks) {
        ensureFrozen(mob, ticks, false);
    }

    public static boolean faceWhileFrozen(Mob mob, int ticks, double playerX, double playerZ) {
        freeze(mob, ticks);
        Frozen frozen = FROZEN.get(mob.getUUID());
        if (frozen == null) {
            return false;
        }
        double dx = playerX - frozen.anchor.x();
        double dz = playerZ - frozen.anchor.z();
        frozen.facing = dx * dx + dz * dz > 1.0E-6D
                ? (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F : frozen.bodyYaw;
        GrabFacingPacket.broadcast(mob, frozen.facing);
        return facesPlayer(mob);
    }

    public static boolean facesPlayer(Mob mob) {
        Frozen frozen = FROZEN.get(mob.getUUID());
        return frozen != null && frozen.facing != null
                && Math.abs(Mth.wrapDegrees(frozen.facing - frozen.bodyYaw)) <= 10.0F
                && Math.abs(Mth.wrapDegrees(frozen.facing - frozen.headYaw)) <= 10.0F;
    }

    public static void syncFacingTo(ServerPlayer viewer, Mob mob) {
        Frozen frozen = FROZEN.get(mob.getUUID());
        if (frozen != null && frozen.mob == mob && frozen.facing != null) {
            GrabFacingPacket.sendTo(viewer, mob, frozen.facing);
        }
    }

    public static void refreeze(Mob mob, int ticks) {
        ensureFrozen(mob, ticks, true);
    }

    private static void ensureFrozen(Mob mob, int ticks, boolean reset) {
        if (mob == null || ticks <= 0 || !mob.isAlive() || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        UUID id = mob.getUUID();
        long until = level.getGameTime() + ticks;
        Frozen running = FROZEN.get(id);
        if (running != null) {
            running.untilTick = reset ? until : Math.max(running.untilTick, until);
            running.pin();
            return;
        }

        Frozen frozen = new Frozen(mob, Anchor.of(mob), !mob.isNoAi(), until);
        FROZEN.put(id, frozen);
        CompoundTag tag = mob.getPersistentData();
        tag.putLong(TAG_UNTIL, until);
        tag.putBoolean(TAG_AI, frozen.restoreAi);
        frozen.pin();
    }

    public static void tickAll() {
        if (FROZEN.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Frozen>> iterator = FROZEN.entrySet().iterator();
        while (iterator.hasNext()) {
            Frozen frozen = iterator.next().getValue();
            Mob mob = frozen.mob;
            if (mob.isRemoved() || !mob.isAlive() || mob.level() != frozen.level) {
                iterator.remove();
                continue;
            }
            if (frozen.level.getGameTime() > frozen.untilTick) {
                iterator.remove();
                thaw(frozen);
                continue;
            }
            frozen.tickTurn();
            frozen.pin();
        }
    }

    public static void release(Mob mob) {
        if (mob == null) {
            return;
        }
        Frozen frozen = FROZEN.remove(mob.getUUID());
        if (frozen != null) {
            thaw(frozen);
        }
    }

    private static void thaw(Frozen frozen) {
        Mob mob = frozen.mob;
        if (frozen.facing != null) {
            GrabFacingPacket.stop(mob);
        }
        CompoundTag tag = mob.getPersistentData();
        tag.remove(TAG_UNTIL);
        tag.remove(TAG_AI);
        if (frozen.restoreAi && !mob.isRemoved() && mob.isAlive()) {
            mob.setNoAi(false);
        }
        mob.getNavigation().stop();
    }

    public static void selfHeal(Mob mob) {

        if (!mob.isNoAi()) {
            return;
        }
        CompoundTag tag = mob.getPersistentData();
        if (!tag.contains(TAG_UNTIL)) {
            return;
        }
        Frozen running = FROZEN.get(mob.getUUID());

        if (running != null && running.mob == mob && running.untilTick >= mob.level().getGameTime()) {
            return;
        }
        if (running != null && running.mob != mob) {
            FROZEN.remove(mob.getUUID());
        }
        boolean restoreAi = tag.getBoolean(TAG_AI);
        tag.remove(TAG_UNTIL);
        tag.remove(TAG_AI);
        if (restoreAi) {
            mob.setNoAi(false);
        }
    }
}
