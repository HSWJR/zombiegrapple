package cn.blockforge.zombiegrapple.client;

import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class GrabHud {

    private static final String[] FALLBACK_LABELS = {"W", "A", "S", "D"};

    private GrabHud() {
    }

    public static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        float scale = HudTheme.scale(width, height);
        float time = (Util.getMillis() % 100_000L) / 1000.0F;
        float drift = Math.min(8.0F, HudTheme.driftAmount(width, height, 1.0F));
        int cx = width / 2;
        int cy = height / 2 + HudTheme.wobble(time, 1.0F, drift * 0.3F);
        int panelW = HudTheme.px(64, scale);
        int panelH = HudTheme.px(31, scale);
        int halfGap = HudTheme.px(10, scale) + HudTheme.wobble(time, 0.0F, drift * 0.5F);
        int left = cx - halfGap - panelW;
        int right = cx + halfGap;
        int top = cy - panelH / 2;
        int meterY = top + panelH + 3;
        int meterH = HudTheme.px(3, scale);

        label(graphics, font, "zombiegrapple.grab.title", cx, top - 25);
        label(graphics, font, "zombiegrapple.grab.keyboard", left + panelW / 2, top - 11);
        label(graphics, font, "zombiegrapple.grab.mouse", right + panelW / 2, top - 11);

        drawKeys(graphics, mc, left, top, panelW, panelH);
        drawMouse(graphics, right, top, panelW, panelH);
        HudTheme.bar(graphics, left, meterY, panelW, meterH,
                MouseStruggle.keyboardActivity(), HudTheme.BAR_FILL, false);
        HudTheme.bar(graphics, right, meterY, panelW, meterH,
                MouseStruggle.activity(), HudTheme.BAR_FILL, true);

        float progress = ClientGrabState.progress();
        int totalY = meterY + meterH + 4;
        int totalH = HudTheme.px(4, scale);
        HudTheme.bar(graphics, left, totalY, right + panelW - left, totalH, progress,
                HudTheme.mix(HudTheme.BAR_LOW, HudTheme.BAR_FILL, progress), false);
        graphics.drawCenteredString(font,
                Component.translatable("zombiegrapple.grab.percent", Math.min(99, Math.round(progress * 100.0F))),
                cx, totalY + totalH + 2, progress <= HudTheme.LOW_TIME_RATIO ? HudTheme.BAR_LOW : HudTheme.TEXT);
    }

    private static void drawKeys(GuiGraphics graphics, Minecraft mc, int x, int y, int w, int h) {
        KeyMapping[] mappings = {mc.options.keyUp, mc.options.keyLeft, mc.options.keyDown, mc.options.keyRight};
        int gap = 2;
        int keyW = (w - gap) / 2;
        int keyH = (h - gap) / 2;
        for (int i = 0; i < mappings.length; i++) {
            KeyMapping mapping = mappings[i];
            boolean lit = mapping.isDown();
            int keyX = i % 2 == 0 ? x : x + w - keyW;
            int keyY = i < 2 ? y : y + h - keyH;
            HudTheme.keyCap(graphics, mc.font, keyX, keyY, keyW, keyH,
                    HudTheme.keyLabel(mapping, FALLBACK_LABELS[i]),
                    lit ? HudTheme.KEY_LIT_BG : HudTheme.KEY_BG,
                    lit ? HudTheme.KEY_LIT_BORDER : HudTheme.KEY_BORDER,
                    lit ? HudTheme.KEY_LIT_TEXT : HudTheme.KEY_TEXT);
        }
    }

    private static void drawMouse(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, HudTheme.KEY_BG);
        graphics.renderOutline(x, y, w, h, HudTheme.KEY_BORDER);
        int cx = x + w / 2;
        int cy = y + h / 2;
        int dx = Math.round(MouseStruggle.yaw() * w / 12.0F);
        int dy = Math.round(MouseStruggle.pitch() * Math.max(0, h / 2 - 9) * 0.5F);
        int color = HudTheme.mix(0xFFA0A0A0, HudTheme.BAR_FILL, MouseStruggle.activity());
        graphics.renderOutline(cx + dx - 5, cy + dy - 8, 11, 16, color);
        graphics.fill(cx + dx, cy + dy - 7, cx + dx + 1, cy + dy - 3, color);
        graphics.fill(cx + dx - 4, cy + dy - 3, cx + dx + 5, cy + dy - 2, color);
    }

    private static void label(GuiGraphics graphics, Font font, String key, int x, int y) {
        graphics.drawCenteredString(font, Component.translatable(key), x, y, HudTheme.TEXT);
    }
}
