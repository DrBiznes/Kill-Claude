package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.killclaude.dev.RoomShots;
import com.killclaude.world.Playground;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client half of {@link RoomShots}: saves the screenshot the server script asks for, with the HUD
 * hidden, and closes the game when the script ends.
 */
public final class RoomShotsClient {
    private RoomShotsClient() {}

    /** {@code gradlew roomShots -Proom=level:terraces/shore -Ppanorama} */
    private static final boolean PANORAMA = Boolean.getBoolean("killclaude.dev.panorama");
    /** Ticks spent on each side before a panorama: the game only builds the chunks it has looked at. */
    private static final int SIDE_TICKS = 260;
    private static boolean mapOpen;
    private static int sideTicks, oldDistance;
    private static int afterTicks;
    private static Boolean pauseOnLostFocus;

    public static void init() {
        if (!RoomShots.ENABLED && !com.killclaude.dev.RunSelfTest.enabled()) return;
        if (RoomShots.MAP) MapProbe.init();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || !RoomShots.started() && !com.killclaude.dev.RunSelfTest.enabled() && !Playground.isPlayground(mc.player.level())) return;
            // The script must not stall when the window loses focus. Put back before options are saved on exit.
            if (pauseOnLostFocus == null) pauseOnLostFocus = mc.options.pauseOnLostFocus;
            mc.options.pauseOnLostFocus = false;
            mc.options.hideGui = RoomShots.ENABLED && !RoomShots.MAP;
            var aim = com.killclaude.dev.PlaygroundSelfTest.aimAt;
            // Seen from the side the look follows the pointer, so that is what goes there.
            if (aim != null && !com.killclaude.camera.client.CameraClient.point(aim.get())) mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, aim.get());
            if (com.killclaude.dev.RunSelfTest.clickAttack) {
                com.killclaude.dev.RunSelfTest.clickAttack = false;
                net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey());
            }
            if (com.killclaude.dev.RunSelfTest.clickUse) {
                com.killclaude.dev.RunSelfTest.clickUse = false;
                net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey());
            }
            if (com.killclaude.dev.RunSelfTest.reload) {
                com.killclaude.dev.RunSelfTest.reload = false;
                for (var key : mc.options.keyMappings) if (key.getName().contains("reload")) net.minecraft.client.KeyMapping.click(key.getKey());
            }
            if (com.killclaude.dev.RunSelfTest.enabled()) {
                mc.options.keyAttack.setDown(com.killclaude.dev.RunSelfTest.holdAttack);
                mc.options.keyUse.setDown(com.killclaude.dev.PlaygroundSelfTest.holdUse);
                mc.options.keyDown.setDown(com.killclaude.dev.PlaygroundSelfTest.holdBack);
                mc.options.keyUp.setDown(com.killclaude.dev.PlaygroundSelfTest.holdForward);
                mc.options.keySprint.setDown(com.killclaude.dev.PlaygroundSelfTest.holdForward);
                mc.options.keyShift.setDown(com.killclaude.dev.PlaygroundSelfTest.holdSneak);
                mc.options.keyJump.setDown(com.killclaude.dev.PlaygroundSelfTest.holdJump);
                JumpRobot.tick(mc, com.killclaude.dev.PlaygroundSelfTest.jumping);
            }
            if (RoomShots.finished) {
                if (++afterTicks == 40) {
                    mc.options.pauseOnLostFocus = pauseOnLostFocus;
                    mc.options.hideGui = false;
                    mc.stop();
                }
                return;
            }
            if (!RoomShots.MAP && RoomShots.bigMap != mapOpen) {
                mapOpen = RoomShots.bigMap;
                if (!mapOpen && mc.screen != null) mc.screen.onClose();
                else if (mapOpen) net.minecraft.client.KeyMapping.click(dev.diorama.DioramaClient.OPEN_MAP.getKey());
            }
            Path path = RoomShots.pendingShot;
            if (path == null) return;
            if (PANORAMA) {
                if (!lookedAround(mc)) return;
                // Six square faces for the main menu's background, into <camera>/screenshots/panorama_<0-5>.png.
                Path dir = path.resolveSibling(path.getFileName().toString().replace(".png", ""));
                dir.toFile().mkdirs();
                mc.grabPanoramixScreenshot(dir.toFile(), 1024, 1024);
                mc.options.renderDistance().set(oldDistance);
                RoomShots.pendingShot = null;
                return;
            }
            try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                Files.createDirectories(path.getParent());
                image.writeToFile(path);
            } catch (IOException | RuntimeException e) {
                KillClaude.LOGGER.error("[roomShots] could not save {}", path, e);
            }
            RoomShots.pendingShot = null;
        });
    }

    /** Turns once all the way round, so that every side of a panorama is built. True when back at the start. */
    private static boolean lookedAround(Minecraft mc) {
        if (sideTicks == 0) {
            oldDistance = mc.options.renderDistance().get();
            mc.options.renderDistance().set(16);
        }
        if (sideTicks++ % SIDE_TICKS == 0 && sideTicks > 1) mc.player.setYRot(mc.player.getYRot() + 90);
        if (sideTicks <= SIDE_TICKS * 4) return false;
        sideTicks = 0;
        return true;
    }
}
