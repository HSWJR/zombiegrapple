package cn.blockforge.zombiegrapple.network;

import java.util.function.Supplier;

import cn.blockforge.zombiegrapple.client.ClientGrabState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Synchronizes authoritative grapple state with the client. */
public class GrabSyncPacket {

    public static final int RESULT_NONE = 0;

    public static final int RESULT_SUCCESS = 1;

    public static final int RESULT_FAIL = 2;

    public final boolean active;

    public final float progress;

    public final int drainTicks;

    public final float pressGain;

    public final float lateMultiplier;

    public final int result;
    public final int mobEntityId;

    public GrabSyncPacket(boolean active, float progress, int drainTicks, float pressGain,
                          float lateMultiplier, int result, int mobEntityId) {
        this.active = active;
        this.progress = progress;
        this.drainTicks = drainTicks;
        this.pressGain = pressGain;
        this.lateMultiplier = lateMultiplier;
        this.result = result;
        this.mobEntityId = mobEntityId;
    }

    public static GrabSyncPacket start(float progress, int drainTicks, float pressGain,
                                       float lateMultiplier, int mobEntityId) {
        return new GrabSyncPacket(true, progress, drainTicks, pressGain, lateMultiplier, RESULT_NONE, mobEntityId);
    }

    public static GrabSyncPacket end(int result) {
        return new GrabSyncPacket(false, 0.0F, 0, 0.0F, 0.0F, result, -1);
    }

    public static void encode(GrabSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.active);
        buf.writeFloat(msg.progress);
        buf.writeVarInt(msg.drainTicks);
        buf.writeFloat(msg.pressGain);
        buf.writeFloat(msg.lateMultiplier);
        buf.writeByte(msg.result);
        if (msg.active) {
            buf.writeVarInt(msg.mobEntityId);
        }
    }

    public static GrabSyncPacket decode(FriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        return new GrabSyncPacket(active, buf.readFloat(), buf.readVarInt(),
                buf.readFloat(), buf.readFloat(), buf.readByte(), active ? buf.readVarInt() : -1);
    }

    public static void handle(GrabSyncPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientGrabState.apply(msg)));
        ctx.setPacketHandled(true);
    }
}
