package com.killclaude.client.dev;

import com.killclaude.dev.PlaygroundSelfTest;
import com.killclaude.items.Passive;
import com.killclaude.items.PassiveItem;
import com.killclaude.world.Playground;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/**
 * Client half of {@link PlaygroundSelfTest}: a screenshot every second while the script runs, saved
 * as {@code run/screenshots/kc_selftest_NNN.png}, so the playground can be reviewed without playing.
 * The game closes itself when the script ends.
 */
public final class PlaygroundSelfTestClient {
    private PlaygroundSelfTestClient() {}

    private static final int EVERY_TICKS = 20;
    private static final int MAX_SHOTS = 240;

    private static int ticks;
    private static int shots;
    private static int afterTicks;
    private static Boolean pauseOnLostFocus;

    private static String walking = "";

    private static void walk(Minecraft mc, String keys) {
        if (keys.isEmpty() && walking.isEmpty()) return;
        walking = keys;
        mc.options.keyUp.setDown(keys.contains("w"));
        mc.options.keyLeft.setDown(keys.contains("a"));
        mc.options.keyDown.setDown(keys.contains("s"));
        mc.options.keyRight.setDown(keys.contains("d"));
        mc.options.keyJump.setDown(keys.contains("j"));
        mc.options.keyShift.setDown(keys.contains("c"));
    }

    private static void inventory(Minecraft mc) {
        if (PlaygroundSelfTest.openInventory == 0) {
            if (mc.screen instanceof InventoryScreen) mc.setScreen(null);
            return;
        }
        if (mc.screen == null) mc.setScreen(new InventoryScreen(mc.player));
        if (PlaygroundSelfTest.openInventory != 2 || !(mc.screen instanceof InventoryScreen screen)) return;
        for (Slot slot : screen.getMenu().slots) {
            if (!(slot.getItem().getItem() instanceof PassiveItem item) || item.passive() != Passive.LOW_LATENCY) continue;
            double scale = mc.getWindow().getGuiScale();
            GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), (screen.getGuiLeft() + slot.x + 8) * scale, (screen.getGuiTop() + slot.y + 8) * scale);
        }
    }

    public static void init() {
        if (!PlaygroundSelfTest.ENABLED) return;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || !Playground.isPlayground(mc.player.level()) && !com.killclaude.world.hub.Hub.isHub(mc.player.level()) && mc.player.level().dimension() != com.killclaude.KcIds.RUN) return;
            // The script must not stall when the window loses focus. Put back before options are saved on exit.
            if (pauseOnLostFocus == null) pauseOnLostFocus = mc.options.pauseOnLostFocus;
            mc.options.pauseOnLostFocus = false;
            // Singleplayer: the integrated server shares this JVM, so its flag is readable here.
            if (!PlaygroundSelfTest.running()) {
                // Script over: save and close, so an unattended run ends by itself.
                if (shots > 0 && ++afterTicks == 60) {
                    mc.options.pauseOnLostFocus = pauseOnLostFocus;
                    mc.stop();
                }
                return;
            }
            JumpRobot.tick(mc, PlaygroundSelfTest.jumping);
            mc.options.keyPlayerList.setDown(PlaygroundSelfTest.holdList);
            inventory(mc);
            mc.options.keyUse.setDown(PlaygroundSelfTest.holdUse);
            mc.options.keyDown.setDown(PlaygroundSelfTest.holdBack || JumpRobot.back);
            BladeRobot.tick(mc, PlaygroundSelfTest.bladeKeys);
            walk(mc, PlaygroundSelfTest.walk);
            CameraType camera = PlaygroundSelfTest.frontCamera() ? CameraType.THIRD_PERSON_FRONT
                    : PlaygroundSelfTest.backCamera ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON;
            if (mc.options.getCameraType() != camera) mc.options.setCameraType(camera);
            if (shots >= MAX_SHOTS || ++ticks % (PlaygroundSelfTest.closeUp ? 4 : EVERY_TICKS) != 0) return;
            String name = String.format(Locale.ROOT, "kc_selftest_%03d.png", shots++);
            Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> {});
        });
    }
}
