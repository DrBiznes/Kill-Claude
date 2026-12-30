package com.killclaude.rooms.content.fine_print.built.magic_lantern;

import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.content.fine_print.PaperBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * How a stage of The Magic Lantern works. It is the model of {@code docs/layers/fine_print/lantern_rooms.py}, in blocks: you look at
 * the screen from the lamp, x goes right, y up. A card has a pin and a few cells; at size s each cell is an s by s square, s times as
 * far from the pin. Its shadow is solid and sticks out from the screen as far as the strip you walk on is deep.
 *
 * <p>Across the stage, from the back: the screen at z 0, the strip from 1 to {@code deep}, a pane nobody passes, and then the house
 * with the cards on their rails and the lamp.
 */
public final class Shadows {
    private Shadows() {}

    public static final int[] SIZES = {1, 2, 4};
    /** Ticks between the push and the move: the new outline shows white for this long. */
    public static final int WARNING = 30;
    /**
     * From the screen: where the camera of the side view stands, where the first card hangs, where the rails end at the lamp, and the
     * front wall. Cards and lamp are behind the camera, or a card would hide its own shadow from it.
     */
    static final int CAMERA_Z = 18, CARDS_Z = 19, LAMP_Z = 31, FRONT_Z = 33;
    private static final float FOV = 70;
    /** How far up the picture the strip's floor lies: clear of the hotbar. */
    private static final double FLOOR_AT = 0.22;

    /** @param cells each as {dx, dy} from the pin, at size 1 */
    public record Card(String id, int px, int py, int[][] cells, int first) {
        Set<Long> shadow(int stop) {
            int s = SIZES[stop];
            Set<Long> out = new HashSet<>();
            for (int[] c : cells) for (int i = 0; i < s; i++) for (int j = 0; j < s; j++) out.add(key(px + c[0] * s + i, py + c[1] * s + j));
            return out;
        }
    }

    /**
     * Two plates in the screen, the small square at {@code y} and the big one over it. A shadow sticks out 3 towards the camera, which
     * stands before the middle: one that ends at the plates' edge hides them, so they keep a cell or two away from it, on its outer side.
     */
    public record Handle(int x, int y, String card) {}

    /**
     * One stage.
     *
     * @param x0,floor where its cell (0, 0) is in the level: the first block of the strip, and where feet are
     * @param door     how high the sill of the way out is, at the right
     */
    public record Stage(String id, int x0, int floor, int width, int height, int deep, List<Card> cards, List<Handle> handles, Set<Long> ledges, int door) {
        Card card(String id) {
            return cards.stream().filter(c -> c.id().equals(id)).findFirst().orElseThrow();
        }

        boolean has(int x, int y) {
            return x >= 0 && x < width - 1 && y >= 0 && y < height && !ledges.contains(key(x, y));
        }

        /** The middle of a cell's column on the strip, as a place of the level. */
        public Vec3 stand(int x, int y) {
            return new Vec3(x0 + x + 0.5, floor + y, 1 + deep / 2.0);
        }

        int pane() {
            return deep + 1;
        }
    }

    static long key(int x, int y) {
        return ((long) x << 32) ^ (y & 0xFFFFFFFFL);
    }

    static int kx(long key) {
        return (int) (key >> 32);
    }

    static int ky(long key) {
        return (int) key;
    }

    public static Set<Long> ledge(int x0, int x1, int y0, int y1) {
        Set<Long> out = new HashSet<>();
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) out.add(key(x, y));
        return out;
    }

    // ---- Written into the level --------------------------------------------------------------------------

    /** The cards at their first stops, the handles, and a handle on the floor by the way in that puts everything back. */
    static void author(Site site, Sculpt s, Stage st) {
        for (Card card : st.cards()) {
            cardBlocks(st, card, card.first()).forEach((at, state) -> s.set(at.getX(), at.getY(), at.getZ(), state));
            // Its rail, from the screen to the lamp.
            for (int z = CARDS_Z - 1 + (st.deep() - 3); z <= LAMP_Z; z++) s.set(st.x0() + card.px(), st.floor() + st.height() - 1, z, PaperBlocks.cane(Direction.Axis.Z));
        }
        blocks(st, Map.of()).forEach((cell, state) -> solid(s, st, kx(cell), ky(cell), state));
        for (Handle handle : st.handles()) {
            boolean rose = rose(handle.card());
            BlockPos smaller = new BlockPos(st.x0() + handle.x(), st.floor() + handle.y(), 0), bigger = smaller.above();
            s.set(smaller.getX(), smaller.getY(), smaller.getZ(), (rose ? PaperBlocks.SMALLER_ROSE : PaperBlocks.SMALLER_BLUE).get());
            s.set(bigger.getX(), bigger.getY(), bigger.getZ(), (rose ? PaperBlocks.BIGGER_ROSE : PaperBlocks.BIGGER_BLUE).get());
            site.interacts.add(new Site.Interact(st.id() + "_" + handle.card() + "_smaller_" + handle.x(), smaller, (live, player) -> push(live, st, handle.card(), -1)));
            site.interacts.add(new Site.Interact(st.id() + "_" + handle.card() + "_bigger_" + handle.x(), bigger, (live, player) -> push(live, st, handle.card(), 1)));
        }
        // The way through is by moving cards, which no drawing of the level shows: say that there is one.
        if (st.door() > 0) site.link(st.x0() + 2, st.floor(), 2, st.x0() + st.width() - 1, st.floor() + st.door(), 2);
        // To a handle up on a plank too. The others are pressed from the floor.
        for (Handle handle : st.handles()) if (st.ledges().contains(key(handle.x(), handle.y() - 1))) site.link(st.x0() + 2, st.floor(), 2, st.x0() + handle.x(), st.floor() + handle.y(), 2);
        if (!st.cards().isEmpty()) {
            BlockPos back = new BlockPos(st.x0() + back(st), st.floor() + 1, 0);
            s.set(back.getX(), back.getY(), back.getZ(), PaperBlocks.BACK.get());
            site.interacts.add(new Site.Interact(st.id() + "_back", back, (live, player) -> reset(live, st)));
        }
    }

    /** Which column the plate that puts all back is in. On the first stage it leaves room for the words beside the handle. */
    private static int back(Stage st) {
        return st.id().equals("hill") ? 0 : 2;
    }

    /** The first card of a stage is blue and the second rose: the edge of its shadow, and its handles. */
    private static boolean rose(String card) {
        return card.equals("b");
    }

    /** Every solid cell of a stage and its block, with the cards at these stops, or at their first ones. */
    private static Map<Long, BlockState> blocks(Stage st, Map<String, Integer> stops) {
        Map<Long, BlockState> out = new LinkedHashMap<>();
        for (Card card : st.cards()) {
            Set<Long> own = card.shadow(stops.getOrDefault(card.id(), card.first()));
            BlockState plain = (rose(card.id()) ? PaperBlocks.SHADOW_ROSE : PaperBlocks.SHADOW_BLUE).get().defaultBlockState();
            for (long cell : own) {
                int x = kx(cell), y = ky(cell);
                if (st.has(x, y)) out.put(cell, PaperBlocks.EdgedShadow.ends(plain, !own.contains(key(x, y + 1)), !own.contains(key(x, y - 1)), !own.contains(key(x + 1, y)), !own.contains(key(x - 1, y))));
            }
        }
        return out;
    }

    private static Map<Long, BlockState> blocks(LiveSite live, Stage st, Map<String, Integer> changed) {
        Map<String, Integer> stops = new LinkedHashMap<>();
        for (Card card : st.cards()) stops.put(card.id(), changed.containsKey(card.id()) ? changed.get(card.id()) : stop(live, st, card.id()));
        return blocks(st, stops);
    }

    /** What the shadows are called, written on them. Only where a stage has two that a hint tells apart. */
    private static final Map<String, String> NAMES = Map.of("tower:a", "wall", "tower:b", "tower", "chimney:a", "house", "chimney:b", "chimney");

    static void name(LiveSite live, Stage st) {
        for (Card card : st.cards()) {
            String word = NAMES.get(st.id() + ":" + card.id());
            if (word == null) continue;
            int s = SIZES[stop(live, st, card.id())], low = Integer.MAX_VALUE, high = 0, right = 0;
            for (int[] c : card.cells()) {
                low = Math.min(low, c[1]);
                high = Math.max(high, c[1]);
                right = Math.max(right, c[0]);
            }
            // On its lowest row, or in the middle of one that is only a post.
            double wide = (right + 1) * s, x = card.px() + wide / 2, y = card.py() + s * (right > 0 ? low + 0.5 : (low + high + 1) / 2.0);
            float size = (float) Math.max(3, Math.min(4, wide / (word.length() * 0.17)));
            // One that is longer than its shadow ends where that ends, and not over what is right of it.
            x -= Math.max(0, word.length() * 0.17 * size - wide) / 2;
            live.hide("lantern_" + st.id() + "_" + card.id());
            live.label("lantern_" + st.id() + "_" + card.id(), net.minecraft.network.chat.Component.translatable("killclaude.magic_lantern." + word), rose(card.id()) ? 0xFFA6CC : 0x8CC6FF,
                    new Vec3(st.x0() + x, st.floor() + y - 0.14 * size, 1 + st.deep() + 0.08), size);
        }
    }

    private static void solid(Sculpt s, Stage st, int x, int y, BlockState state) {
        for (int z = 1; z <= st.deep(); z++) s.set(st.x0() + x, st.floor() + y, z, state);
    }

    /**
     * The card itself in the house: its cells at size 1, nearer the lamp the bigger its shadow, and a rod up to its rail.
     * It is brown, since black card in a black house is not seen.
     */
    private static Map<BlockPos, BlockState> cardBlocks(Stage st, Card card, int stop) {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        int z = CARDS_Z + (st.deep() - 3) + stop * 4, top = 0;
        for (int[] c : card.cells()) {
            out.put(new BlockPos(st.x0() + card.px() + c[0], st.floor() + card.py() + c[1], z), PaperBlocks.CARD.get().defaultBlockState());
            if (c[0] == 0) top = Math.max(top, c[1]);
        }
        for (int y = st.floor() + card.py() + top + 1; y < st.floor() + st.height() - 1; y++) out.put(new BlockPos(st.x0() + card.px(), y, z), PaperBlocks.cane(Direction.Axis.Y));
        return out;
    }

    // ---- In a run ----------------------------------------------------------------------------------------

    public static int stop(LiveSite live, Stage st, String card) {
        return (Integer) live.memory().getOrDefault("lantern:" + st.id() + ":" + card, st.card(card).first());
    }

    private static boolean busy(LiveSite live, Stage st) {
        return live.memory().containsKey("lantern_busy:" + st.id());
    }

    /** One stop bigger or smaller. Nothing happens at the last stop, or while a card of this stage is on its way. */
    public static boolean push(LiveSite live, Stage st, String id, int by) {
        Card card = st.card(id);
        int from = stop(live, st, id), to = Math.max(0, Math.min(SIZES.length - 1, from + by));
        BlockPos at = new BlockPos(st.x0() + card.px(), st.floor() + 1, 1);
        if (to == from || busy(live, st)) {
            live.sound(at, SoundEvents.COPPER_TRAPDOOR_CLOSE, 1f, 0.6f);
            return false;
        }
        live.sound(at, SoundEvents.COPPER_TRAPDOOR_OPEN, 1.4f, by > 0 ? 0.8f : 1.2f);
        move(live, st, Map.of(id, to));
        return true;
    }

    /** Every card back to where it was when you came in. */
    public static void reset(LiveSite live, Stage st) {
        Map<String, Integer> to = new LinkedHashMap<>();
        for (Card card : st.cards()) if (stop(live, st, card.id()) != card.first()) to.put(card.id(), card.first());
        if (busy(live, st)) return;
        live.sound(new BlockPos(st.x0() + 1, st.floor() + 1, 1), SoundEvents.COPPER_TRAPDOOR_OPEN, 1.4f, 0.6f);
        // What was loose goes back too, once its shadow is under it again.
        if (to.isEmpty()) live.resetBodies(st.id() + "_");
        else {
            move(live, st, to);
            live.after(WARNING + 2, () -> live.resetBodies(st.id() + "_"));
        }
    }

    private static Set<Long> solid(LiveSite live, Stage st, Map<String, Integer> changed) {
        Set<Long> out = new HashSet<>();
        for (Card card : st.cards()) {
            int stop = changed.containsKey(card.id()) ? changed.get(card.id()) : stop(live, st, card.id());
            for (long cell : card.shadow(stop)) if (st.has(kx(cell), ky(cell))) out.add(cell);
        }
        return out;
    }

    private static void move(LiveSite live, Stage st, Map<String, Integer> to) {
        Map<Long, BlockState> was = blocks(live, st, Map.of()), then = blocks(live, st, to);
        Set<Long> old = was.keySet(), next = then.keySet();
        live.memory().put("lantern_busy:" + st.id(), true);
        // The new outline, white on the screen.
        List<BlockPos> marks = new ArrayList<>();
        for (long cell : next) {
            if (old.contains(cell) || plate(st, kx(cell), ky(cell))) continue;
            BlockPos at = new BlockPos(st.x0() + kx(cell), st.floor() + ky(cell), 0);
            marks.add(at);
            live.set(at, PaperBlocks.SCREEN_MARK.get().defaultBlockState());
        }
        live.after(WARNING, () -> {
            live.memory().remove("lantern_busy:" + st.id());
            for (BlockPos at : marks) live.set(at, PaperBlocks.SCREEN.get().defaultBlockState());
            for (Map.Entry<String, Integer> e : to.entrySet()) {
                Card card = st.card(e.getKey());
                cardBlocks(st, card, stop(live, st, card.id())).keySet().forEach(at -> live.set(at, Blocks.AIR.defaultBlockState()));
                live.memory().put("lantern:" + st.id() + ":" + card.id(), e.getValue());
            }
            for (Map.Entry<String, Integer> e : to.entrySet()) cardBlocks(st, st.card(e.getKey()), e.getValue()).forEach(live::set);
            for (long cell : old) if (!next.contains(cell)) cell(live, st, cell, Blocks.AIR.defaultBlockState());
            then.forEach((cell, state) -> {
                if (state != was.get(cell)) cell(live, st, cell, state);
            });
            name(live, st);
            lift(live, st, next);
            wake(live, st);
            BlockPos middle = new BlockPos(st.x0() + st.width() / 2, st.floor() + 4, 2);
            live.sound(middle, SoundEvents.BUNDLE_DROP_CONTENTS, 2f, 0.5f);
            live.sound(middle, SoundEvents.WOOL_PLACE, 2f, 0.6f);
        });
    }

    /** Whether a handle's plate is in the screen at this cell. */
    private static boolean plate(Stage st, int x, int y) {
        if (x == back(st) && y == 1) return true;
        for (Handle handle : st.handles()) if (handle.x() == x && (handle.y() == y || handle.y() + 1 == y)) return true;
        return false;
    }

    /** How this stage is seen: from the middle of the house, level, with the whole screen in the picture. In the level's coordinates. */
    public static com.killclaude.camera.SideZone zone(Stage st) {
        AABB strip = Site.box(st.x0(), st.floor() - 1, 1, st.x0() + st.width(), st.floor() + st.height(), st.pane());
        return com.killclaude.camera.SideZone.stage(strip, st.floor(), Direction.NORTH, CAMERA_Z + (st.deep() - 3) * 2 - 0.5, FOV, FLOOR_AT);
    }

    /** Whether a card of this stage is on its way. */
    public static boolean moving(LiveSite live, Stage st) {
        return busy(live, st);
    }

    private static void cell(LiveSite live, Stage st, long cell, BlockState state) {
        for (int z = 1; z <= st.deep(); z++) live.set(new BlockPos(st.x0() + kx(cell), st.floor() + ky(cell), z), state);
    }

    /** Who is where a shadow has come is set on top of it. */
    private static void lift(LiveSite live, Stage st, Set<Long> shadows) {
        AABB strip = live.site.world(Site.box(st.x0(), st.floor(), 1, st.x0() + st.width(), st.floor() + st.height(), 1 + st.deep()));
        for (LivingEntity one : live.level.getEntitiesOfClass(LivingEntity.class, strip, e -> e.isAlive() && !e.isSpectator() && !e.noPhysics)) {
            Vec3 local = one.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            int x = (int) Math.floor(local.x) - st.x0(), y = (int) Math.floor(local.y + 0.01) - st.floor(), from = y;
            while (y < st.height() && (blocked(st, shadows, x, y) || blocked(st, shadows, x, y + 1))) y++;
            if (y == from) continue;
            double top = live.site.origin.getY() + st.floor() + y;
            if (one instanceof ServerPlayer player) player.connection.teleport(one.getX(), top, one.getZ(), one.getYRot(), one.getXRot());
            else one.setPos(one.getX(), top, one.getZ());
            one.fallDistance = 0;
        }
    }

    /** Where somebody at this cell is once every card has stopped: up out of a shadow, then down onto what is under them. */
    public static int settle(LiveSite live, Stage st, int x, int y) {
        Set<Long> shadows = solid(live, st, Map.of());
        while (y < st.height() && (blocked(st, shadows, x, y) || blocked(st, shadows, x, y + 1))) y++;
        while (y > 0 && !blocked(st, shadows, x, y - 1)) y--;
        return y;
    }

    private static boolean blocked(Stage st, Set<Long> shadows, int x, int y) {
        return shadows.contains(key(x, y)) || st.ledges().contains(key(x, y));
    }

    /** Loose things that stood on a shadow notice that it has gone. */
    private static void wake(LiveSite live, Stage st) {
        for (Site.Body body : live.site.bodies.values()) {
            if (!body.id().startsWith(st.id() + "_")) continue;
            UUID id = live.bodyId(body.id());
            if (id != null) SableBridge.addVelocity(live.level, id, new Vec3(0, -0.4, 0));
        }
    }
}
