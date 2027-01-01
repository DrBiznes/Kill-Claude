package com.killclaude.client.dev;

import com.killclaude.camera.client.CameraClient;
import com.killclaude.dev.PlaygroundSelfTest;
import com.killclaude.items.PackRules;
import com.killclaude.items.PassiveItem;
import com.killclaude.items.swap.client.SwapScreen;
import com.killclaude.world.Playground;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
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
    private static final int MAX_SHOTS = 900;

    private static int ticks;
    private static int shots;
    private static int afterTicks;
    private static Boolean pauseOnLostFocus;

    private static boolean clicked;
    private static int paused;
    private static String walking = "";
    private static boolean rightHeld;
    /** What the script last asked for. In between, F5 may be tried. */
    private static CameraType wanted;
    private static Boolean behind;

    private static void walk(Minecraft mc, String keys) {
        if (keys.isEmpty() && walking.isEmpty()) return;
        // Pressed once and let go, as a click is.
        if (keys.contains("k") && !walking.contains("k")) net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey());
        if (keys.contains("1") && !walking.contains("1")) net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey());
        if (keys.contains("v") && !walking.contains("v")) net.minecraft.client.KeyMapping.click(CameraClient.VIEW.getKey());
        if (keys.contains("5") && !walking.contains("5")) net.minecraft.client.KeyMapping.click(mc.options.keyTogglePerspective.getKey());
        if (keys.contains("J") && !walking.contains("J")) net.minecraft.client.KeyMapping.click(mc.options.keyJump.getKey());
        if (keys.contains("f") || walking.contains("f")) mc.options.keyAttack.setDown(keys.contains("f"));
        walking = keys;
        mc.options.keyUp.setDown(keys.contains("w"));
        mc.options.keyLeft.setDown(keys.contains("a"));
        mc.options.keyDown.setDown(keys.contains("s"));
        mc.options.keyRight.setDown(keys.contains("d"));
        mc.options.keyJump.setDown(keys.contains("j"));
        mc.options.keyUse.setDown(keys.contains("u"));
        mc.options.keyShift.setDown(keys.contains("c"));
        mc.options.keySprint.setDown(keys.contains("g"));
    }

    private static int chatted;

    /** The chat, as the keys and the mouse would use it. */
    private static void chat(Minecraft mc) {
        int step = PlaygroundSelfTest.openChat;
        if (step == chatted) return;
        chatted = step;
        if (step == 1 || step == 5) {
            mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen("/killclaude "));
            if (mc.screen != null) mc.screen.charTyped('p', 0);
            com.killclaude.KillClaude.LOGGER.info("[selftest] {} chat/ours", mc.screen instanceof com.killclaude.client.chat.KcChatScreen ? "PASS" : "FAIL");
        }
        if (step == 2 && mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen screen) {
            screen.keyPressed(259, 0, 0);
            for (int i = 0; i < 11; i++) screen.keyPressed(259, 0, 0);
            screen.mouseScrolled(20, screen.height - 60, 0, 1);
        }
        // Moved to the right and up, and made bigger: the typing row and the list of commands have to come along.
        if (step == 4) {
            var screen = new com.killclaude.client.hud.HudLayoutScreen(null);
            mc.setScreen(screen);
            int[] box = com.killclaude.client.hud.HudLayout.Part.CHAT.box(screen.width, screen.height);
            double x = box[0] + 30, y = box[1] + 30;
            screen.mouseClicked(x, y, 0);
            screen.mouseDragged(x + 120, y - 80, 0, 120, -80);
            screen.mouseReleased(x + 120, y - 80, 0);
            for (int i = 0; i < 3; i++) screen.mouseScrolled(x + 120, y - 80, 0, 1);
        }
        if (step == 6) {
            var screen = new com.killclaude.client.hud.HudLayoutScreen(null);
            mc.setScreen(screen);
            int[] box = com.killclaude.client.hud.HudLayout.Part.CHAT.box(screen.width, screen.height);
            screen.mouseClicked(box[0] + 2, box[1] + box[3] - 2, 1);
            screen.onClose();
        }
        if (step == 3 || step == 6) {
            mc.setScreen(null);
            if (step == 6) PlaygroundSelfTest.openChat = chatted = 0;
        }
    }

    private static int laidOut;

    /** The layout screen, as a mouse would use it. */
    private static void layout(Minecraft mc) {
        int step = PlaygroundSelfTest.openLayout;
        if (step == laidOut) return;
        laidOut = step;
        if (step == 1) mc.setScreen(new com.killclaude.client.hud.HudLayoutScreen(null));
        if (!(mc.screen instanceof com.killclaude.client.hud.HudLayoutScreen screen)) return;
        int[] box = com.killclaude.client.hud.HudLayout.Part.PARTY.box(screen.width, screen.height);
        double x = box[0] + 10, y = box[1] + 10;
        if (step == 2) {
            screen.mouseClicked(x, y, 0);
            screen.mouseDragged(x + 60, y + 40, 0, 60, 40);
            screen.mouseReleased(x + 60, y + 40, 0);
            for (int i = 0; i < 5; i++) screen.mouseScrolled(x + 60, y + 40, 0, 1);
        }
        if (step == 3) {
            screen.mouseClicked(x, y, 1);
            screen.onClose();
            PlaygroundSelfTest.openLayout = laidOut = 0;
        }
    }

    private static void inventory(Minecraft mc) {
        if (PlaygroundSelfTest.openInventory == 6) {
            if (mc.screen == null) mc.pauseGame(false);
            point(mc, 1, 1);
            if (++paused < 45) return;
            paused = 0;
            PlaygroundSelfTest.openInventory = 0;
            mc.setScreen(null);
            return;
        }
        if (PlaygroundSelfTest.openInventory == 0) {
            if (mc.screen instanceof InventoryScreen) mc.setScreen(null);
            return;
        }
        if (mc.screen == null) mc.setScreen(new InventoryScreen(mc.player));
        if (PlaygroundSelfTest.openInventory == 1) point(mc, 1, 1);
        if (PlaygroundSelfTest.openInventory < 2 || !(mc.screen instanceof InventoryScreen screen)) return;
        for (Slot slot : screen.getMenu().slots) {
            boolean wanted = switch (PlaygroundSelfTest.openInventory) {
                case 3 -> slot.index == PackRules.AMMO_FROM;
                case 5 -> slot.index == InventoryMenu.USE_ROW_SLOT_START;
                default -> slot.getItem().getItem() instanceof PassiveItem;
            };
            if (!wanted) continue;
            double scale = mc.getWindow().getGuiScale();
            point(mc, (screen.getGuiLeft() + slot.x + 8) * scale, (screen.getGuiTop() + slot.y + 8) * scale);
            if (PlaygroundSelfTest.openInventory == 4 && !clicked) screen.mouseClicked(slot.x + 8, slot.y + 8, 1);
            clicked = PlaygroundSelfTest.openInventory == 4;
            return;
        }
    }

    /** Points at a slot in the swap window, or at nothing, and clicks once. */
    private static void swap(Minecraft mc) {
        if (!(mc.screen instanceof SwapScreen screen)) return;
        int[] at = PlaygroundSelfTest.swapSlot < 0 ? null : screen.middle(PlaygroundSelfTest.swapSlot);
        double scale = mc.getWindow().getGuiScale();
        if (at == null) point(mc, 1, 1);
        else point(mc, at[0] * scale, at[1] * scale);
        if (at == null || !PlaygroundSelfTest.swapClick) return;
        PlaygroundSelfTest.swapClick = false;
        screen.mouseClicked(at[0], at[1], 0);
    }

    /** Moves the mouse. A window without focus, as on a virtual display, ignores GLFW, so the game is told directly. */
    private static void point(Minecraft mc, double x, double y) {
        GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), x, y);
        try {
            for (var one : java.util.Map.of("xpos", x, "ypos", y).entrySet()) {
                var field = net.minecraft.client.MouseHandler.class.getDeclaredField(one.getKey());
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, one.getValue());
            }
        } catch (ReflectiveOperationException e) {
            com.killclaude.KillClaude.LOGGER.error("[selftest] can't move the mouse", e);
        }
    }

    public static void init() {
        if (PlaygroundSelfTest.ENABLED || Integer.getInteger("killclaude.dev.runSelfTest", 0) > 0) MusicCheck.init();
        if (!PlaygroundSelfTest.ENABLED) return;
        // The scripts were written through its own eyes, and say when they want the view from behind. KC_SELFTEST_BEHIND=1 plays any of them from behind.
        CameraClient.robot(System.getenv("KC_SELFTEST_BEHIND") != null);
        // As the mouse does it: down once, before the game looks at its keys. Whoever takes the click may let the key go, and it stays up.
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> {
            Minecraft mc = Minecraft.getInstance();
            PlaygroundSelfTest.crosshair = mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
            boolean wants = PlaygroundSelfTest.walk.contains("r");
            if (wants && !rightHeld) {
                net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey());
                mc.options.keyUse.setDown(true);
            }
            rightHeld = wants;
        });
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
        layout(mc);
            chat(mc);
            swap(mc);
            boolean rightDown = rightHeld && mc.options.keyUse.isDown();
            mc.options.keyUse.setDown(PlaygroundSelfTest.holdUse);
            mc.options.keyShift.setDown(PlaygroundSelfTest.holdSneak);
            mc.options.keyDown.setDown(PlaygroundSelfTest.holdBack || JumpRobot.back);
            BladeRobot.tick(mc, PlaygroundSelfTest.bladeKeys);
            walk(mc, PlaygroundSelfTest.walk);
            if (rightDown) mc.options.keyUse.setDown(true);
            com.killclaude.playground.menu.client.MenuRobot.tick(mc);
            if (PlaygroundSelfTest.ourView != behind) {
                behind = PlaygroundSelfTest.ourView;
                if (behind != null) CameraClient.robot(behind);
                wanted = null;
            }
            CameraType camera = PlaygroundSelfTest.frontCamera() ? CameraType.THIRD_PERSON_FRONT
                    : PlaygroundSelfTest.backCamera ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON;
            // A driven machine sets the camera itself.
            boolean driving = com.killclaude.rooms.content.parked.ending.drive.GuardianRideEntity.isDriving(mc.player);
            if (!driving && camera != wanted) CameraClient.vanilla(wanted = camera);
            var aim = PlaygroundSelfTest.aimAt;
            if (aim != null) CameraClient.point(aim.get());
            double[] moved = PlaygroundSelfTest.mouseMove;
            if (moved != null) {
                PlaygroundSelfTest.mouseMove = null;
                CameraClient.mouse(moved[0], moved[1]);
            }
            PlaygroundSelfTest.pointerNow = CameraClient.pointer();
            PlaygroundSelfTest.lookNow = mc.player.getLookAngle();
            PlaygroundSelfTest.aimNow = CameraClient.aim();
            PlaygroundSelfTest.cameraNow = mc.gameRenderer.getMainCamera().getPosition().distanceTo(mc.player.getEyePosition());
            PlaygroundSelfTest.viewNow = CameraClient.side() ? "side" : CameraClient.shoulder() ? "shoulder" : CameraClient.filming() ? "film" : mc.options.getCameraType().name().toLowerCase(Locale.ROOT);
            String wantedShot = PlaygroundSelfTest.shotName;
            if (wantedShot != null) {
                PlaygroundSelfTest.shotName = null;
                Screenshot.grab(mc.gameDirectory, wantedShot + ".png", mc.getMainRenderTarget(), message -> {});
            }
            var arm = PlaygroundSelfTest.leftHanded ? net.minecraft.world.entity.HumanoidArm.LEFT : net.minecraft.world.entity.HumanoidArm.RIGHT;
            if (mc.options.mainHand().get() != arm) {
                mc.options.mainHand().set(arm);
                mc.options.broadcastOptions();
            }
            String snap = PlaygroundSelfTest.snap;
            if (snap != null) {
                PlaygroundSelfTest.snap = null;
                Screenshot.grab(mc.gameDirectory, "magic_" + snap + ".png", mc.getMainRenderTarget(), message -> {});
            }
            String asked = PlaygroundSelfTest.shot;
            if (asked != null) {
                PlaygroundSelfTest.shot = null;
                shots++;
                Screenshot.grab(mc.gameDirectory, "kc_fx_" + asked + ".png", mc.getMainRenderTarget(), message -> {});
            }
            if (PlaygroundSelfTest.namedOnly || shots >= MAX_SHOTS || ++ticks % (PlaygroundSelfTest.filming ? 2 : PlaygroundSelfTest.closeUp ? 4 : EVERY_TICKS) != 0) return;
            String name = String.format(Locale.ROOT, "kc_selftest_%03d.png", shots++);
            PlaygroundSelfTest.pictures = shots;
            Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> {});
        });
    }
}
