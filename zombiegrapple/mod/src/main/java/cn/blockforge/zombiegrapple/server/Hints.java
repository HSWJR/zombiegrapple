package cn.blockforge.zombiegrapple.server;

import cn.blockforge.zombiegrapple.GrabConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class Hints {

    private Hints() {
    }

    public static void actionBar(ServerPlayer player, Component message) {
        if (player == null || message == null || !GrabConfig.showHints()) {
            return;
        }
        player.displayClientMessage(message, true);
    }
}
