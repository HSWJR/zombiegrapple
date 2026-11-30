package cn.blockforge.zombiegrapple.server;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import cn.blockforge.zombiegrapple.GrabConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** Charges the next successful melee hit after an escape. */
public final class CounterAttack {

    private static final Map<UUID, Charge> CHARGES = new HashMap<>();

    private CounterAttack() {
    }

    private record Charge(float amount, long expireTick) {
    }

    /** Charges the next successful melee hit after an escape. */
    public static float charge(ServerPlayer player, float incomingDamage) {
        if (player == null) {
            return 0.0F;
        }
        double multiplier = GrabConfig.counterMultiplier();
        if (multiplier <= 0.0D) {
            CHARGES.remove(player.getUUID());
            return 0.0F;
        }

        double amount = Math.max(0.0D, incomingDamage) * multiplier;
        amount = Math.max(amount, GrabConfig.counterMinDamage());
        amount = Math.min(1000.0D, amount);
        if (amount <= 0.0D) {
            return 0.0F;
        }
        long expire = player.serverLevel().getGameTime() + GrabConfig.counterHoldTicks();
        CHARGES.put(player.getUUID(), new Charge((float) amount, expire));
        return (float) amount;
    }

    public static void applyTo(LivingHurtEvent event, ServerPlayer attacker) {
        Charge charge = CHARGES.get(attacker.getUUID());
        if (charge == null) {
            return;
        }

        if (attacker.serverLevel().getGameTime() > charge.expireTick()) {
            CHARGES.remove(attacker.getUUID());
            return;
        }
        LivingEntity target = event.getEntity();

        if (target instanceof Player || event.getSource().getDirectEntity() != attacker) {
            return;
        }
        CHARGES.remove(attacker.getUUID());
        event.setAmount(event.getAmount() + charge.amount());
        Hints.actionBar(attacker, hitMessage(charge.amount()));
    }

    public static void clear(ServerPlayer player) {
        if (player != null) {
            CHARGES.remove(player.getUUID());
        }
    }

    public static Component chargedOrPlain(String key, float amount) {
        if (amount > 0.0F) {
            return Component.translatable(key + ".charged", formatDamage(amount));
        }
        return Component.translatable(key);
    }

    public static Component hitMessage(float amount) {
        return Component.translatable("zombiegrapple.counter.hit", formatDamage(amount));
    }

    public static String formatDamage(float amount) {
        float rounded = Math.round(amount * 10.0F) / 10.0F;
        if (Math.abs(rounded - Math.round(rounded)) < 0.05F) {
            return Integer.toString(Math.round(rounded));
        }
        return String.format(Locale.ROOT, "%.1f", rounded);
    }
}
