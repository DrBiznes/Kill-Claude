package com.killclaude.client.dev;

import com.killclaude.dev.PlaygroundSelfTest;
import com.killclaude.world.Playground;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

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

    public static void init() {
        if (!PlaygroundSelfTest.ENABLED) return;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || !Playground.isPlayground(mc.player.level())) return;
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
            mc.options.keyUse.setDown(PlaygroundSelfTest.holdUse);
            mc.options.keyDown.setDown(PlaygroundSelfTest.holdBack || JumpRobot.back);
            if (PlaygroundSelfTest.frontCamera() != (mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT)) {
                mc.options.setCameraType(PlaygroundSelfTest.frontCamera() ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
            }
            if (shots >= MAX_SHOTS || ++ticks % (PlaygroundSelfTest.closeUp ? 4 : EVERY_TICKS) != 0) return;
            String name = String.format(Locale.ROOT, "kc_selftest_%03d.png", shots++);
            Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> {});
        });
    }
}
