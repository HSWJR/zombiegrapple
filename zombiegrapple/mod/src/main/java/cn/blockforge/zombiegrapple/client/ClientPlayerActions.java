package cn.blockforge.zombiegrapple.client;

import cn.blockforge.zombiegrapple.ZombieGrappleMod;
import cn.blockforge.zombiegrapple.network.PlayerActionPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = ZombieGrappleMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientPlayerActions {
    private ClientPlayerActions() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("playeranimator")) {
            event.enqueueWork(PlayerActionAnimations::registerLayer);
        }
    }

    public static void apply(PlayerActionPacket packet) {
        if (ModList.get().isLoaded("playeranimator")) {
            PlayerActionAnimations.apply(packet);
        }
    }

    public static boolean hasActiveAction(AbstractClientPlayer player) {
        return ModList.get().isLoaded("playeranimator") && PlayerActionAnimations.hasActiveAction(player);
    }

    public static boolean applyStandingRotation(AbstractClientPlayer player, PoseStack pose, float yaw, float tickDelta) {
        return ModList.get().isLoaded("playeranimator")
                && PlayerActionAnimations.applyStandingRotation(player, pose, yaw, tickDelta);
    }
}
