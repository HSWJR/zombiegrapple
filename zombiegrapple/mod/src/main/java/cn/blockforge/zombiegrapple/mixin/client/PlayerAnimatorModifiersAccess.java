package cn.blockforge.zombiegrapple.mixin.client;

import java.util.List;

import dev.kosmx.playerAnim.api.layered.modifier.AbstractModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "dev.kosmx.playerAnim.api.layered.ModifierLayer", remap = false)
public interface PlayerAnimatorModifiersAccess {
    @Accessor("modifiers")
    List<AbstractModifier> zombiegrapple$getModifiers();
}
