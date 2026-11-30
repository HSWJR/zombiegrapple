package cn.blockforge.zombiegrapple.client;

import cn.blockforge.zombiegrapple.ZombieGrappleMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCursorPosCallback;
import org.lwjgl.glfw.GLFWCursorPosCallbackI;
import org.lwjgl.glfw.GLFWKeyCallback;
import org.lwjgl.glfw.GLFWKeyCallbackI;

/** Wraps GLFW callbacks because Forge key events cannot be canceled. */
@Mod.EventBusSubscriber(modid = ZombieGrappleMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GrabInputLock {

    private static final int[] ALLOWED_KEYS = {
            GLFW.GLFW_KEY_ESCAPE,
            GLFW.GLFW_KEY_F1,
            GLFW.GLFW_KEY_F2,
            GLFW.GLFW_KEY_F3,
            GLFW.GLFW_KEY_F11
    };

    private static GLFWKeyCallbackI originalKeyCallback;
    private static GLFWKeyCallback lockKeyCallback;
    private static GLFWCursorPosCallbackI originalCursorCallback;
    private static GLFWCursorPosCallback lockCursorCallback;
    private static boolean cursorCaptured;
    private static double lastX;
    private static double lastY;
    private static long hookedWindow = 0L;

    private GrabInputLock() {
    }

    public static void ensureHooks() {
        Minecraft mc = Minecraft.getInstance();
        long window = mc.getWindow().getWindow();
        if (window == 0L || window == hookedWindow) {
            return;
        }
        hookedWindow = window;
        if (lockKeyCallback == null) {
            // GLFW requires an LWJGL callback with a native address.
            lockKeyCallback = GLFWKeyCallback.create(GrabInputLock::onKeyInput);
        }
        // Keep the original callback so allowed keys still reach Minecraft.
        originalKeyCallback = GLFW.glfwSetKeyCallback(window, lockKeyCallback);
        cursorCaptured = false;
        if (lockCursorCallback == null) {
            lockCursorCallback = GLFWCursorPosCallback.create(GrabInputLock::onCursorMove);
        }
        originalCursorCallback = GLFW.glfwSetCursorPosCallback(window, lockCursorCallback);
    }

    private static void onCursorMove(long window, double x, double y) {
        Minecraft mc = Minecraft.getInstance();
        if (ClientGrabState.isActive() && isGameplayLocked(mc)
                && mc.isWindowActive() && mc.mouseHandler.isMouseGrabbed()) {
            // Seed the cursor position first so refocusing does not count as struggle input.
            if (cursorCaptured) {
                MouseStruggle.move(x - lastX, y - lastY);
            }
            cursorCaptured = true;
            lastX = x;
            lastY = y;
            return;
        }
        releaseCursor();
        if (originalCursorCallback != null) {
            originalCursorCallback.invoke(window, x, y);
        }
    }

    static void releaseCursor() {
        if (cursorCaptured) {
            cursorCaptured = false;
            // Let Minecraft reset its cursor baseline before resuming normal turns.
            Minecraft.getInstance().mouseHandler.setIgnoreFirstMove();
        }
    }

    private static void onKeyInput(long window, int key, int scanCode, int action, int modifiers) {
        if (!shouldSwallow(key, action)) {
            GLFWKeyCallbackI next = originalKeyCallback;
            if (next != null) {
                next.invoke(window, key, scanCode, action, modifiers);
            }
        }
    }

    private static boolean shouldSwallow(int key, int action) {
        Minecraft mc = Minecraft.getInstance();
        // Forward releases and menu input to avoid leaving key states stuck.
        if (action == GLFW.GLFW_RELEASE || !isGameplayLocked(mc)) {
            return false;
        }
        if (isAllowedKey(key)) {
            return false;
        }
        return !isMovementKey(mc, key);
    }

    private static boolean isAllowedKey(int key) {
        for (int allowed : ALLOWED_KEYS) {
            if (allowed == key) {
                return true;
            }
        }
        return false;
    }

    private static boolean isMovementKey(Minecraft mc, int key) {
        return isBoundTo(mc.options.keyUp, key)
                || isBoundTo(mc.options.keyDown, key)
                || isBoundTo(mc.options.keyLeft, key)
                || isBoundTo(mc.options.keyRight, key);
    }

    private static boolean isBoundTo(KeyMapping mapping, int key) {
        return mapping.getKey() != null && mapping.getKey().getValue() == key;
    }

    static void clearHeldActionKeys(Minecraft mc) {
        clearActionKey(mc.options.keyAttack);
        clearActionKey(mc.options.keyUse);
        clearActionKey(mc.options.keyPickItem);
    }

    private static void clearActionKey(KeyMapping mapping) {
        mapping.setDown(false);
        while (mapping.consumeClick()) {

        }
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (isGameplayLocked(Minecraft.getInstance())) {
            event.setCanceled(true);
        }
    }

    static boolean isGameplayLocked(Minecraft mc) {
        return ClientGrabState.isActive() && mc.player != null && mc.screen == null;
    }
}
