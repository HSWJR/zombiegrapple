package cn.blockforge.zombiegrapple.mixin.client;

import cn.blockforge.zombiegrapple.client.ClientPlayerActions;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.phys.Vec3;

@Mixin(PlayerRenderer.class)
abstract class PlayerRendererPoseMixin {
    // Match the official names in development and the SRG names in a Forge installation.
    @Inject(method = {
            "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V",
            "m_7523_(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V"
    }, at = @At("HEAD"), cancellable = true, remap = false)
    private void zombiegrapple$skipVanillaRotations(AbstractClientPlayer player, PoseStack pose, float age,
                                                   float yaw, float tickDelta, CallbackInfo ci) {
        if (ClientPlayerActions.applyStandingRotation(player, pose, yaw, tickDelta)) {
            ci.cancel();
        }
    }

    @Inject(method = {
            "getRenderOffset(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;",
            "m_7860_(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;"
    }, at = @At("HEAD"), cancellable = true, remap = false)
    private void zombiegrapple$skipCrouchOffset(AbstractClientPlayer player, float tickDelta,
                                               CallbackInfoReturnable<Vec3> cir) {
        if (ClientPlayerActions.hasActiveAction(player)) {
            cir.setReturnValue(Vec3.ZERO);
        }
    }
}
