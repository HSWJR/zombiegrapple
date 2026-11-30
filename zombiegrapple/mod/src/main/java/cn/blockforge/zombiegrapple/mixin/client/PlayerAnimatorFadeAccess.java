package cn.blockforge.zombiegrapple.mixin.client;

import dev.kosmx.playerAnim.api.layered.IAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier", remap = false)
public interface PlayerAnimatorFadeAccess {
    @Accessor("beginAnimation")
    IAnimation zombiegrapple$getBeginAnimation();
}
