package com.killclaude.client.loading;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.mixin.client.LoadingOverlayAccess;
import com.killclaude.mixin.client.NeoForgeOverlayAccess;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.loading.NeoForgeLoadingOverlay;
import org.jetbrains.annotations.Nullable;

/**
 * While the game's files load, where Minecraft shows Mojang's red screen. When the game starts, three logos go by as on a console: Mojang's old one
 * for a moment, the publisher's, then the studio's that made this, You're Absolutely Right! Games. The studio's stays for as long as
 * there is something left to load, with a thin bar under it once that takes longer than the logo would, and then goes dark and the menu comes
 * out of the dark. Later loads (new resource packs) have only the studio's screen. There is no loading screen of its own after the logos
 * (james, 2026-12-30).
 *
 * <p>Nothing here may need the game's own files: no font, no sprite, no translation. They are what is being loaded.
 */
public final class Startup extends LoadingOverlay {
    private static final int WHITE = 0xFFFFFFFF, IVORY = 0xFFFAF9F5, CLAY = 0xFFD97757, OAT = 0xFFE3DACC;
    /** When each logo gives way to the next, from the first frame. */
    private static final long MOJANG_END = 900, PUBLISHER_END = 2000, STUDIO_END = 4400;
    /** Each logo comes out of black and goes back into it. */
    private static final long FADE_MILLIS = 160;
    /** The menu comes out of the dark, and the bar comes in softly, only for a load that outlasts the logo. */
    private static final long OPEN_MILLIS = 600, BAR_FADE_MILLIS = 300;

    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();
    /** The logos go by once, when the game starts. */
    private static boolean played;

    private final Minecraft mc;
    private final ReloadInstance reload;
    private final Consumer<Optional<Throwable>> onFinish;
    /** What the screen we replaced would have tidied up at its end. */
    private final Runnable after;
    private final boolean logos;
    /** When the first frame was, when the load was seen to be done, and when the menu was let in; the last two -1 until then. */
    private long began, done = -1, opening = -1;
    private float progress;

    private Startup(Minecraft mc, ReloadInstance reload, Consumer<Optional<Throwable>> onFinish, Runnable after) {
        super(mc, reload, onFinish, false);
        this.mc = mc;
        this.reload = reload;
        this.onFinish = onFinish;
        this.after = after;
        logos = !played;
        played = true;
    }

    /** Ours in place of Minecraft's or NeoForge's, whenever the game is about to show one ({@code mixin/client/StartupOverlayMixin}). */
    public static @Nullable Overlay instead(@Nullable Overlay overlay) {
        if (!(overlay instanceof LoadingOverlay old) || overlay instanceof Startup) return overlay;
        LoadingOverlayAccess parts = (LoadingOverlayAccess) old;
        Runnable after = () -> {};
        if (old instanceof NeoForgeLoadingOverlay) {
            // NeoForge's first window, the one with the fox, hands over to this and is closed at the end.
            NeoForgeOverlayAccess early = (NeoForgeOverlayAccess) old;
            after = () -> {
                early.killclaude$meter().complete();
                early.killclaude$window().close();
            };
        }
        return new Startup(Minecraft.getInstance(), parts.killclaude$reload(), parts.killclaude$onFinish(), after);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        if (began == 0) began = now;
        long gone = now - began, logosEnd = logos ? STUDIO_END : 0;
        progress = Mth.clamp(progress * 0.95f + reload.getActualProgress() * 0.05f, 0, 1);
        int w = g.guiWidth(), h = g.guiHeight();

        if (opening != -1) {
            // The menu is there, and comes out of the dark.
            double open = (double) (now - opening) / OPEN_MILLIS;
            if (mc.screen != null) mc.screen.render(g, 0, 0, partialTick);
            g.flush();
            RenderSystem.clear(256, Minecraft.ON_OSX);
            black(g, w, h, 1 - Math.min(1, open));
            picture("opening", open > 0.4);
            if (open >= 1) {
                mc.setOverlay(null);
                after.run();
            }
            return;
        }

        if (gone < MOJANG_END) {
            g.fill(0, 0, w, h, WHITE);
            g.flush();
            logo(g, "mojang", 89, 90, 0.5, 0.55);
            black(g, w, h, edge(gone, 0, MOJANG_END));
            picture("mojang", gone > MOJANG_END / 2);
        } else if (gone < PUBLISHER_END) {
            g.fill(0, 0, w, h, WHITE);
            g.flush();
            logo(g, "publisher", 178, 52, 0.7, 0.4);
            black(g, w, h, edge(gone, MOJANG_END, PUBLISHER_END));
            picture("publisher", gone > (MOJANG_END + PUBLISHER_END) / 2);
        } else {
            // The studio's stays until the load is done, however long that is.
            long from = logos ? PUBLISHER_END : 0;
            if (done == -1 && reload.isDone() && gone >= logosEnd - FADE_MILLIS) done = now;
            g.fill(0, 0, w, h, IVORY);
            g.flush();
            logo(g, "studio", 160, 104, 0.8, 0.7);
            if (gone > logosEnd) bar(g, w, h, Math.min(1, (double) (gone - logosEnd) / BAR_FADE_MILLIS));
            black(g, w, h, Math.max(done == -1 ? 0 : (double) (now - done) / FADE_MILLIS, 1 - (double) (gone - from) / FADE_MILLIS));
            picture("studio", gone > from + (STUDIO_END - PUBLISHER_END) / 2);
            picture("bar", gone > logosEnd + BAR_FADE_MILLIS);
        }

        if (done != -1 && now - done >= FADE_MILLIS) {
            opening = Util.getMillis(); // Before the callback, which may come back here.
            try {
                reload.checkExceptions();
                onFinish.accept(Optional.empty());
            } catch (Throwable problem) {
                onFinish.accept(Optional.of(problem));
            }
            // Asked again: what opened may have set the gui scale (the first-time setup does), and then w and h are the old one's.
            if (mc.screen != null) mc.screen.init(mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        }
    }

    /** The menu robot keeps a picture of each part: build/selftest/menu/screenshots/startup_*.png. */
    private static final boolean PICTURES = Boolean.getBoolean("killclaude.dev.menuSelfTest");
    private static final java.util.Set<String> TAKEN = new java.util.HashSet<>();

    private void picture(String name, boolean now) {
        if (PICTURES && now && TAKEN.add(name)) Screenshot.grab(mc.gameDirectory, "startup_" + name + ".png", mc.getMainRenderTarget(), text -> {});
    }

    /** How black a logo is at this moment of its time: 1 at both ends, 0 between. */
    private static double edge(long gone, long from, long to) {
        return Math.max(0, 1 - (double) Math.min(gone - from, to - gone) / FADE_MILLIS);
    }

    private static void black(GuiGraphics g, int w, int h, double share) {
        if (share <= 0) return;
        g.fill(0, 0, w, h, (int) (Math.min(1, share) * 255) << 24);
        g.flush();
    }

    /**
     * One of our pictures in the middle, as large as these shares of the window allow. It is pixel art, so it grows only by whole numbers
     * of the screen's own pixels.
     */
    private void logo(GuiGraphics g, String name, int texW, int texH, double ofWidth, double ofHeight) {
        ResourceLocation texture = texture(name);
        if (texture == null) return;
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        int size = Math.max(1, (int) Math.min(w * ofWidth / texW, h * ofHeight / texH));
        float toPixels = (float) (1 / mc.getWindow().getGuiScale());
        g.pose().pushPose();
        g.pose().scale(toPixels, toPixels, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(texture, (w - texW * size) / 2, (h - texH * size) / 2, texW * size, texH * size, 0, 0, texW, texH, texW, texH);
        RenderSystem.disableBlend();
        g.pose().popPose();
    }

    /** Thin, under the logo, in the logo's own colours: only a load that outlasts the logo shows it. @param shown 0 to 1, as it comes in */
    private void bar(GuiGraphics g, int w, int h, double shown) {
        int wide = Math.min(120, w - 80), x = (w - wide) / 2, y = h - Math.max(18, h / 9), alpha = (int) (shown * 255) << 24;
        g.fill(x, y, x + wide, y + 2, alpha | OAT & 0xFFFFFF);
        g.fill(x, y, x + Math.round(wide * progress), y + 2, alpha | CLAY & 0xFFFFFF);
        g.flush();
    }

    /** Straight out of the mod's own files: the game cannot find them for us yet. */
    private static @Nullable ResourceLocation texture(String name) {
        if (TEXTURES.containsKey(name)) return TEXTURES.get(name);
        ResourceLocation id = null;
        try (InputStream in = Startup.class.getResourceAsStream("/assets/killclaude/textures/gui/loading/" + name + ".png")) {
            if (in == null) throw new IOException("not in the mod");
            DynamicTexture texture = new DynamicTexture(NativeImage.read(in));
            id = KcIds.id("loading_" + name);
            Minecraft.getInstance().getTextureManager().register(id, texture);
        } catch (IOException | RuntimeException e) {
            KillClaude.LOGGER.warn("Could not load the logo '{}'", name, e);
        }
        TEXTURES.put(name, id);
        return id;
    }
}
