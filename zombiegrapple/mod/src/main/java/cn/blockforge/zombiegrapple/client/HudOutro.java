package cn.blockforge.zombiegrapple.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.mojang.math.Axis;

import cn.blockforge.zombiegrapple.GrabConfig;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class HudOutro {

    private static final long FAIL_MS = 620L;

    private static final float GRAVITY = 0.0009F;

    private static final List<Shard> SHARDS = new ArrayList<>();
    private static final Random RANDOM = new Random();

    private static long startMs = -1L;

    private HudOutro() {
    }

    private record Shard(float bx, float by, float vx, float vy,
                         float w, float h, int rgb, float spin, float rot0) {
    }

    public static void playFailure() {
        Minecraft mc = Minecraft.getInstance();
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        float scale = HudTheme.scale(width, height);

        float drift = HudTheme.drift(width, height) * GrabConfig.hudDrift();
        float size = HudTheme.sizeFactor(width, height);

        startMs = Util.getMillis();
        SHARDS.clear();
        spawnShards(scale, drift, size);
    }

    private static void spawnShards(float scale, float drift, float size) {
        int count = Math.min(64, 34 + Math.round(drift));
        float halfW = HudTheme.px(78.0F, scale) + drift * 1.5F;
        float halfH = HudTheme.px(26.0F, scale) + drift * 0.9F;
        int[] palette = {HudTheme.KEY_LIT_BG, HudTheme.BAR_FILL, HudTheme.BAR_LOW,
                HudTheme.FAIL_RED, HudTheme.KEY_BG, HudTheme.KEY_BORDER};

        float chunk = scale * (0.8F + 0.2F * size);
        float kick = 0.85F + 0.35F * size;
        for (int i = 0; i < count; i++) {

            float bx = (RANDOM.nextFloat() * 2.0F - 1.0F) * halfW;
            float by = (RANDOM.nextFloat() * 2.0F - 1.0F) * halfH;

            float length = Math.max(1.0F, (float) Math.sqrt(bx * bx + by * by));
            float spread = 0.55F + RANDOM.nextFloat() * 0.9F;
            float vx = bx / length * 0.42F * spread + (RANDOM.nextFloat() - 0.5F) * 0.12F;
            float vy = by / length * 0.42F * spread - (0.10F + RANDOM.nextFloat() * 0.22F);
            float w = 2.0F + RANDOM.nextFloat() * 7.0F;
            float h = 2.0F + RANDOM.nextFloat() * 4.0F;
            int rgb = palette[RANDOM.nextInt(palette.length)] & 0xFFFFFF;
            float spin = (RANDOM.nextFloat() - 0.5F) * 1.2F;
            float rot0 = RANDOM.nextFloat() * 360.0F;
            SHARDS.add(new Shard(bx, by, vx * 2.6F * kick, vy * 2.6F * kick,
                    w * chunk, h * chunk, rgb, spin, rot0));
        }
    }

    public static void reset() {
        startMs = -1L;
        SHARDS.clear();
    }

    public static void render(GuiGraphics graphics) {
        if (startMs < 0L) {
            return;
        }
        long elapsed = Util.getMillis() - startMs;
        if (elapsed >= FAIL_MS) {
            reset();
            return;
        }
        renderShards(graphics, graphics.guiWidth() / 2, graphics.guiHeight() / 2, elapsed);
    }

    private static void renderShards(GuiGraphics graphics, int cx, int cy, long elapsed) {
        float t = elapsed / (float) FAIL_MS;

        float fade = (1.0F - t) * (1.0F - t);
        graphics.pose().pushPose();
        for (Shard shard : SHARDS) {
            float x = cx + shard.bx() + shard.vx() * elapsed;
            float y = cy + shard.by() + shard.vy() * elapsed + 0.5F * GRAVITY * elapsed * elapsed;
            int alpha = Math.round(235.0F * fade);
            if (alpha <= 3) {
                continue;
            }
            int color = (alpha << 24) | shard.rgb();
            float rotation = shard.rot0() + shard.spin() * elapsed;
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0.0F);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(rotation));
            int w = Math.max(1, Math.round(shard.w()));
            int h = Math.max(1, Math.round(shard.h()));
            graphics.fill(-w / 2, -h / 2, w - w / 2, h - h / 2, color);
            graphics.pose().popPose();
        }
        graphics.pose().popPose();
    }
}
