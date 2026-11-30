package cn.blockforge.zombiegrapple.server;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.registries.RegistryObject;

public final class ServerSounds {

    private ServerSounds() {
    }

    public static void play(ServerPlayer player, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        SoundEvent event = sound.get();
        if (event == null) {
            return;
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                event, SoundSource.PLAYERS, volume, pitch);
    }
}
