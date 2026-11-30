package cn.blockforge.zombiegrapple.network;

import java.util.UUID;
import java.util.function.Supplier;

import cn.blockforge.zombiegrapple.client.ClientGrabFacing;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

public record GrabFacingPacket(int entityId, UUID mobId, float targetYaw) {
    private static final float DEGREES_PER_TICK = 20.0F;

    public static float turnToward(float current, float target) {
        return Mth.approachDegrees(current, target, DEGREES_PER_TICK);
    }

    public static void broadcast(Mob mob, float targetYaw) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> mob),
                new GrabFacingPacket(mob.getId(), mob.getUUID(), targetYaw));
    }

    public static void sendTo(ServerPlayer viewer, Mob mob, float targetYaw) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer),
                new GrabFacingPacket(mob.getId(), mob.getUUID(), targetYaw));
    }

    public static void stop(Mob mob) {
        broadcast(mob, Float.NaN);
    }

    public static void encode(GrabFacingPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.entityId);
        buffer.writeUUID(packet.mobId);
        buffer.writeFloat(packet.targetYaw);
    }

    public static GrabFacingPacket decode(FriendlyByteBuf buffer) {
        return new GrabFacingPacket(buffer.readVarInt(), buffer.readUUID(), buffer.readFloat());
    }

    public static void handle(GrabFacingPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientGrabFacing.apply(packet)));
        context.setPacketHandled(true);
    }
}
