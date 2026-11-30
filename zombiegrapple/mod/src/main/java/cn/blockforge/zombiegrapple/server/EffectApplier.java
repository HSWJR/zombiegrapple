package cn.blockforge.zombiegrapple.server;

import java.util.List;

import cn.blockforge.zombiegrapple.GrabConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.registries.ForgeRegistries;

/** Rolls each configured failure effect without shortening or downgrading active effects. */
public final class EffectApplier {

    private EffectApplier() {
    }

    public static void apply(ServerPlayer player, List<GrabConfig.EffectEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return;
        }
        RandomSource random = player.getRandom();
        for (GrabConfig.EffectEntry entry : entries) {
            if (entry.chance() <= 0.0D) {
                continue;
            }
            if (entry.chance() < 1.0D && random.nextDouble() >= entry.chance()) {
                continue;
            }
            MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(entry.id());
            if (effect == null) {
                continue;
            }
            MobEffectInstance current = player.getEffect(effect);
            if (current == null) {
                player.addEffect(new MobEffectInstance(effect, entry.ticks(), entry.amplifier(),
                        false, true, true));
                continue;
            }
            int amplifier = Math.max(current.getAmplifier(), entry.amplifier());
            // Do not replace an infinite effect with a finite duration.
            int duration = current.isInfiniteDuration()
                    ? MobEffectInstance.INFINITE_DURATION
                    : Math.max(current.getDuration(), entry.ticks());
            player.addEffect(new MobEffectInstance(effect, duration, amplifier,
                    current.isAmbient(), current.isVisible(), current.showIcon()));
        }
    }
}
