package com.killclaude.client.loading;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Ui;
import com.killclaude.mixin.client.LevelLoadingAccess;
import com.killclaude.mixin.client.ProgressAccess;
import com.killclaude.mixin.client.ReceivingLevelAccess;
import com.killclaude.world.hub.gate.client.Swirl;
import dev.diorama.Diorama;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * Minecraft has four screens between Play and the hub: reading the save, leaving whatever world was open (one frame, even from the menu),
 * starting the world, and waiting for the land. All four are the inside of the gate here, without a break between them, and when the land
 * is there it opens from the middle as the gate does.
 * Leaving a world and changing worlds without the gate look the same, and so does connecting to a friend ({@code mixin/client/ConnectScreenMixin}).
 * What the game shows while it starts is {@link Startup}.
 */
public final class Loading {
    private Loading() {}

    private static final ResourceLocation OPENING = KcIds.id("loading_opening");
    private static final long OPEN_MILLIS = 1100;
    /** It starts bright and settles. */
    private static final long FLASH_MILLIS = 700;
    /** Something moves anyway, so only a slow machine is told to wait. */
    private static final long STAR_MILLIS = 2500;
    /** Screens that follow each other closer than this are one wait. */
    private static final long GAP_MILLIS = 250;
    /** The land around may take longer than the ground under your feet, but nobody waits for it for long. */
    private static final long LAND_MILLIS = 1500, STUCK_MILLIS = 30_000;
    /** Steps of one load, which need no words of their own. */
    private static final Set<String> SILENT = Set.of("selectWorld.data_read", "selectWorld.resource_load");

    /** When this wait began, when it was last drawn, and when the screen that waits for the land was. */
    private static long began, drawn, landed;

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(Loading::onOpening);
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(OPENING, (g, delta) -> Swirl.cover(g, shut(), 0.25)));
        // The map is another mod's layer, and would lie on the light.
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre event) -> {
            if (shut() > 0.35 && event.getName().equals(Diorama.id("minimap"))) event.setCanceled(true);
        });
    }

    /** Exact classes only: ours extend them, and the gate has its own. */
    private static void onOpening(ScreenEvent.Opening event) {
        Screen next = event.getNewScreen();
        if (next == null) return;
        if (next.getClass() == GenericMessageScreen.class) {
            event.setNewScreen(new Reading(next.getTitle()));
        } else if (next.getClass() == ProgressScreen.class) {
            event.setNewScreen(new Leaving(((ProgressAccess) next).killclaude$clearsAfterStop()));
        } else if (next.getClass() == LevelLoadingScreen.class) {
            event.setNewScreen(new Starting(((LevelLoadingAccess) next).killclaude$progress()));
        } else if (next.getClass() == ReceivingLevelScreen.class) {
            ReceivingLevelAccess old = (ReceivingLevelAccess) next;
            event.setNewScreen(new Landing(old.killclaude$received(), old.killclaude$reason()));
        }
    }

    /** How much of the screen the light still covers once the land is there: 1 all of it, 0 none. */
    private static double shut() {
        if (landed == 0 || Minecraft.getInstance().screen instanceof Landing) return 0;
        long gone = Util.getMillis() - landed;
        return gone >= OPEN_MILLIS ? 0 : Math.pow(1 - (double) gone / OPEN_MILLIS, 1.4);
    }

    private static void cover(GuiGraphics g, Font font, @Nullable Component words) {
        cover(g, font, words, g.guiHeight() - 40);
    }

    /** The inside of the gate over the whole screen, for any screen that waits. @param y where the words stand */
    public static void cover(GuiGraphics g, Font font, @Nullable Component words, int y) {
        long now = Util.getMillis();
        if (now - drawn > GAP_MILLIS) began = now;
        drawn = now;
        Swirl.cover(g, 1, 0.1 + 0.3 * Math.max(0, 1 - (double) (now - began) / FLASH_MILLIS));
        if (words != null) g.drawCenteredString(font, words, g.guiWidth() / 2, y, Ui.IVORY);
        if (now - began > STAR_MILLIS) Ui.thinking(g, g.guiWidth() / 2 - 3, g.guiHeight() - 24, Ui.IVORY);
    }

    /** "Reading world data" on the way in, which goes unsaid, and "Saving world" on the way out. */
    private static final class Reading extends GenericMessageScreen {
        private final @Nullable Component words;

        Reading(Component title) {
            super(title);
            words = title.getContents() instanceof TranslatableContents text && SILENT.contains(text.getKey()) ? null : title;
        }

        @Override
        protected void init() {}

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            cover(g, font, words);
        }

        @Override
        public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {}
    }

    /**
     * What {@code Minecraft.disconnect()} puts up, which opening a save and connecting to a friend both call first. It is there for one
     * frame between two of ours, so Minecraft's panorama flashed through the light.
     */
    private static final class Leaving extends ProgressScreen {
        Leaving(boolean clearsAfterStop) {
            super(clearsAfterStop);
        }

        /** Minecraft's own render keeps its words and the way it closes; only what is behind them is ours. */
        @Override
        public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            cover(g, font, null);
        }
    }

    /** The world starts. Its percent are the few chunks around the spawn, and the hub is put down after them, so no number is shown. */
    private static final class Starting extends LevelLoadingScreen {
        Starting(StoringChunkProgressListener progress) {
            super(progress);
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            cover(g, font, null);
        }

        @Override
        public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {}
    }

    /** The land comes. It stays shut a little longer than Minecraft's, until what is around stands too. */
    private static final class Landing extends ReceivingLevelScreen {
        private final BooleanSupplier received;
        private final long opened = Util.getMillis();
        /** When the ground under the player stood, or 0. */
        private long ready;

        Landing(BooleanSupplier received, Reason reason) {
            super(received, reason);
            this.received = received;
        }

        @Override
        public void tick() {
            long now = Util.getMillis();
            if (ready == 0 && received.getAsBoolean()) ready = now;
            boolean stands = ready != 0 && (minecraft.levelRenderer.hasRenderedAllSections() || now - ready > LAND_MILLIS);
            if (stands || now - opened > STUCK_MILLIS) onClose();
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            cover(g, font, null);
            landed = Util.getMillis();
        }

        @Override
        public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {}
    }
}
