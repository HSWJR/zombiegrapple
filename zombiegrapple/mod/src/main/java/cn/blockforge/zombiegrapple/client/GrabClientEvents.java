package cn.blockforge.zombiegrapple.client;

import cn.blockforge.zombiegrapple.GrabConfig;
import cn.blockforge.zombiegrapple.GrabPose;
import cn.blockforge.zombiegrapple.ZombieGrappleMod;
import cn.blockforge.zombiegrapple.ModSounds;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ZombieGrappleMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GrabClientEvents {

    private GrabClientEvents() {
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int key = event.getKey();
        if (!GrabInputLock.isGameplayLocked(mc) || key < 0 || !isMovementKey(mc, key)) {
            return;
        }

        MouseStruggle.noteMovementPress(mc);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(pressSound(), 1.7F, 0.5F));
    }

    private static SoundEvent pressSound() {
        SoundEvent event = ModSounds.GRAB_PRESS.get();
        return event != null ? event : SoundEvents.UI_BUTTON_CLICK.value();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        if (event.getAction() != InputConstants.RELEASE
                && GrabInputLock.isGameplayLocked(Minecraft.getInstance())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (GrabInputLock.isGameplayLocked(Minecraft.getInstance())) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    private static boolean isMovementKey(Minecraft mc, int key) {
        return isBoundTo(mc.options.keyUp, key) || isBoundTo(mc.options.keyLeft, key)
                || isBoundTo(mc.options.keyDown, key) || isBoundTo(mc.options.keyRight, key);
    }

    private static boolean isBoundTo(KeyMapping mapping, int key) {
        InputConstants.Key bound = mapping.getKey();
        return bound != null && bound.getValue() == key;
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!ClientGrabState.isActive()) {
            return;
        }
        Input input = event.getInput();
        input.leftImpulse = 0.0F;
        input.forwardImpulse = 0.0F;
        input.jumping = false;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase == TickEvent.Phase.START) {

            if (GrabInputLock.isGameplayLocked(mc)) {
                GrabInputLock.clearHeldActionKeys(mc);
            }
            return;
        }
        GrabInputLock.ensureHooks();
        if (mc.screen != null || !mc.isWindowActive() || !mc.mouseHandler.isMouseGrabbed()) {
            GrabInputLock.releaseCursor();
            MouseStruggle.reset();
        }
        // Pause prediction with the integrated server to avoid expiring the grab locally.

        if (mc.isPaused()) {
            return;
        }
        ClientGrabFacing.tick(mc.level);

        if (mc.player == null || mc.player.isDeadOrDying()) {
            ClientGrabState.reset();
            ScreenFx.reset();
            ViewLock.reset();
            HudOutro.reset();
            return;
        }
        if (ClientGrabState.isActive()) {

            ViewLock.holdPlayer();
            if (mc.screen == null) {
                GrabInputLock.clearHeldActionKeys(mc);
            }
            GrabPose.interrupt(mc.player);
            Vec3 delta = mc.player.getDeltaMovement();
            if (delta.x != 0.0D || delta.z != 0.0D) {
                mc.player.setDeltaMovement(0.0D, delta.y, 0.0D);
            }
        } else if (ViewLock.isLocked()) {
            ViewLock.unlock();
        }
        MouseStruggle.tick(mc);
        ClientGrabState.tick();
    }

    @SubscribeEvent
    public static void onGrappleFov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.usedConfiguredFov() || mc.player == null || event.getCamera().getEntity() != mc.player
                || !ClientGrabState.isActive() || !GrabConfig.cinematicEffect()) {
            return;
        }
        double pressure = ClientGrabState.pressure();
        double zoom = 0.30D * pressure * ScreenFx.tension();
        event.setFOV(event.getFOV() * (1.0D - zoom));
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || event.getCamera().getEntity() != mc.player) {
            return;
        }
        ClientGrabState.updateVisualProgress();
        float shake = ScreenFx.shake();
        if (ViewLock.capture(event.getYaw(), event.getPitch())) {
            ViewLock.applyCamera(mc, event, shake);
        } else if (Math.abs(shake) > 0.001F) {
            event.setYaw(event.getYaw() + shake);
            event.setPitch(event.getPitch() + shake * 0.6F);
            event.setRoll(shake * 0.5F);
        }
    }

    @SubscribeEvent
    public static void onRenderOverlayPre(RenderGuiOverlayEvent.Pre event) {
        if (!ClientGrabState.isActive()) {
            return;
        }
        if (event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) {
            return;
        }
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();

        int vignette = ScreenFx.vignetteAlpha();
        if (vignette > 2) {
            drawVignette(graphics, vignette, ScreenFx.vignetteRgb());
        }

        if (ClientGrabState.isActive()) {
            float scale = 0.86F + 0.38F * ClientGrabState.pressure();
            renderHud(graphics, scale);
        }

        HudOutro.render(graphics);

        int flash = ScreenFx.flashAlpha();
        if (flash > 2) {
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(),
                    (flash << 24) | ScreenFx.FLASH_RGB);
        }
    }

    private static void renderHud(GuiGraphics graphics, float scale) {
        int cx = graphics.guiWidth() / 2;
        int cy = graphics.guiHeight() / 2;
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.pose().translate(-cx, -cy, 0.0F);
        GrabHud.render(graphics);
        graphics.pose().popPose();
    }

    private static void drawVignette(GuiGraphics graphics, int alpha, int rgb) {
        if (alpha <= 2) {
            return;
        }
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int edgeX = Math.max(24, Math.round(width * 0.24F));
        int edgeY = Math.max(16, Math.round(height * 0.24F));
        int solid = (alpha << 24) | rgb;
        int clear = rgb;

        graphics.fillGradient(0, 0, width, edgeY, solid, clear);
        graphics.fillGradient(0, height - edgeY, width, height, clear, solid);
        horizontalFade(graphics, 0, edgeX, height, alpha, 0, 18, rgb);
        horizontalFade(graphics, width - edgeX, edgeX, height, 0, alpha, 18, rgb);
    }

    private static void horizontalFade(GuiGraphics graphics, int x, int w, int h,
                                       int fromAlpha, int toAlpha, int steps, int rgb) {
        for (int i = 0; i < steps; i++) {
            int x0 = x + w * i / steps;
            int x1 = x + w * (i + 1) / steps;
            float t = i / (float) Math.max(1, steps - 1);
            int alpha = Math.round(fromAlpha + (toAlpha - fromAlpha) * t);
            if (alpha > 0) {
                graphics.fill(x0, 0, x1, h, (alpha << 24) | rgb);
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientGrabState.reset();
        ScreenFx.reset();
        ViewLock.reset();
        HudOutro.reset();
    }
}
