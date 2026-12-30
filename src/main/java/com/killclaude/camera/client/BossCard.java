package com.killclaude.camera.client;

import com.killclaude.client.hud.Fonts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * A boss's name, put down at the lower left when it stands (docs/CAMERA.md §4a). It stays a moment after the film,
 * when the player can move again. Without a film the name comes as one of Minecraft's titles.
 */
final class BossCard {
    private BossCard() {}

    private static final double SLAM = 0.16, STAYS = 2.2, FADES = 0.45;
    /** How long a name waits for its boss to turn up, in ticks. */
    private static final int WAIT_TICKS = 20;

    private static @Nullable Component name, sub;
    private static long since;
    private static int plain = -1, waited;

    /** With the picture. */
    static void show(Entity boss) {
        name = Fonts.display(name(boss));
        sub = sub(boss);
        since = System.nanoTime();
    }

    /** Without one: whoever skipped the film before it got to the name, or has boss intros off. */
    static void plain(int id) {
        plain = id;
        waited = 0;
    }

    static boolean showing() {
        return name != null;
    }

    static void reset() {
        name = sub = null;
        plain = -1;
    }

    static void tick(Minecraft mc) {
        if (plain < 0 || mc.level == null) return;
        Entity boss = mc.level.getEntity(plain);
        if (boss == null) {
            if (++waited > WAIT_TICKS) plain = -1;
            return;
        }
        plain = -1;
        mc.gui.setTimes(8, 45, 15);
        Component under = sub(boss);
        mc.gui.setSubtitle(under == null ? Component.empty() : under);
        mc.gui.setTitle(name(boss));
    }

    private static Component name(Entity boss) {
        return boss instanceof com.killclaude.camera.Filmed filmed ? filmed.filmName() : boss.getType().getDescription();
    }

    private static @Nullable Component sub(Entity boss) {
        ResourceLocation id = boss.getType().builtInRegistryHolder().key().location();
        String key = id.getNamespace() + ".boss." + (boss instanceof com.killclaude.camera.Filmed filmed ? filmed.filmId() : id.getPath()) + ".sub";
        return I18n.exists(key) ? Component.translatable(key) : null;
    }

    static void draw(GuiGraphics g) {
        if (name == null) return;
        Minecraft mc = Minecraft.getInstance();
        double t = (System.nanoTime() - since) / 1e9;
        if (t > STAYS + FADES || mc.options.hideGui) {
            if (t > STAYS + FADES) name = sub = null;
            return;
        }
        double in = View.easeOut(t / SLAM);
        int alpha = (int) (255 * Mth.clamp(Math.min(in, (STAYS + FADES - t) / FADES), 0, 1));
        if (alpha < 8) return;
        int wide = mc.font.width(name);
        // As big as fits in a third of the screen, and it comes down onto its place from bigger.
        float scale = (float) (Mth.clamp(g.guiWidth() * 0.36 / Math.max(1, wide), 1.5, 3) * (1 + 0.5 * (1 - in)));
        int x = Math.round(g.guiWidth() * 0.06f), y = Math.round(g.guiHeight() * 0.7f) - 24 - Math.round(9 * scale);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(mc.font, name, 0, 0, FastColor.ARGB32.color(alpha, 0xFFFFFF), true);
        g.pose().popPose();
        // A line that is drawn out under it, then what it was.
        int line = y + Math.round(9 * scale) + 2, length = (int) (Math.max(wide * scale, sub == null ? 0 : mc.font.width(sub)) * View.ease((t - 0.05) / 0.35));
        g.fill(x, line, x + length, line + 1, FastColor.ARGB32.color(alpha, 0xFFB03A));
        int under = (int) (alpha * View.ease((t - 0.25) / 0.3));
        if (sub != null && under >= 8) g.drawString(mc.font, sub, x, line + 5, FastColor.ARGB32.color(under, 0xE8DCC8), true);
    }
}
