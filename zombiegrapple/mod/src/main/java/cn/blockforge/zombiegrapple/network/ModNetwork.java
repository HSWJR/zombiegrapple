package cn.blockforge.zombiegrapple.network;

import cn.blockforge.zombiegrapple.ZombieGrappleMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** Registers grapple input, state, and animation packets. */
public final class ModNetwork {

    private static final String PROTOCOL = "12";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ZombieGrappleMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals);

    private static int nextId;

    private ModNetwork() {
    }

    public static void init() {
        CHANNEL.registerMessage(nextId++, GrabSyncPacket.class,
                GrabSyncPacket::encode, GrabSyncPacket::decode, GrabSyncPacket::handle);
        CHANNEL.registerMessage(nextId++, GrabPressPacket.class,
                GrabPressPacket::encode, GrabPressPacket::decode, GrabPressPacket::handle);
        CHANNEL.messageBuilder(PlayerActionPacket.class, nextId++, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PlayerActionPacket::encode).decoder(PlayerActionPacket::decode)
                .consumerNetworkThread(PlayerActionPacket::handle).add();
        CHANNEL.messageBuilder(GrabFacingPacket.class, nextId++, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(GrabFacingPacket::encode).decoder(GrabFacingPacket::decode)
                .consumerNetworkThread(GrabFacingPacket::handle).add();
    }
}
