package cn.blockforge.zombiegrapple;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ZombieGrappleMod.MOD_ID);

    public static final RegistryObject<SoundEvent> GRAB_START = register("grab_start");

    public static final RegistryObject<SoundEvent> GRAB_PRESS = register("grab_press");

    public static final RegistryObject<SoundEvent> GRAB_SUCCESS = register("grab_success");

    public static final RegistryObject<SoundEvent> GRAB_FAIL = register("grab_fail");

    public static final RegistryObject<SoundEvent> SLOWMO = register("slowmo");

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                new ResourceLocation(ZombieGrappleMod.MOD_ID, name)));
    }
}
