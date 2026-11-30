package cn.blockforge.zombiegrapple.client;

import cn.blockforge.zombiegrapple.ZombieGrappleMod;
import cn.blockforge.zombiegrapple.network.PlayerActionPacket;
import cn.blockforge.zombiegrapple.network.PlayerActionPacket.Action;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.impl.IAnimatedPlayer;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

public final class PlayerActionAnimations {
    private static final ResourceLocation ACTION_LAYER_ID = id("player_actions");

    private PlayerActionAnimations() {
    }

    static void registerLayer() {
        PlayerAnimationAccess.REGISTER_ANIMATION_EVENT.register((player, stack) -> {
            ActionLayer layer = new ActionLayer(player);
            stack.addAnimLayer(Integer.MAX_VALUE, layer);
            if (stack instanceof PriorityStack priorityStack) {
                layer.stack = priorityStack;
                priorityStack.zombiegrapple$setActionLayer(layer);
            }
            PlayerAnimationAccess.getPlayerAssociatedData(player).set(ACTION_LAYER_ID, layer);
        });
    }

    public static void apply(PlayerActionPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(packet.entityId()) instanceof AbstractClientPlayer player)
                || !player.getUUID().equals(packet.playerId())) {
            return;
        }
        ActionLayer layer = layerOf(player);
        if (layer == null) {
            return;
        }
        switch (packet.action()) {
            case STOP -> layer.stopPendingAction();
            case STRUGGLE, BREAK_FREE -> layer.play(packet.action(), animation(packet));
        }
    }

    static boolean hasActiveAction(AbstractClientPlayer player) {
        ActionLayer layer = layerOf(player);
        return layer != null && layer.isActive();
    }

    static boolean applyStandingRotation(AbstractClientPlayer player, PoseStack pose, float yaw, float tickDelta) {
        ActionLayer layer = layerOf(player);
        if (layer == null || !layer.isActive()) {
            return false;
        }
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        // Apply the custom pose without vanilla swim or glide rotations.
        ((IAnimatedPlayer) player).playerAnimator_getAnimation().setTickDelta(tickDelta);
        Vec3f pos = layer.get3DTransform("body", TransformType.POSITION, tickDelta, Vec3f.ZERO);
        Vec3f rot = layer.get3DTransform("body", TransformType.ROTATION, tickDelta, Vec3f.ZERO);
        pose.translate(pos.getX(), pos.getY() + 0.7D, pos.getZ());
        pose.mulPose(Axis.ZP.rotation(rot.getZ()));
        pose.mulPose(Axis.YP.rotation(rot.getY()));
        pose.mulPose(Axis.XP.rotation(rot.getX()));
        pose.translate(0.0D, -0.7D, 0.0D);
        return true;
    }

    private static ActionLayer layerOf(AbstractClientPlayer player) {
        return PlayerAnimationAccess.getPlayerAssociatedData(player).get(ACTION_LAYER_ID) instanceof ActionLayer layer
                ? layer : null;
    }

    private static KeyframeAnimationPlayer animation(PlayerActionPacket packet) {
        KeyframeAnimation clip = PlayerAnimationRegistry.getAnimation(id(packet.action().animation));
        return clip == null ? null : new KeyframeAnimationPlayer(clip, Math.max(0, packet.elapsedTicks()));
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(ZombieGrappleMod.MOD_ID, path);
    }

    public interface PriorityStack {
        void zombiegrapple$setActionLayer(IAnimation layer);
        void zombiegrapple$interruptOtherLayers(int depth);
    }

    private static final class ActionLayer implements IAnimation {
        private final AbstractClientPlayer player;
        private final FirstPersonConfiguration firstPerson = new FirstPersonConfiguration(true, true, true, true);
        private PriorityStack stack;
        private Action action;
        private KeyframeAnimationPlayer clip;

        ActionLayer(AbstractClientPlayer player) {
            this.player = player;
        }

        void stopPendingAction() {
            if (action == Action.STRUGGLE) {
                play(null, null);
            }
        }

        void play(Action nextAction, KeyframeAnimationPlayer next) {
            if (clip != null) {
                clip.stop();
            }
            action = nextAction;
            clip = next;
            if (stack != null && isActive()) {
                stack.zombiegrapple$interruptOtherLayers(12);
            }
        }

        @Override
        public boolean isActive() {
            return player.isAlive() && !player.isRemoved() && !player.isSpectator()
                    && clip != null && clip.isActive();
        }

        @Override
        public void tick() {
            if (clip != null) {
                clip.tick();
            }
        }

        @Override
        public void setupAnim(float tickDelta) {
            if (clip != null) {
                clip.setupAnim(tickDelta);
            }
        }

        @Override
        public Vec3f get3DTransform(String part, TransformType type, float tickDelta, Vec3f vanillaPose) {
            Vec3f standingPose = switch (type) {
                case ROTATION, BEND -> Vec3f.ZERO;
                case POSITION -> switch (part) {
                    case "body", "head", "torso" -> Vec3f.ZERO;
                    case "leftArm" -> new Vec3f(5.0F, armHeight(), 0.0F);
                    case "rightArm" -> new Vec3f(-5.0F, armHeight(), 0.0F);
                    case "leftLeg" -> new Vec3f(1.9F, 12.0F, 0.1F);
                    case "rightLeg" -> new Vec3f(-1.9F, 12.0F, 0.1F);
                    default -> vanillaPose;
                };
                default -> vanillaPose;
            };
            return clip == null ? standingPose : clip.get3DTransform(part, type, tickDelta, standingPose);
        }

        private float armHeight() {
            return "slim".equals(player.getModelName()) ? 2.5F : 2.0F;
        }

        @Override
        public FirstPersonMode getFirstPersonMode(float tickDelta) {
            return FirstPersonMode.THIRD_PERSON_MODEL;
        }

        @Override
        public FirstPersonConfiguration getFirstPersonConfiguration(float tickDelta) {
            return firstPerson;
        }
    }
}
