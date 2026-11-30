package cn.blockforge.zombiegrapple.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import cn.blockforge.zombiegrapple.network.GrabFacingPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Mob;

/** Synchronizes body yaw for frozen mobs that vanilla only turns at the head. */
public final class ClientGrabFacing {
    private static final Map<Integer, Turn> TURNS = new HashMap<>();
    private static ClientLevel currentLevel;

    private ClientGrabFacing() {
    }

    private static final class Turn {
        final Mob mob;
        final float target;
        float body;
        float head;

        Turn(Mob mob, float target) {
            this.mob = mob;
            this.target = target;
            this.body = mob.yBodyRot;
            this.head = mob.getYHeadRot();
        }

        void tick() {
            mob.yBodyRotO = body;
            mob.yHeadRotO = head;
            body = GrabFacingPacket.turnToward(body, target);
            head = GrabFacingPacket.turnToward(head, target);
            mob.yBodyRot = body;
            mob.setYHeadRot(head);
        }
    }

    public static void apply(GrabFacingPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        useLevel(level);
        if (level == null || !(level.getEntity(packet.entityId()) instanceof Mob mob)
                || !mob.getUUID().equals(packet.mobId())) {
            return;
        }
        if (Float.isFinite(packet.targetYaw())) {
            TURNS.put(packet.entityId(), new Turn(mob, packet.targetYaw()));
        } else {
            TURNS.remove(packet.entityId());
        }
    }

    static void tick(ClientLevel level) {
        useLevel(level);
        if (level == null) {
            return;
        }
        Iterator<Map.Entry<Integer, Turn>> iterator = TURNS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, Turn> entry = iterator.next();
            Turn turn = entry.getValue();
            if (!turn.mob.isAlive() || level.getEntity(entry.getKey()) != turn.mob) {
                iterator.remove();
            } else {
                turn.tick();
            }
        }
    }

    private static void useLevel(ClientLevel level) {
        if (currentLevel != level) {
            TURNS.clear();
            currentLevel = level;
        }
    }
}
