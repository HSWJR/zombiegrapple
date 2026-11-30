package cn.blockforge.zombiegrapple;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;

public final class GrabPose {
    private static final String TACZ_SERVER = "com.tacz.guns.api.entity.IGunOperator";
    private static final String TACZ_CLIENT = "com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator";

    private GrabPose() {
    }

    public static boolean blocksReaction(Player player) {
        if (player.getPose() == Pose.SWIMMING || player.getForcedPose() == Pose.SWIMMING
                || player.isSwimming()) {
            return true;
        }

        // The crawl pose can lag a tick behind entering low clearance.
        AABB crouchingBox = player.getDimensions(Pose.CROUCHING).makeBoundingBox(player.position())
                .deflate(1.0E-7D);
        return player.level().getBlockCollisions(player, crouchingBox).iterator().hasNext();
    }

    public static void interrupt(Player player) {
        if (player.isUsingItem()) {
            player.stopUsingItem();
        }
        player.swinging = false;
        player.swingTime = 0;
        player.attackAnim = 0.0F;
        player.oAttackAnim = 0.0F;
        player.setShiftKeyDown(false);
        player.setSprinting(false);
        player.setSwimming(false);
        if (player.isFallFlying()) {
            player.stopFallFlying();
        }
        if (player.isPassenger()) {
            player.stopRiding();
        }
        if (player.isSleeping()) {
            player.stopSleeping();
        }
        if (player.getForcedPose() != Pose.SWIMMING && player.getPose() != Pose.SWIMMING) {
            return;
        }

        if (ModList.get().isLoaded("tacz")) {
            if (player.level().isClientSide) {
                // Retry while grabbed because older TaCZ clients may still be on a crawl cooldown.
                if (ClientHooks.IS_CRAWLING.test(player)) {
                    ClientHooks.EXIT.accept(player);
                }
            } else {
                ServerHooks.EXIT.accept(player);
            }
        }
        if (player.getForcedPose() == Pose.SWIMMING) {
            player.setForcedPose(null);
        }
        if (player.getPose() == Pose.SWIMMING && player.level().noCollision(player,
                player.getDimensions(Pose.STANDING).makeBoundingBox(player.position()).deflate(1.0E-7D))) {
            player.setPose(Pose.STANDING);
        }
    }

    private static Method lookup(String owner, String name, Class<?>... types) {
        try {
            return Class.forName(owner, false, GrabPose.class.getClassLoader()).getMethod(name, types);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static Object call(Method method, Player player, Object... args) {
        if (method == null || !method.getDeclaringClass().isInstance(player)) {
            return null;
        }
        try {
            return method.invoke(player, args);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static final class ClientHooks {
        private static final Method IS_CRAWL = lookup(TACZ_CLIENT, "isCrawl");
        private static final Method CRAWL = lookup(TACZ_CLIENT, "crawl", boolean.class);
        private static final java.util.function.Predicate<Player> IS_CRAWLING =
                player -> Boolean.TRUE.equals(call(IS_CRAWL, player));
        private static final java.util.function.Consumer<Player> EXIT = player -> call(CRAWL, player, false);
    }

    private static final class ServerHooks {
        private static final Method CRAWL = lookup(TACZ_SERVER, "crawl", boolean.class);
        private static final java.util.function.Consumer<Player> EXIT = player -> call(CRAWL, player, false);
    }
}
