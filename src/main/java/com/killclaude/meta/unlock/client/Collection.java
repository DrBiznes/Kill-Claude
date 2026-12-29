package com.killclaude.meta.unlock.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.items.ItemText;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.meta.unlock.Catalogue;
import com.killclaude.meta.unlock.Catalogue.Section;
import com.killclaude.meta.unlock.Catalogue.Shown;
import com.killclaude.meta.unlock.Unlocked;
import com.killclaude.meta.unlock.Unlocks;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubStorage;
import com.killclaude.rooms.content.hub.HubStorage.Aisle;
import com.killclaude.rooms.content.hub.HubStorage.Face;
import com.killclaude.world.hub.study.client.Holo;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

/**
 * What hangs in the great hall (docs/UNLOCKS.md): every item of the game, for each player their own. What they have shows itself, and what
 * it does when they look at it. Of the rest there is only a gray shape, and what to do for it.
 */
final class Collection {
    private Collection() {}

    private static final double SEEN_FROM = 40, READ_FROM = 8;
    private static final int GRAY = 0xFF8A8883;

    /** One item where it hangs. {@code cell} is how much of a block it may fill. */
    private record Spot(Shown shown, ItemStack stack, Face wall, Vec3 at, double cell) {}

    private static @Nullable List<Spot> spots;
    private static @Nullable Shadow shadow;

    private static Aisle aisle(Section section) {
        return Aisle.values()[section.ordinal()];
    }

    private static List<Spot> spots() {
        if (spots != null) return spots;
        List<Spot> out = new ArrayList<>();
        for (Section section : Section.values()) {
            List<Shown> all = Catalogue.of(section);
            List<HubStorage.Slot> where = aisle(section).slots(all.size());
            for (int i = 0; i < all.size(); i++) out.add(new Spot(all.get(i), all.get(i).stack().get(), where.get(i).face(), HubLayout.LAND.world(where.get(i).at()), aisle(section).cell(all.size())));
        }
        return spots = out;
    }

    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || HubLayout.of(mc.level) != HubLayout.LAND) return;
        Vec3 camera = event.getCamera().getPosition(), middle = HubLayout.LAND.world(HubStorage.MIDDLE);
        if (middle.distanceToSqr(camera) > SEEN_FROM * SEEN_FROM) return;
        Unlocked mine = MyProfile.get(Unlocked.PART);
        Holo h = new Holo(event.getPoseStack(), mc.renderBuffers().bufferSource(), camera);
        if (shadow == null) shadow = new Shadow();
        Spot aimed = aimed(camera, new Vec3(event.getCamera().getLookVector()));
        for (Spot spot : spots()) hang(h, spot, mine.has(spot.shown().id()), spot == aimed);
        h.flush();
        shadow.endBatch();
        // A gun leaves the light of the inventory behind.
        Lighting.setupLevel();
        // An aisle's name and count hang over its end wall, for whoever stands in it (ROOM_KIT §4c).
        Vec3 feet = mc.player == null ? camera : mc.player.position();
        for (Section section : Section.values()) {
            Aisle aisle = aisle(section);
            if (!aisle.near(feet.subtract(Vec3.atLowerCornerOf(HubLayout.LAND.origin())))) continue;
            List<Shown> all = Catalogue.of(section);
            Face end = aisle.end();
            Vec3 over = HubLayout.LAND.world(end.middle()).add(end.faces().getStepX() * 0.15, HubStorage.ROWS + 0.75, end.faces().getStepZ() * 0.15);
            title(h, over, end.faces().toYRot(), Component.translatable("killclaude.unlock.section." + section.name().toLowerCase(Locale.ROOT)),
                    (int) all.stream().filter(shown -> mine.has(shown.id())).count(), all.size());
        }
        h.flush();
        if (aimed != null) {
            card(h, aimed, mine);
            h.flush();
        }
    }

    /** What the player looks at: the nearest one their look passes through. */
    private static @Nullable Spot aimed(Vec3 camera, Vec3 look) {
        Spot best = null;
        double near = READ_FROM;
        for (Spot spot : spots()) {
            Vec3 out = Vec3.atLowerCornerOf(spot.wall().faces().getNormal());
            double toward = look.dot(out);
            if (toward > -0.05) continue;
            double t = spot.at().subtract(camera).dot(out) / toward;
            Vec3 off = camera.add(look.scale(t)).subtract(spot.at());
            if (t <= 0 || t > near || Math.max(Math.abs(off.y), Math.max(Math.abs(off.x), Math.abs(off.z))) > 0.5 * spot.cell()) continue;
            near = t;
            best = spot;
        }
        return best;
    }

    private static void hang(Holo h, Spot spot, boolean mine, boolean aimed) {
        Minecraft mc = Minecraft.getInstance();
        int edge = mine ? 0xFF000000 | spot.shown().tier().color : aimed ? GRAY : 0xFF4D4C48;
        h.still(spot.at());
        h.pose.mulPose(Axis.YP.rotationDegrees(-spot.wall().faces().toYRot()));
        float cell = (float) spot.cell();
        h.pose.scale(cell, cell, cell);
        h.panel(-0.42, -0.42, 0.42, 0.42, 0.02, edge);
        float size = aimed ? 0.76f : 0.64f;
        h.pose.translate(0, 0, 0.12);
        // Flat, as in the inventory: that is how people know them, and it is the clearest shape.
        h.pose.scale(size, size, size * 0.3f);
        var buffers = mine ? mc.renderBuffers().bufferSource() : shadow;
        mc.getItemRenderer().renderStatic(spot.stack(), ItemDisplayContext.GUI, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, h.pose, buffers, mc.level, 0);
        h.end();
    }

    private static void title(Holo h, Vec3 at, float yaw, Component name, int have, int all) {
        h.still(at);
        h.pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        h.text(name, 0, 0.2, 0, 0.36, Ui.IVORY);
        h.text(Component.translatable("killclaude.unlock.total", have, all), 0, -0.16, 0, 0.26, have == all ? Ui.HEALTH : Ui.CLAY_LIGHT);
        h.end();
    }

    /** What an item says about itself. Guns are all the same item, so theirs is under the build's name. */
    static List<Component> words(Shown shown) {
        List<Component> out = new ArrayList<>();
        for (String key : new String[] {"item.killclaude." + shown.id() + ".desc", "item.killclaude." + shown.id() + ".more", "item.killclaude." + shown.id() + ".big", "item.killclaude." + shown.id() + ".stack", "killclaude.gun." + shown.id() + ".desc", "killclaude.gun." + shown.id() + ".lore"}) {
            if (I18n.exists(key)) out.add(ItemText.line(key));
        }
        return out;
    }

    /** Above what they look at, or below it if that is high up. */
    private static void card(Holo h, Spot spot, Unlocked mine) {
        Shown shown = spot.shown();
        boolean have = mine.has(shown.id());
        Unlocks.Goal goal = Unlocks.goal(shown.id());
        double wide = 2.3, line = 0.115;
        Component head = have ? shown.name() : Component.translatable("killclaude.unlock.hidden");
        List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
        if (have) for (Component words : words(shown)) lines.addAll(h.split(words, wide - 0.2, line));
        else if (goal != null) lines.addAll(h.split(goal.hint(), wide - 0.2, line));
        boolean counts = !have && goal != null && goal.times() > 1;
        // What it was earned by, or is to be: the same name as in the list of achievements.
        boolean named = goal != null;
        // Every row has a height of its own, and the card is their sum: nothing is placed by eye, so nothing can lie on another row.
        double high = 2 * PAD + HEAD + (have ? SMALL : 0) + (named ? SMALL : 0) + (lines.isEmpty() ? 0 : 0.05 + lines.size() * (line + 0.035)) + (counts ? SMALL + BAR : 0);
        Vec3 out = Vec3.atLowerCornerOf(spot.wall().faces().getNormal());
        double floor = HubLayout.LAND.world(HubStorage.MIDDLE).y;
        double base = spot.at().y - floor > 2 ? -0.55 - high : 0.55;
        // Beside a corner it moves towards the middle, or the other wall cuts it off.
        Vec3 off = spot.at().subtract(HubLayout.LAND.world(spot.wall().middle()));
        double most = Math.max(0, spot.wall().wide() / 2.0 - wide / 2 - 0.1);
        off = new Vec3(Math.clamp(off.x, -most, most) - off.x, base, Math.clamp(off.z, -most, most) - off.z);
        h.facing(spot.at().add(out.scale(0.55)).add(off));
        // Twice as dark as other boxes: there are more items right behind it.
        h.sheet(-wide / 2, 0, wide / 2, high, -0.004, 0xB41F1E1D);
        h.panel(-wide / 2, 0, wide / 2, high, 0, have ? 0xFF000000 | shown.tier().color : GRAY);
        h.flush();
        // From the top down. A row's text stands in the middle of its height.
        double y = high - PAD;
        y -= HEAD;
        fitted(h, head, y + HEAD / 2, 0.19, wide, have ? Ui.IVORY : GRAY);
        if (have) {
            y -= SMALL;
            fitted(h, Component.translatable("killclaude.tier." + shown.tier().name().toLowerCase(Locale.ROOT)), y + SMALL / 2, 0.1, wide, Ui.OAT_DARK);
        }
        if (named) {
            y -= SMALL;
            fitted(h, Unlocks.title(shown.id()), y + SMALL / 2, 0.1, wide, Ui.CLAY_LIGHT);
        }
        if (!lines.isEmpty()) y -= 0.05;
        for (var words : lines) {
            y -= line + 0.035;
            h.line(words, y + (line + 0.035) / 2, 0.01, line, Ui.IVORY);
        }
        if (counts) {
            int done = Math.min(goal.times(), mine.count(goal.deed()));
            y -= SMALL;
            h.text(Component.translatable("killclaude.unlock.progress", done, goal.times()), 0, y + SMALL / 2, 0.01, 0.1, Ui.CLAY_LIGHT);
            y -= BAR;
            h.sheet(-0.8, y + 0.03, 0.8, y + 0.07, 0.01, Ui.SLATE_3);
            if (done > 0) h.sheet(-0.8, y + 0.03, -0.8 + 1.6 * done / goal.times(), y + 0.07, 0.012, Ui.CLAY);
        }
        h.end();
    }

    /** The heights of a card's rows, in blocks: its edge, the name, a small row, and the bar. */
    private static final double PAD = 0.09, HEAD = 0.26, SMALL = 0.15, BAR = 0.1;

    /** One row of a card, in its middle, and smaller if it is longer than the card is wide. */
    private static void fitted(Holo h, Component text, double middle, double size, double wide, int colour) {
        double fits = Math.min(size, size * (wide - 0.2) / Math.max(1e-6, h.width(text, size)));
        // A row's glyphs reach from 0.55 of their size under the given height to 0.45 over it.
        h.text(text, 0, middle + fits * 0.05, 0.01, fits, colour);
    }
}
