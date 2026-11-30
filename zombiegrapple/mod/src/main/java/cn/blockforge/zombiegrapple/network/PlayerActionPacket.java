package cn.blockforge.zombiegrapple.network;

import java.util.UUID;
import java.util.function.Supplier;

import cn.blockforge.zombiegrapple.client.ClientPlayerActions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

public record PlayerActionPacket(int entityId, UUID playerId, Action action, int elapsedTicks) {

    public enum Action {
        STOP(""),
        STRUGGLE("struggle"),
        BREAK_FREE("break_free");

        public final String animation;

        Action(String animation) {
            this.animation = animation;
        }
    }

    public static void broadcast(ServerPlayer player, Action action) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new PlayerActionPacket(player.getId(), player.getUUID(), action, 0));
    }

    public static void sendTo(ServerPlayer viewer, ServerPlayer player, Action action, int elapsedTicks) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer),
                new PlayerActionPacket(player.getId(), player.getUUID(), action, elapsedTicks));
    }

    public static void encode(PlayerActionPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeUUID(msg.playerId);
        buf.writeEnum(msg.action);
        buf.writeVarInt(msg.elapsedTicks);
    }

    public static PlayerActionPacket decode(FriendlyByteBuf buf) {
        return new PlayerActionPacket(buf.readVarInt(), buf.readUUID(), buf.readEnum(Action.class), buf.readVarInt());
    }

    public static void handle(PlayerActionPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPlayerActions.apply(msg)));
        ctx.setPacketHandled(true);
    }
}
