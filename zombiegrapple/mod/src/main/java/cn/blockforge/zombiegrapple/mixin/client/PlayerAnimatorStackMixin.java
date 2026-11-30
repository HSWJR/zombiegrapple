package cn.blockforge.zombiegrapple.mixin.client;

import java.util.ArrayList;
import java.util.List;

import cn.blockforge.zombiegrapple.client.PlayerActionAnimations.PriorityStack;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.AnimationContainer;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractModifier;
import dev.kosmx.playerAnim.core.util.Pair;
import dev.kosmx.playerAnim.core.util.Vec3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.kosmx.playerAnim.api.layered.AnimationStack", remap = false)
abstract class PlayerAnimatorStackMixin implements PriorityStack {
    @Shadow @Final
    private ArrayList<Pair<Integer, IAnimation>> layers;

    @Unique
    private IAnimation zombiegrapple$actionLayer;

    @Override
    public void zombiegrapple$setActionLayer(IAnimation layer) {
        zombiegrapple$actionLayer = layer;
    }

    @Override
    public void zombiegrapple$interruptOtherLayers(int depth) {
        if (depth <= 0) {
            return;
        }
        for (Pair<Integer, IAnimation> entry : List.copyOf(layers)) {
            if (entry.getRight() != zombiegrapple$actionLayer) {
                zombiegrapple$interrupt(entry.getRight(), depth - 1);
            }
        }
    }

    @Unique
    private static void zombiegrapple$interrupt(IAnimation animation, int depth) {
        if (animation == null || depth <= 0) {
            return;
        }
        if (animation instanceof KeyframeAnimationPlayer clip) {
            if (clip.isActive()) {
                clip.stop();
            }
        } else if (animation instanceof ModifierLayer<?> layer) {
            zombiegrapple$interrupt(layer.getAnimation(), depth - 1);
            if (layer instanceof PlayerAnimatorModifiersAccess access) {
                List<AbstractModifier> modifiers = access.zombiegrapple$getModifiers();
                for (int i = modifiers.size() - 1; i >= 0; i--) {
                    if (modifiers.get(i) instanceof PlayerAnimatorFadeAccess fade) {
                        zombiegrapple$interrupt(fade.zombiegrapple$getBeginAnimation(), depth - 1);
                        layer.removeModifier(i);
                    }
                }
            }
        } else if (animation instanceof PriorityStack stack) {
            stack.zombiegrapple$interruptOtherLayers(depth - 1);
        } else if (animation instanceof AnimationContainer<?> container) {
            zombiegrapple$interrupt(container.getAnim(), depth - 1);
        }
    }

    @Unique
    private boolean zombiegrapple$hasActiveAction() {
        return zombiegrapple$actionLayer != null && zombiegrapple$actionLayer.isActive();
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void zombiegrapple$tickActionOnly(CallbackInfo ci) {
        if (zombiegrapple$hasActiveAction()) {
            zombiegrapple$interruptOtherLayers(12);
            zombiegrapple$actionLayer.tick();
            ci.cancel();
        }
    }

    @Inject(method = "setupAnim", at = @At("HEAD"), cancellable = true)
    private void zombiegrapple$prepareActionOnly(float tickDelta, CallbackInfo ci) {
        if (zombiegrapple$hasActiveAction()) {
            zombiegrapple$actionLayer.setupAnim(tickDelta);
            ci.cancel();
        }
    }

    @Inject(method = "get3DTransform", at = @At("HEAD"), cancellable = true)
    private void zombiegrapple$selectActionPose(String part, TransformType type, float tickDelta, Vec3f basePose,
                                                CallbackInfoReturnable<Vec3f> cir) {
        if (zombiegrapple$hasActiveAction()) {
            cir.setReturnValue(zombiegrapple$actionLayer.get3DTransform(part, type, tickDelta, basePose));
        }
    }

    @Inject(method = "getFirstPersonMode", at = @At("HEAD"), cancellable = true)
    private void zombiegrapple$selectFirstPersonMode(float tickDelta, CallbackInfoReturnable<FirstPersonMode> cir) {
        if (zombiegrapple$hasActiveAction()) {
            cir.setReturnValue(zombiegrapple$actionLayer.getFirstPersonMode(tickDelta));
        }
    }

    @Inject(method = "getFirstPersonConfiguration", at = @At("HEAD"), cancellable = true)
    private void zombiegrapple$selectFirstPersonConfiguration(float tickDelta,
            CallbackInfoReturnable<FirstPersonConfiguration> cir) {
        if (zombiegrapple$hasActiveAction()) {
            cir.setReturnValue(zombiegrapple$actionLayer.getFirstPersonConfiguration(tickDelta));
        }
    }
}
