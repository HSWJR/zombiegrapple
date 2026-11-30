package cn.blockforge.zombiegrapple.network;

import java.util.function.Supplier;

import cn.blockforge.zombiegrapple.server.GrabManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record GrabPressPacket() {

    public static final int INTERVAL_TICKS = 2;

    public static void encode(GrabPressPacket msg, FriendlyByteBuf buf) {
    }

    public static GrabPressPacket decode(FriendlyByteBuf buf) {
        return new GrabPressPacket();
    }

    public static void handle(GrabPressPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                GrabManager.onCombo(player);
            }
        });
        ctx.setPacketHandled(true);
    }
}
