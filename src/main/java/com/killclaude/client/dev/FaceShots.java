package com.killclaude.client.dev;

import com.killclaude.world.Playground;
import com.killclaude.world.hub.ClaudeEntity;
import com.killclaude.world.hub.Hub;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The faces of the hub's people, moment by moment, to see their eyes blink and look (docs/MOTION.md §4a):
 * {@code KC_FACE_SHOTS=host,gardener scripts/cloud-client.sh}. The names are skins in {@code textures/entity/claude}.
 * Each head turns left, right, up and down while time goes on. Saved as {@code run/screenshots/face_<n>.png}; the game closes itself.
 */
public final class FaceShots {
    private FaceShots() {}

    private static final int FRAMES = 160, COLUMNS = 5;
    private static final String[] SKINS = System.getProperty("killclaude.dev.faceShots", "").split(",");

    private static List<ClaudeEntity> people;
    private static int ticks, frame;

    public static void init() {
        if (System.getProperty("killclaude.dev.faceShots", "").isEmpty()) return;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || !Playground.isPlayground(mc.player.level()) || ++ticks < 60) return;
        mc.options.pauseOnLostFocus = false;
        if (people == null) {
            people = new ArrayList<>();
            for (String skin : SKINS) {
                ClaudeEntity claude = new ClaudeEntity(Hub.CLAUDE.get(), mc.level);
                claude.wear(skin.trim());
                people.add(claude);
            }
            mc.setScreen(new Sheet());
            return;
        }
        if (ticks % 3 != 0) return;
        if (frame >= FRAMES) {
            mc.stop();
            return;
        }
        Screenshot.grab(mc.gameDirectory, String.format("face_%03d.png", frame), mc.getMainRenderTarget(), message -> {});
        frame++;
    }

    private static final class Sheet extends Screen {
        Sheet() {
            super(Component.empty());
        }

        @Override
        public void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
            gui.fill(0, 0, width, height, 0xFF6E7681);
        }

        @Override
        public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
            super.render(gui, mouseX, mouseY, partialTick);
            int columns = Math.min(COLUMNS, people.size()), rows = Mth.positiveCeilDiv(people.size(), columns);
            int w = width / columns, h = height / rows;
            // Straight for a while, then to each side, then up and down.
            float turn = frame < 40 ? 0 : Mth.sin((frame - 40) * Mth.TWO_PI / 60), yaw = frame < 100 ? 40 * turn : 0, pitch = frame < 100 ? 0 : 30 * turn;
            for (int i = 0; i < people.size(); i++) {
                ClaudeEntity claude = people.get(i);
                // As many moments as a blink takes go by between two pictures.
                claude.tickCount = frame * 2;
                claude.yBodyRot = claude.yBodyRotO = 180;
                claude.yHeadRot = claude.yHeadRotO = 180 + yaw;
                claude.setXRot(pitch);
                claude.xRotO = pitch;
                int x = i % columns * w, y = i / columns * h;
                float size = h * 0.95f;
                gui.enableScissor(x, y, x + w, y + h);
                InventoryScreen.renderEntityInInventory(gui, x + w / 2f, y + h * 0.42f + 1.45f * size, size, new Vector3f(), new Quaternionf().rotateZ(Mth.PI), null, claude);
                gui.disableScissor();
            }
        }
    }
}
