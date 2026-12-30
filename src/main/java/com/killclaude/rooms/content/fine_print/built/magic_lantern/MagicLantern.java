package com.killclaude.rooms.content.fine_print.built.magic_lantern;

import static com.killclaude.rooms.content.fine_print.built.magic_lantern.Shadows.ledge;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.content.fine_print.built.magic_lantern.Shadows.Card;
import com.killclaude.rooms.content.fine_print.built.magic_lantern.Shadows.Handle;
import com.killclaude.rooms.content.fine_print.built.magic_lantern.Shadows.Stage;
import com.killclaude.rooms.content.fine_print.PaperBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.WoolStand;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Magic Lantern (docs/layers/fine_print/MAGIC_LANTERN.md). Six stages in a row, each a step higher than the last: the way out of
 * one is high on its right wall, and that height is the next one's floor. Rooms 1, 3 and 5 are the solved ones of
 * {@code docs/layers/fine_print/lantern_rooms.py}, cell for cell.
 */
public final class MagicLantern {
    private MagicLantern() {}

    public static final String ID = "magic_lantern";
    public static final BlockPos ORIGIN = new BlockPos(2048, 112, -800);
    static final int FEET = 1;
    /** For the playground: the stage the next party to come is put on, by its id. */
    static volatile String startAt;

    public static final Wings.Wing WING = new Wings.Wing(
            ID,
            MagicLantern::build,
            EnemyEntities.TALL_TALE.id(),
            Blocks.BLACK_WOOL,
            0x2B2833,
            "A house of black card with a lamp, a white screen and paper cards on rails between them. You walk on a narrow strip in front of the screen, and the shadows on it are solid ledges. Handles move a card nearer the lamp or away: its shadow gets bigger or smaller, one stop a push, after a second in which the new outline shows white. Whoever stands where a shadow comes is lifted on top of it; what stood on a shadow that goes, falls. Boss: Tall Tale, a wolf's shadow that is huge next to the lit lamp and cannot be hurt; switch to the other lamp while it stands there and it is a puppy for six seconds.");

    /** Black card, and brown where there is a fight. */
    private static final Look HOUSE = new Look() {
        {
            floor = Mix.of(PaperBlocks.CARD.get());
            base = course = frieze = body = dark = Mix.of(PaperBlocks.CARD_BLACK.get());
            border = Mix.of(PaperBlocks.CARD.get());
            ceiling = roof = cover = Mix.of(PaperBlocks.CARD_BLACK.get());
            pier = under = fill = rock = Mix.of(PaperBlocks.CARD_BLACK.get());
            rim = Mix.of(PaperBlocks.BAND.get());
            deck = Mix.of(PaperBlocks.CARD.get());
            deckRim = Mix.of(PaperBlocks.BAND.get());
            light = PaperBlocks.SHADE.get().defaultBlockState();
            beam = shaft = jamb = stand = PaperBlocks.cane(Direction.Axis.Y);
            foot = head = frame = PaperBlocks.BAND.get().defaultBlockState();
            step = stair = Blocks.BIRCH_STAIRS;
            slab = Blocks.BIRCH_SLAB;
            heads = false;
        }
    };

    private static int[][] cells(int... xy) {
        int[][] out = new int[xy.length / 2][];
        for (int i = 0; i < out.length; i++) out[i] = new int[] {xy[i * 2], xy[i * 2 + 1]};
        return out;
    }

    @SafeVarargs
    private static Set<Long> all(Set<Long>... sets) {
        Set<Long> out = new HashSet<>();
        for (Set<Long> set : sets) out.addAll(set);
        return out;
    }

    // The stages. Each begins where the last one's door is.
    public static final Stage HILL = new Stage("hill", 0, FEET, 26, 16, 3,
            List.of(new Card("a", 7, 0, cells(0, 1, 1, 1, 2, 1), 2)),
            // Beside the shadow's left end, in reach from the floor and from on top of it at both sizes: no run is asked for.
            List.of(new Handle(5, 1, "a")),
            all(ledge(21, 21, 7, 9), ledge(19, 20, 7, 7)), 6);
    /** A fight. Two rows of shadow, one over the other end of the stage, and crates on top of them. */
    public static final Stage BOXING = new Stage("boxing", 26, FEET + 6, 26, 16, 3,
            List.of(new Card("a", 3, 0, cells(0, 1, 1, 1, 2, 1), 2), new Card("b", 22, 0, cells(-1, 1, -2, 1, -3, 1), 1)),
            List.of(new Handle(0, 0, "a"), new Handle(24, 0, "b")),
            Set.of(), 0);
    public static final Stage TOWER = new Stage("tower", 52, FEET + 6, 26, 16, 3,
            List.of(new Card("a", 16, 0, cells(0, 1, 1, 1), 2), new Card("b", 10, 0, cells(0, 2, 1, 2), 2)),
            List.of(new Handle(7, 1, "a"), new Handle(8, 1, "b")),
            ledge(17, 17, 6, 9), 9);
    /** The prompter's box: no screen to walk on, and you may go to the front. */
    public static final Stage BOX = new Stage("box", 78, FEET + 15, 12, 9, 3, List.of(), List.of(), Set.of(), 0);
    public static final Stage CHIMNEY = new Stage("chimney", 90, FEET + 15, 26, 16, 3,
            List.of(new Card("a", 14, 0, cells(0, 1, 1, 1, 0, 2), 2), new Card("b", 11, 2, cells(0, 1, 0, 2), 1)),
            List.of(new Handle(8, 1, "b"), new Handle(20, 1, "a"), new Handle(12, 3, "a")),
            all(ledge(16, 16, 7, 10), ledge(12, 13, 2, 2)), 9);
    public static final Stage BIG = new Stage("big", 116, FEET + 24, 44, 18, 5, List.of(), List.of(), Set.of(), 0);
    static final List<Stage> STAGES = List.of(HILL, BOXING, TOWER, BOX, CHIMNEY, BIG);

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x3A61C1A27E21L);
        site.mapInside = true;
        site.biome = Biomes.BIRCH_FOREST;
        Sculpt s = site.sculpt;
        s.look = HOUSE;

        Halls.lobby(site, s, -22, 2, FEET, Direction.EAST, null);
        for (int i = 0; i < STAGES.size(); i++) shell(s, STAGES.get(i), i == 0 ? null : STAGES.get(i - 1), i == STAGES.size() - 1);
        Halls.corridor(s, -12, 2, 0, 2, FEET);
        for (Stage st : STAGES) Shadows.author(site, s, st);

        boxing(site, s);
        box(site, s);
        TallStage.build(site, s, BIG);
        outside(s);
        // One step a stage, so that the line under the minimap says what this room wants.
        site.hints(ID)
                .step("hill", live -> !live.facts().has(ID, "hill"))
                .step("boxing", live -> !live.isCleared("boxing"))
                .step("tower", live -> !live.facts().has(ID, "tower"))
                .step("chimney", live -> !live.facts().has(ID, "chimney"))
                .step("boss", live -> !live.isCleared("boss"))
                .step("wool", live -> true);

        // Every stage with a screen is seen from the side.
        for (Stage st : STAGES) if (st != BOX) site.sides.add(Shadows.zone(st));
        // The first handle says what its two plates do. After it the squares are enough, and where there are two cards each pair says whose it is.
        Handle first = HILL.handles().get(0);
        site.onSetup.add(live -> {
            sign(live, HILL, "smaller", first.x() - 1.1, first.y() + 0.25);
            sign(live, HILL, "bigger", first.x() - 1.1, first.y() + 1.25);
            for (Handle handle : TOWER.handles()) sign(live, TOWER, handle.card().equals("a") ? "wall" : "tower", handle.card().equals("a") ? handle.x() - 0.1 : handle.x() + 0.6, handle.y() + 2.1);
            for (Handle handle : CHIMNEY.handles()) if (handle.y() == 1) sign(live, CHIMNEY, handle.card().equals("a") ? "house" : "chimney", handle.card().equals("a") ? handle.x() + 1.9 : handle.x() - 1.2, handle.y() + 0.75);
            watch(live);
        });
        for (Stage st : STAGES) site.arrival(st.id(), st.x0() + 2.5, st.floor(), 2.5, -90);

        site.arrival("boss", BIG.x0() + 2.5, BIG.floor(), 3.5, -90);
        site.camera("far", -40, 30, 75, 70, 14, 0)
                .camera("far_end", 215, 44, 70, 130, 26, 0)
                .camera("hill", 4, FEET + 3, 14, 13, FEET + 5, 0)
                .camera("boxing", 30, BOXING.floor() + 3, 14, 39, BOXING.floor() + 5, 0)
                .camera("tower", 56, TOWER.floor() + 3, 14, 65, TOWER.floor() + 6, 0)
                .camera("box", 80, BOX.floor() + 2, 3, 89, BOX.floor() + 3, 10)
                .camera("chimney", 94, CHIMNEY.floor() + 3, 14, 103, CHIMNEY.floor() + 6, 0)
                .camera("big", 122, BIG.floor() + 4, 15, 138, BIG.floor() + 6, 0)
                .camera("strip", 2, FEET + 2, 2, 20, FEET + 5, 2);
        return site;
    }

    /**
     * A stage's room: screen at the back, the strip, a pane, and the house with its lamp. Solid card below, down to the page, so the
     * rooms stand as steps.
     */
    private static void shell(Sculpt s, Stage st, Stage before, boolean last) {
        BlockState black = PaperBlocks.CARD_BLACK.get().defaultBlockState(), card = PaperBlocks.CARD.get().defaultBlockState(), pale = PaperBlocks.CARD_PALE.get().defaultBlockState(),
                band = PaperBlocks.BAND.get().defaultBlockState();
        int x0 = st.x0(), x1 = st.x0() + st.width() - 1, f = st.floor(), top = f + st.height(), front = Shadows.FRONT_Z + (st.deep() - 3);
        boolean open = st.cards().isEmpty() && st.deep() == 3;
        for (int x = x0; x <= x1; x++) for (int z = -2; z <= front; z++) {
            for (int y = FEET - 3; y < f - 1; y++) s.set(x, y, z, black);
            boolean strip = z >= 1 && z <= st.deep();
            s.set(x, f - 1, z, strip || open && z > 0 && z < front ? card : black);
            for (int y = f; y < top; y++) {
                BlockState put = Sculpt.AIR;
                if (z < 0 || z == front) put = black;
                else if (z == 0) put = open ? black : PaperBlocks.SCREEN.get().defaultBlockState();
                else if (z == st.pane() && !open) put = Blocks.BARRIER.defaultBlockState();
                // The wall at the right: under the door's sill it is a ledge, over the door it is the house.
                // The way out is what you look for: a brass sill, and a lit lintel over it.
                else if (x == x1 && !last && (!strip || y < f + st.door() || y > f + st.door() + 3))
                    put = !strip ? black : y == f + st.door() - 1 && st.door() > 0 ? band : y < f + st.door() ? pale : y == f + st.door() + 4 ? PaperBlocks.SHADE.get().defaultBlockState() : black;
                else if (x == x0 && before == null && !(strip && y <= f + 3)) put = black;
                s.set(x, y, z, put);
            }
            s.set(x, top, z, x == x0 || x == x1 || z == -2 || z == front ? band : black);
        }
        // The footlights, so that the pane has an edge you see.
        if (!open) for (int x = x0; x < x1; x++) if (s.v.get(x, f - 1, st.pane()) != null) s.set(x, f - 1, st.pane(), x % 4 == 1 ? PaperBlocks.SHADE.get().defaultBlockState() : band);
        for (long cell : st.ledges()) for (int z = 1; z <= st.deep(); z++) s.set(x0 + Shadows.kx(cell), f + Shadows.ky(cell), z, pale);
        // The lamp on its stand, in the middle of the house.
        if (!open && st.deep() == 3) lamp(s, x0 + st.width() / 2, f, f + 6, Shadows.LAMP_Z + 1);
    }

    /** Which stage the party has come to, for the goals. And once, when the first of them walks onto the first stage, the card shows what it does. */
    private static void watch(com.killclaude.rooms.level.LiveSite live) {
        live.after(10, () -> watch(live));
        double far = -1;
        List<net.minecraft.server.level.ServerPlayer> here = live.playersHere();
        String wanted = startAt;
        if (wanted != null && !here.isEmpty()) {
            startAt = null;
            if (live.site.arrivals.containsKey(wanted)) live.run.arrive(live, wanted, here);
        }
        for (net.minecraft.server.level.ServerPlayer player : here) if (!player.isSpectator()) far = Math.max(far, player.getX() - live.site.origin.getX());
        if (far >= BOXING.x0() + 1) live.facts().mark(ID, "hill");
        if (far >= BOX.x0() + 1) live.facts().mark(ID, "tower");
        if (far >= BIG.x0() + 1) live.facts().mark(ID, "chimney");
        if (far < HILL.x0() + 1 || far >= BOXING.x0() || live.facts().has(ID, "hill") || live.memory().putIfAbsent("lantern_shown", true) != null) return;
        // Smaller and back again, with the white outline before each: nobody has to guess what a plate will do.
        int first = Shadows.stop(live, HILL, "a");
        live.after(40, () -> {
            if (Shadows.stop(live, HILL, "a") == first) Shadows.push(live, HILL, "a", -1);
        });
        live.after(40 + Shadows.WARNING + 30, () -> {
            if (Shadows.stop(live, HILL, "a") == first - 1 && !Shadows.moving(live, HILL)) Shadows.push(live, HILL, "a", 1);
        });
    }

    /** A word on the screen, big enough to be read from the stalls: its middle at x, its foot at y, in cells of the stage. */
    private static void sign(com.killclaude.rooms.level.LiveSite live, Stage st, String word, double x, double y) {
        live.label("lantern_" + st.id() + "_" + word, net.minecraft.network.chat.Component.translatable("killclaude.magic_lantern." + word), 0xF2E3B3,
                new net.minecraft.world.phys.Vec3(st.x0() + x, st.floor() + y, 1.15), 2);
    }

    static void lamp(Sculpt s, int x, int floor, int y, int z) {
        for (int at = floor; at < y - 1; at++) s.set(x, at, z, PaperBlocks.cane(Direction.Axis.Y));
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            s.set(x + dx, y + dy, z, PaperBlocks.BAND.get());
            s.set(x + dx, y + dy, z - 1, dx == 0 && dy == 0 ? PaperBlocks.LENS.get().defaultBlockState() : PaperBlocks.CARD_BLACK.get().defaultBlockState());
        }
        // Its chimney.
        s.set(x, y + 2, z, PaperBlocks.CARD_BLACK.get());
        s.set(x, y + 3, z, PaperBlocks.BAND.get());
    }

    // ---- 2: Shadow boxing --------------------------------------------------------------------------------

    /** Enemies stand on the shadows and under them. Make a card small and what stood on its shadow comes down, crates too. */
    private static void boxing(Site site, Sculpt s) {
        Stage st = BOXING;
        int f = st.floor();
        // The way in shuts behind you, the way out opens when it is over.
        List<BlockPos> in = new ArrayList<>(), out = new ArrayList<>();
        for (int z = 1; z <= 3; z++) for (int y = 0; y <= 3; y++) {
            in.add(new BlockPos(st.x0() - 1, f + y, z));
            out.add(new BlockPos(st.x0() + st.width() - 1, f + y, z));
        }
        site.doors.put("boxing_in", new Site.Door("boxing_in", in, PaperBlocks.CARD_PALE.get().defaultBlockState(), false));
        site.doors.put("boxing_out", new Site.Door("boxing_out", out, PaperBlocks.CARD_PALE.get().defaultBlockState(), true));
        // Loose crates on top of the big shadow: heavy enough to hurt who is under them when it goes.
        for (int x : new int[] {6, 10, 13}) {
            s.set(st.x0() + x, f + 8, 2, PaperBlocks.BELLOWS.get());
            site.body(new Site.Body("boxing_crate_" + x, new BlockPos(st.x0() + x, f + 8, 2), new BlockPos(st.x0() + x, f + 8, 2), 2.0, null, null, null));
        }
        site.fights.add(new Site.Fight("boxing", Site.box(st.x0() + 2, f, 1, st.x0() + st.width() - 1, f + 12, 4), List.of("boxing_in"), List.of("boxing_out"),
                List.of(Site.ground(st.x0() + 8, f, 2), Site.ground(st.x0() + 12, f, 2), Site.ground(st.x0() + 17, f, 2), Site.ground(st.x0() + 21, f, 2),
                        Site.ground(st.x0() + 8, f + 8, 2), Site.ground(st.x0() + 17, f + 4, 2)),
                8, 2, false, null, null)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.GROUND, Tag.SHOOTER))
                .wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.SHIELDED), Asks.one(Tag.GROUND, Tag.SHOOTER))
                .without(Tag.FLYING));
    }

    // ---- 4: The prompter's box ---------------------------------------------------------------------------

    /** A breather behind the scenes. Through a hole in the card you see the next stage from the side: how small its cards are. */
    private static void box(Site site, Sculpt s) {
        Stage st = BOX;
        int f = st.floor(), x1 = st.x0() + st.width() - 1;
        site.supply("prompter", st.x0() + 5, f, 12, Direction.NORTH);
        for (int x = st.x0() + 2; x <= x1 - 2; x += 3) s.set(x, f + st.height() - 1, 8, PaperBlocks.SHADE.get());
        // The prompter's desk and stool.
        s.box(st.x0() + 3, f, 14, st.x0() + 5, f, 14, PaperBlocks.CARD_PALE.get());
        s.set(st.x0() + 4, f + 1, 14, PaperBlocks.PRINT.get());
        s.set(st.x0() + 4, f, 12, PaperBlocks.cane(Direction.Axis.Y));
        // The hole, with a pane in it.
        for (int z = 18; z <= 28; z++) for (int y = f + 1; y <= f + 4; y++) s.set(x1, y, z, Blocks.BARRIER);
        for (int z = 17; z <= 29; z++) {
            s.set(x1, f, z, PaperBlocks.BAND.get());
            s.set(x1, f + 5, z, PaperBlocks.BAND.get());
        }
    }

    // ---- Outside -----------------------------------------------------------------------------------------

    /** The page it stands on, and what makes the last block of the house a lantern: a lens at the front and a chimney. */
    private static void outside(Sculpt s) {
        BlockState page = PaperBlocks.PAGE.get().defaultBlockState(), print = PaperBlocks.PRINT.get().defaultBlockState(), black = PaperBlocks.CARD_BLACK.get().defaultBlockState(),
                band = PaperBlocks.BAND.get().defaultBlockState();
        for (int x = -50; x <= 200; x++) for (int z = -30; z <= 50; z++) {
            boolean line = Math.floorMod(z, 4) == 1 && x > -42 && x < 192 && s.roll(x / 5, 0, z, 3) > 0.12;
            if (s.v.get(x, FEET - 3, z) == null) s.set(x, FEET - 3, z, line ? print : page);
            if (s.v.get(x, FEET - 4, z) == null) s.set(x, FEET - 4, z, page);
        }
        Stage big = BIG;
        int front = Shadows.FRONT_Z + (big.deep() - 3), cx = big.x0() + big.width() / 2, cy = big.floor() + 8, top = big.floor() + big.height();
        // The lens: a brass barrel out of the front, with glass in it.
        for (int dx = -7; dx <= 7; dx++) for (int dy = -7; dy <= 7; dy++) {
            double far = Math.hypot(dx, dy);
            if (far > 7.3) continue;
            for (int z = front + 1; z <= front + 6; z++) {
                boolean rim = far > 5.6;
                if (rim) s.set(cx + dx, cy + dy, z, z == front + 6 || z == front + 1 ? band : black);
                else if (z == front + 4) s.set(cx + dx, cy + dy, z, far < 2 ? PaperBlocks.SHADE.get().defaultBlockState() : PaperBlocks.LENS.get().defaultBlockState());
            }
        }
        // The chimney, crooked as on every magic lantern.
        for (int i = 0; i <= 12; i++) {
            int ox = i > 7 ? i - 7 : 0;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                boolean shell = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (shell || i == 12) s.set(cx + 12 + dx + ox, top + 1 + i, 8 + dz, i == 12 || i == 7 ? band : black);
            }
        }
        // Brass corners on every step of the house, and a row of small lit windows.
        for (Stage st : STAGES) {
            int f = Shadows.FRONT_Z + (st.deep() - 3);
            for (int y = FEET - 2; y <= st.floor() + st.height(); y++) for (int x : new int[] {st.x0(), st.x0() + st.width() - 1}) s.set(x, y, f, band);
            for (int x = st.x0() + 3; x < st.x0() + st.width() - 3; x += 4) s.set(x, st.floor() + st.height() - 3, f, PaperBlocks.RICE.get());
        }
    }
}
