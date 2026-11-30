package cn.blockforge.zombiegrapple.server;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import cn.blockforge.zombiegrapple.FightMath;
import cn.blockforge.zombiegrapple.GrabConfig;
import cn.blockforge.zombiegrapple.GrabPose;
import cn.blockforge.zombiegrapple.ModSounds;
import cn.blockforge.zombiegrapple.network.GrabPressPacket;
import cn.blockforge.zombiegrapple.network.GrabSyncPacket;
import cn.blockforge.zombiegrapple.network.ModNetwork;
import cn.blockforge.zombiegrapple.network.PlayerActionPacket;
import cn.blockforge.zombiegrapple.network.PlayerActionPacket.Action;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public final class GrabManager {

    private static final String COOLDOWN_TAG = "zombiegrapple_grab_cooldown";
    private static final Map<UUID, Grab> GRABS = new HashMap<>();

    private static final int SYNC_INTERVAL = 10;

    private static final int FREEZE_EXTEND_TICKS = 25;

    private GrabManager() {
    }

    private static final class Grab {

        final double drainPerTick;
        final int drainTicks;
        final double pressGain;

        final double lateMultiplier;
        final double playerX;
        final double playerZ;

        final float playerYaw;
        final float playerPitch;

        final ServerLevel level;
        final UUID mobId;
        final int mobEntityId;
        long struggleAnimationStartedAt = -1L;

        final DamageSource source;
        final float incomingDamage;
        double progress;
        long lastComboTick = -GrabPressPacket.INTERVAL_TICKS;
        int syncTimer;

        Grab(Mob mob, DamageSource source, float incomingDamage, int drainTicks, double pressGain,
             double lateMultiplier, double startProgress, double playerX, double playerZ,
             float playerYaw, float playerPitch) {
            this.drainTicks = Math.max(20, drainTicks);
            this.drainPerTick = 1.0D / this.drainTicks;
            this.pressGain = pressGain;
            this.lateMultiplier = lateMultiplier;
            this.progress = startProgress;
            this.playerX = playerX;
            this.playerZ = playerZ;
            this.playerYaw = playerYaw;
            this.playerPitch = playerPitch;
            this.level = (ServerLevel) mob.level();
            this.mobId = mob.getUUID();
            this.mobEntityId = mob.getId();
            this.source = source;
            this.incomingDamage = incomingDamage;
        }
    }

    public static void tryGrab(ServerPlayer player, Mob mob, DamageSource source, float incomingDamage) {
        if (!GrabConfig.enabled()) {
            return;
        }
        if (player.isSpectator() || player.isDeadOrDying() || !player.isAlive()) {
            return;
        }
        if (!mob.isAlive() || mob.level() != player.level()) {
            return;
        }

        if (source != null && source.getDirectEntity() instanceof Projectile) {
            return;
        }
        if (GrabConfig.ignoreCreative() && player.isCreative()) {
            return;
        }
        if (isGrabbed(player)) {
            return;
        }

        for (Grab running : GRABS.values()) {
            if (running.mobId.equals(mob.getUUID())) {
                return;
            }
        }

        if (player.distanceToSqr(mob) > 36.0D) {
            return;
        }
        ResourceLocation typeId = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        if (typeId == null || !GrabConfig.mobs().contains(typeId.toString())) {
            return;
        }
        if (GrabPose.blocksReaction(player)) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (player.getPersistentData().getLong(COOLDOWN_TAG) > now) {
            return;
        }
        if (player.getRandom().nextDouble() >= GrabConfig.chance()) {
            return;
        }
        start(player, mob, source, incomingDamage, typeId);
    }

    private static void start(ServerPlayer player, Mob mob, DamageSource source, float incomingDamage,
                              ResourceLocation typeId) {
        GrabPose.interrupt(player);
        int drainTicks = GrabConfig.struggleDrainTicks(typeId);
        Grab grab = new Grab(mob, source, incomingDamage, drainTicks,
                GrabConfig.strugglePressGain(), GrabConfig.struggleLateMultiplier(),
                GrabConfig.struggleStartProgress(), player.getX(), player.getZ(),
                player.getYRot(), player.getXRot());
        GRABS.put(player.getUUID(), grab);

        // Freeze the mob in place while allowing it to turn toward its victim.
        MobFreezer.faceWhileFrozen(mob, grab.drainTicks + 40, grab.playerX, grab.playerZ);
        player.setDeltaMovement(0.0D, Math.min(player.getDeltaMovement().y, 0.0D), 0.0D);

        syncState(player, grab);
        startStruggleAnimation(player, grab);

        Hints.actionBar(player, Component.translatable("zombiegrapple.grab.start"));
        ServerSounds.play(player, ModSounds.GRAB_START, 1.0F, 0.7F);
    }

    public static boolean isGrabbed(ServerPlayer player) {
        return GRABS.containsKey(player.getUUID());
    }

    private static void startStruggleAnimation(ServerPlayer player, Grab grab) {
        grab.struggleAnimationStartedAt = grab.level.getGameTime();
        PlayerActionPacket.broadcast(player, Action.STRUGGLE);
    }

    /** Starts a newly tracking client at the current point in the struggle animation. */
    public static void syncStruggleTo(ServerPlayer viewer, ServerPlayer player) {
        Grab grab = GRABS.get(player.getUUID());
        if (grab != null && grab.struggleAnimationStartedAt >= 0L && player.serverLevel() == grab.level) {
            int elapsedTicks = (int) Math.min(Integer.MAX_VALUE, grab.level.getGameTime() - grab.struggleAnimationStartedAt);
            PlayerActionPacket.sendTo(viewer, player, Action.STRUGGLE, elapsedTicks);
        }
    }

    public static boolean guardsOtherDamage(ServerPlayer player) {
        return GRABS.containsKey(player.getUUID()) && GrabConfig.grabInvulnerable();
    }

    public static void serverTick(ServerPlayer player) {
        Grab grab = GRABS.get(player.getUUID());
        if (grab == null) {
            return;
        }
        if (player.isDeadOrDying() || player.isSpectator() || !player.isAlive()) {
            abort(player, true);
            return;
        }

        GrabPose.interrupt(player);

        Mob mob = findMob(grab);
        if (mob == null) {
            escaped(player, grab);
            return;
        }

        grab.progress -= grab.drainPerTick * FightMath.drainFactor(grab.progress, grab.lateMultiplier);
        if (grab.progress <= 0.0D) {
            fail(player, grab);
            return;
        }

        holdPlayer(player, grab);

        MobFreezer.freeze(mob, FREEZE_EXTEND_TICKS);
        if (++grab.syncTimer >= SYNC_INTERVAL) {
            grab.syncTimer = 0;
            syncState(player, grab);
        }
    }

    public static void onCombo(ServerPlayer player) {
        Grab grab = GRABS.get(player.getUUID());
        if (grab == null) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        if (now - grab.lastComboTick < GrabPressPacket.INTERVAL_TICKS) {
            return;
        }
        grab.lastComboTick = now;
        grab.progress = Math.min(1.0D, grab.progress + grab.pressGain);
        if (grab.progress >= 1.0D) {
            succeed(player, grab);
        } else {
            syncState(player, grab);
        }
    }

    private static void succeed(ServerPlayer player, Grab grab) {
        end(player, grab, true);
        setCooldown(player);

        float charged = CounterAttack.charge(player, grab.incomingDamage);
        Hints.actionBar(player, CounterAttack.chargedOrPlain("zombiegrapple.grab.success", charged));
        ServerSounds.play(player, ModSounds.GRAB_SUCCESS, 0.8F, 1.4F);
        syncEnd(player, GrabSyncPacket.RESULT_SUCCESS);
        PlayerActionPacket.broadcast(player, Action.BREAK_FREE);
    }

    private static void fail(ServerPlayer player, Grab grab) {
        end(player, grab, false);
        setCooldown(player);
        applyFailEffect(player);
        PlayerActionPacket.broadcast(player, Action.STOP);

        float extra = (float) GrabConfig.failExtraDamage();
        if (extra > 0.0F && grab.source != null) {
            player.hurt(grab.source, extra);
        }
        Hints.actionBar(player, Component.translatable("zombiegrapple.grab.fail"));
        ServerSounds.play(player, ModSounds.GRAB_FAIL, 0.45F, 1.7F);
        syncEnd(player, GrabSyncPacket.RESULT_FAIL);
    }

    private static void escaped(ServerPlayer player, Grab grab) {
        end(player, grab, false);
        setCooldown(player);
        Hints.actionBar(player, Component.translatable("zombiegrapple.grab.escaped"));
        ServerSounds.play(player, ModSounds.GRAB_SUCCESS, 0.8F, 1.2F);
        syncEnd(player, GrabSyncPacket.RESULT_NONE);
        PlayerActionPacket.broadcast(player, Action.STOP);
    }

    public static void abort(ServerPlayer player, boolean notifyClient) {
        Grab grab = GRABS.remove(player.getUUID());
        if (grab == null) {
            return;
        }
        releaseMob(grab);
        if (notifyClient) {
            try {
                syncEnd(player, GrabSyncPacket.RESULT_NONE);
                PlayerActionPacket.broadcast(player, Action.STOP);
            } catch (Exception ignored) {
            }
        }
    }

    private static void end(ServerPlayer player, Grab grab, boolean freezeMob) {
        GRABS.remove(player.getUUID());
        Mob mob = findMob(grab);
        if (mob != null) {
            int ticks = GrabConfig.successFreezeTicks();
            if (freezeMob && ticks > 0) {
                MobFreezer.refreeze(mob, ticks);
            } else {
                MobFreezer.release(mob);
                mob.getNavigation().stop();
            }
        }
    }

    private static void holdPlayer(ServerPlayer player, Grab grab) {
        Vec3 delta = player.getDeltaMovement();
        if (delta.x != 0.0D || delta.z != 0.0D) {
            player.setDeltaMovement(0.0D, delta.y, 0.0D);
        }
        double dx = player.getX() - grab.playerX;
        double dz = player.getZ() - grab.playerZ;
        boolean walked = dx * dx + dz * dz > 0.04D;
        boolean turned = Math.abs(player.getYRot() - grab.playerYaw) > 1.0F
                || Math.abs(player.getXRot() - grab.playerPitch) > 1.0F;
        if (walked || turned) {
            player.connection.teleport(grab.playerX, player.getY(), grab.playerZ,
                    grab.playerYaw, grab.playerPitch);
        }
    }

    private static void releaseMob(Grab grab) {
        Mob mob = findMob(grab);
        if (mob == null) {
            return;
        }
        MobFreezer.release(mob);
        mob.getNavigation().stop();
    }

    private static Mob findMob(Grab grab) {
        if (grab.level.getEntity(grab.mobId) instanceof Mob mob && mob.isAlive() && !mob.isRemoved()) {
            return mob;
        }
        return null;
    }

    private static void applyFailEffect(ServerPlayer player) {
        double overall = GrabConfig.failEffectChance();
        if (overall <= 0.0D) {
            return;
        }
        if (overall < 1.0D && player.getRandom().nextDouble() >= overall) {
            return;
        }
        EffectApplier.apply(player, GrabConfig.failEffects());
    }

    private static void setCooldown(ServerPlayer player) {
        int ticks = GrabConfig.cooldownTicks();
        if (ticks <= 0) {
            return;
        }
        player.getPersistentData().putLong(COOLDOWN_TAG, player.serverLevel().getGameTime() + ticks);
    }

    private static void syncState(ServerPlayer player, Grab grab) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                GrabSyncPacket.start((float) grab.progress, grab.drainTicks, (float) grab.pressGain,
                        (float) grab.lateMultiplier, grab.mobEntityId));
    }

    private static void syncEnd(ServerPlayer player, int result) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), GrabSyncPacket.end(result));
    }
}
