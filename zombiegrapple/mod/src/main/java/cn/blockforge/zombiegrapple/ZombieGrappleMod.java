package cn.blockforge.zombiegrapple;

import cn.blockforge.zombiegrapple.network.ModNetwork;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ZombieGrappleMod.MOD_ID)
public final class ZombieGrappleMod {

    public static final String MOD_ID = "zombiegrapple";

    public ZombieGrappleMod() {
        // The common config is stored in config/zombiegrapple-common.toml.
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, GrabConfig.SPEC);
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModSounds.SOUNDS.register(modBus);
        ModNetwork.init();
    }
}
