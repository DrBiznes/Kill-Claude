package com.killclaude.client.menu;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.mojang.blaze3d.platform.MacosUtil;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ToastAddEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryUtil;

/** What would still give Minecraft away outside our own screens: the window's icon, its survival pop-ups and the advancements screen. */
final class Leftovers {
    private Leftovers() {}

    private static final int[] ICON_SIZES = {16, 32, 48, 128};
    private static boolean iconSet;

    static void init() {
        NeoForge.EVENT_BUS.addListener((ToastAddEvent event) -> {
            if (isSurvivalTalk(event.getToast())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Opening event) -> {
            if (event.getNewScreen() instanceof AdvancementsScreen) event.setCanceled(true);
        });
        // The first tick, not the constructor: the game's resources have to be there.
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (iconSet || Minecraft.getInstance().getOverlay() != null) return;
            iconSet = true;
            try {
                setIcon();
            } catch (IOException | RuntimeException e) {
                KillClaude.LOGGER.warn("Could not set the window's icon", e);
            }
        });
    }

    /** "Punch a tree", new recipes and vanilla's advancements. */
    private static boolean isSurvivalTalk(Toast toast) {
        return toast instanceof TutorialToast || toast instanceof RecipeToast || toast instanceof AdvancementToast;
    }

    private static InputStream open(int size) throws IOException {
        return Minecraft.getInstance().getResourceManager().open(KcIds.id("textures/gui/title/icon_" + size + ".png"));
    }

    private static void setIcon() throws IOException {
        int platform = GLFW.glfwGetPlatform();
        if (platform == GLFW.GLFW_PLATFORM_COCOA) {
            MacosUtil.loadIcon(() -> open(128));
            return;
        }
        if (platform != GLFW.GLFW_PLATFORM_WIN32 && platform != GLFW.GLFW_PLATFORM_X11) return;
        List<ByteBuffer> pixels = new ArrayList<>();
        try (GLFWImage.Buffer icons = GLFWImage.malloc(ICON_SIZES.length)) {
            for (int i = 0; i < ICON_SIZES.length; i++) {
                try (InputStream in = open(ICON_SIZES[i]); NativeImage image = NativeImage.read(in)) {
                    ByteBuffer buffer = MemoryUtil.memAlloc(image.getWidth() * image.getHeight() * 4);
                    pixels.add(buffer);
                    buffer.asIntBuffer().put(image.getPixelsRGBA());
                    icons.position(i).width(image.getWidth()).height(image.getHeight()).pixels(buffer);
                }
            }
            GLFW.glfwSetWindowIcon(Minecraft.getInstance().getWindow().getWindow(), icons.position(0));
        } finally {
            pixels.forEach(MemoryUtil::memFree);
        }
    }
}
