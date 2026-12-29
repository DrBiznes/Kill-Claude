package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.client.SpeechBubble;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.rooms.content.hub.HubKeepers;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.world.hub.study.client.Holo;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Keepers this player has freed, each with a corner of their world round them. They greet whoever comes near and say
 * something else every time. Another world's things are one line in {@link #THINGS}, its lines {@code killclaude.keeper.<world>.<n>}.
 */
final class KeepersCorner {
    private KeepersCorner() {}

    private static final double SEEN_FROM = 40, HEARD_FROM = 3.6;
    private static final int SAYS_FOR = 110, WAITS = 50;

    /** On their left, on their right, and on top of those two. */
    private record Things(Block left, Block onLeft, Block right, Block onRight) {}

    private static final Map<String, Things> THINGS = Map.of(
            // The garden, and the cup of tea that has gone cold.
            "terraces", new Things(Blocks.MOSS_BLOCK, Blocks.PINK_TULIP, Blocks.CHERRY_PLANKS, Blocks.FLOWER_POT),
            "sandbox", new Things(Blocks.SAND, Blocks.DEAD_BUSH, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE_WALL),
            // A bit of the snow that will not thaw, and a lamp in the window.
            "cold_storage", new Things(Blocks.SNOW_BLOCK, Blocks.LANTERN, Blocks.SPRUCE_PLANKS, Blocks.FLOWER_POT),
            "cache", new Things(Blocks.PRISMARINE_BRICKS, Blocks.SEA_PICKLE, Blocks.DARK_OAK_PLANKS, Blocks.GOLD_BLOCK),
            // A shelf of its own to sleep on, and the lamp left on.
            "fine_print", new Things(Blocks.BOOKSHELF, Blocks.LANTERN, Blocks.BIRCH_PLANKS, Blocks.CANDLE),
            // Red earth from beside the line, and a lamp for the night train.
            "frontier", new Things(Blocks.RED_SAND, Blocks.DEAD_BUSH, Blocks.SPRUCE_PLANKS, Blocks.LANTERN));
    /** Still in boxes. */
    private static final Things OTHERS = new Things(Blocks.BARREL, Blocks.CANDLE, Blocks.CRAFTING_TABLE, Blocks.AIR);

    private static final class Talk {
        /** The next line, and since when this one is said. Before that they have said nothing. */
        int next, since = -1;
    }

    private static final Map<String, Talk> TALK = new HashMap<>();
    private static int ticks;

    static void tick() {
        ticks++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || HubLayout.of(mc.level) != HubLayout.LAND) return;
        List<Layer> home = home();
        // Only the nearest one talks.
        String nearest = null;
        double best = HEARD_FROM;
        for (int i = 0; i < home.size(); i++) {
            double far = Vec3.atBottomCenterOf(HubLayout.LAND.world(spot(i, home.size()))).distanceTo(mc.player.position());
            if (far < best) {
                best = far;
                nearest = home.get(i).id();
            }
        }
        for (Layer layer : home) {
            Talk talk = TALK.computeIfAbsent(layer.id(), id -> new Talk());
            boolean here = layer.id().equals(nearest);
            if (talk.since >= 0 && ticks - talk.since < SAYS_FOR + (here ? WAITS : 0)) continue;
            talk.since = here ? ticks : -1;
            if (here) talk.next++;
        }
    }

    /** The worlds whose Keeper is free, in the game's order. */
    private static List<Layer> home() {
        Worlds mine = MyProfile.get(Worlds.PART);
        return Layers.ALL.stream().filter(layer -> mine.hasBeaten(layer.id())).limit(HubKeepers.SPOTS.size()).toList();
    }

    /** With a place free between two as long as there is room. */
    private static BlockPos spot(int i, int many) {
        return HubKeepers.SPOTS.get(many <= (HubKeepers.SPOTS.size() + 1) / 2 ? 2 * i : i);
    }

    static void render(Holo h, MultiBufferSource.BufferSource buffers, Vec3 camera, float partial) {
        if (!KeepsakesClient.near(HubKeepers.MIDDLE, camera, SEEN_FROM)) return;
        Minecraft mc = Minecraft.getInstance();
        List<Layer> home = home();
        for (int i = 0; i < home.size(); i++) {
            BlockPos spot = HubLayout.LAND.world(spot(i, home.size())), middle = HubLayout.LAND.world(HubKeepers.MIDDLE);
            if (mc.level.isEmptyBlock(spot.below())) continue;
            String world = home.get(i).id();
            Vec3 at = Vec3.atBottomCenterOf(spot), in = Vec3.atBottomCenterOf(middle).subtract(at).multiply(1, 0, 1).normalize(), right = new Vec3(-in.z, 0, in.x);
            int light = KeepsakesClient.light(spot);
            Things things = THINGS.getOrDefault(world, OTHERS);
            thing(h, buffers, things.left(), things.onLeft(), at.subtract(right.scale(1.05)), light);
            thing(h, buffers, things.right(), things.onRight(), at.add(right.scale(1.05)), light);
            Mob keeper = KeepsakesClient.FIGURES.of("keeper_" + world, EnemyEntities.KEEPER);
            if (keeper == null) continue;
            Vec3 to = mc.player.position().distanceTo(at) < 6 ? mc.player.position().subtract(at) : in;
            Figures.draw(keeper, at, Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z))), 1.2f, partial, h.pose, buffers, camera, light);
            Talk talk = TALK.get(world);
            if (talk == null || talk.since < 0 || ticks - talk.since > SAYS_FOR) continue;
            buffers.endBatch();
            h.still(at);
            SpeechBubble.draw(keeper, keeper.getBbHeight() * 1.2, line(world, talk.next), ticks - talk.since + partial, partial, h.pose, buffers, mc.getEntityRenderDispatcher(), mc.font);
            h.end();
        }
        buffers.endBatch();
    }

    private static String line(String world, int n) {
        String from = "killclaude.keeper." + (I18n.exists("killclaude.keeper." + world + ".1") ? world : "any") + ".";
        int many = 1;
        while (I18n.exists(from + (many + 1))) many++;
        return I18n.get(from + (1 + Math.floorMod(n - 1, many)));
    }

    /** Small, on the boards beside them. */
    private static void thing(Holo h, MultiBufferSource buffers, Block below, Block on, Vec3 at, int light) {
        float size = 0.7f;
        KeepsakesClient.block(h, buffers, below.defaultBlockState(), at, size, size, light);
        if (on != Blocks.AIR) KeepsakesClient.block(h, buffers, on.defaultBlockState(), at.add(0, size, 0), size, size, light);
    }
}
