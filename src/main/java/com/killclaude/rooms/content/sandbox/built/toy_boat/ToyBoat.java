package com.killclaude.rooms.content.sandbox.built.toy_boat;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Tag;
import com.killclaude.physics.deck.DeckModule;
import com.killclaude.physics.deck.DeckPlanksBlock;
import com.killclaude.physics.deck.TippingDeck;
import com.killclaude.physics.toys.Toys;
import com.killclaude.physics.toys.ToysModule;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.content.sandbox.Sandbox;
import com.killclaude.rooms.content.sandbox.ToyLooks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Onb;
import com.killclaude.rooms.style.Props;
import com.killclaude.rooms.style.WoolStand;
import com.killclaude.rooms.zip.ZipLine;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Toy Boat, a branch that stands on The Sandbox's wide spot (docs/layers/sandbox/BRANCHES.md §2): the deck tips to the heavier side.
 * In at the stern and through the hull to the bow, up a stair, and back to the stern over the main deck, which is the boss's. The
 * hull stands still; its four floors of deck planks don't. What happens on them is {@link BoatDecks}'.
 */
public final class ToyBoat {
    public static final String ID = "toy_boat", HOLD = "boat_hold", DECK = "boat_deck";
    /** The decks, as {@link TippingDeck#of} knows them, from the way in to the boss. */
    static final String STEERAGE = "steerage", CARGO = "cargo", TRUNK = "trunk", MAIN = "main";

    /** Feet: on the beach, below deck, and on the main deck. */
    static final int BEACH = 65, BELOW = 68, ABOVE = 83;
    /** Of the hull: transom, where the main deck begins and ends, and the stem. */
    private static final int STERN = 54, AFT = 63, FORE = 101, STEM = 112;
    /** Half the main deck, and half of the decks below. */
    private static final int WIDE = 10, NARROW = 6;

    /** The two rooms full of trunks. Each opens the door behind it. */
    private static final BoatTrunks.Room STOWAGE = new BoatTrunks.Room(STEERAGE, "boat_hold_in", 1, 0, List.of(
            new BoatTrunks.Lane("boat_stow_1", 59, BoatTrunks.SIDE), new BoatTrunks.Lane("boat_stow_2", 62, -BoatTrunks.SIDE), new BoatTrunks.Lane("boat_stow_3", 65, BoatTrunks.SIDE)));
    private static final BoatTrunks.Room LASHING = new BoatTrunks.Room(TRUNK, "boat_trunk", 2, 3.5, List.of(
            new BoatTrunks.Lane("boat_lash_1", 89, -BoatTrunks.SIDE), new BoatTrunks.Lane("boat_lash_2", 92, 0), new BoatTrunks.Lane("boat_lash_3", 95, BoatTrunks.SIDE)));

    private static final double TRUNK_MASS = 3;

    private final Site site;
    private final Sculpt s;
    private final int z;
    private final double cz;

    private ToyBoat(Site site, Sculpt s, Plot plot) {
        this.site = site;
        this.s = s;
        this.z = plot.z();
        this.cz = z + 0.5;
    }

    public static void build(Site site, Sculpt s) {
        Look before = s.look;
        float depth = s.depth;
        s.look = ToyLooks.BOAT;
        s.depth = 0;
        ToyBoat boat = new ToyBoat(site, s, Sandbox.plot("wide_spot"));
        boat.hull();
        boat.entrance();
        boat.steerage();
        boat.hold();
        boat.trunk();
        boat.forecastle();
        boat.main();
        boat.stern();
        boat.rules();
        s.look = before;
        s.depth = depth;
    }

    // ---- The hull ------------------------------------------------------------------------------------

    /** Half of the hull's width at a place along it, or below 0 where there is none. */
    private static double half(double x, int y) {
        double bow = 10 + Math.max(0, Math.min(18, y - BEACH)) * 0.11;
        double belly = y < BEACH + 2 ? 9.1 : 9.6;
        if (x > 100) {
            double u = (x - 100) / bow;
            return u >= 1 ? -1 : belly * Math.sqrt(1 - u * u);
        }
        if (x < STERN) return -1;
        return belly - Math.max(0, 60 - x) * Math.max(0, 60 - x) * 0.05;
    }

    private boolean inside(int x, int y, int pz) {
        return Math.abs(pz - z) <= half(x, y);
    }

    private boolean wall(int x, int y, int pz) {
        return inside(x, y, pz) && !(inside(x + 1, y, pz) && inside(x - 1, y, pz) && inside(x, y, pz + 1) && inside(x, y, pz - 1));
    }

    private void hull() {
        for (int x = STERN; x <= STEM; x++) {
            for (int pz = z - WIDE; pz <= z + WIDE; pz++) {
                boolean castle = x <= AFT || x >= FORE;
                int top = x >= FORE ? ABOVE + 6 : x <= AFT ? ABOVE : ABOVE - 5;
                for (int y = BEACH - 1; y <= top; y++) {
                    if (!inside(x, y, pz)) continue;
                    boolean floor = y == BEACH - 1 || y == ABOVE - 5 && !castle || y == ABOVE - 1 && castle || y == ABOVE + 6;
                    if (wall(x, y, pz)) s.set(x, y, pz, paint(y));
                    else if (floor) s.set(x, y, pz, y == ABOVE - 1 ? s.look.floor : s.look.under);
                    else s.set(x, y, pz, Sculpt.AIR);
                }
                // Ribs under the lid of the hold.
                if (!castle && x % 5 == 0 && inside(x, ABOVE - 6, pz) && !wall(x, ABOVE - 6, pz)) s.set(x, ABOVE - 6, pz, Blocks.STRIPPED_SPRUCE_WOOD);
            }
        }
        // The painted bottom, outside only: red is a fight's colour.
        for (int x = STERN - 1; x <= STEM + 1; x++) for (int pz = z - WIDE - 1; pz <= z + WIDE + 1; pz++) for (int y = BEACH; y < BEACH + 5; y++) {
            boolean door = x < STERN && Math.abs(pz - z) <= 3;
            if (!door && !inside(x, y, pz) && (inside(x + 1, y, pz) || inside(x - 1, y, pz) || inside(x, y, pz + 1) || inside(x, y, pz - 1))) s.set(x, y, pz, Blocks.RED_CONCRETE);
        }
        // A wale along either side, and one round the bow and the stern.
        for (int x = STERN - 1; x <= STEM + 1; x++) for (int pz = z - WIDE - 1; pz <= z + WIDE + 1; pz++) {
            for (int y : new int[] {BEACH + 5, ABOVE - 5, ABOVE - 1, ABOVE + 6}) {
                if (y >= ABOVE - 1 && x > AFT && x < FORE || y == ABOVE + 6 && x < FORE || inside(x, y, pz)) continue;
                boolean next = inside(x + 1, y, pz) || inside(x - 1, y, pz) || inside(x, y, pz + 1) || inside(x, y, pz - 1);
                if (next) s.set(x, y, pz, Blocks.STRIPPED_SPRUCE_WOOD);
            }
        }
        // Portholes with brass rims, high enough to look out of from below deck.
        for (int x : new int[] {62, 72, 78, 84, 92}) for (int side : new int[] {-1, 1}) porthole(x, BELOW + 5, z + side * 9);
        // The cradle, and the keel it holds.
        for (int x : new int[] {66, 82, 98}) for (int side : new int[] {-1, 1}) {
            s.fill(Sdf.capsule(new Vec3(x + 0.5, BEACH - 1, cz + side * 15.5), new Vec3(x + 0.5, BEACH + 4.5, cz + side * 10.6), 1.1), Mix.of(Blocks.STRIPPED_ACACIA_WOOD));
        }
    }

    private static Block paint(int y) {
        return y < BEACH + 5 ? Blocks.SPRUCE_PLANKS : y == BEACH + 5 ? Blocks.STRIPPED_SPRUCE_WOOD : BuildingBlocks.CLAPBOARD_WHITE.get();
    }

    /** Three by three in a side of the hull. */
    private void porthole(int x, int y, int pz) {
        for (int a = -1; a <= 1; a++) for (int h = -1; h <= 1; h++) s.set(x + a, y + h, pz, a == 0 || h == 0 ? Blocks.GLASS : BuildingBlocks.PANEL_BRASS.get());
        for (int a = -2; a <= 2; a++) for (int h : new int[] {-2, 2}) if (Math.abs(a) < 2) s.set(x + a, y + h, pz, BuildingBlocks.PANEL_BRASS.get());
        for (int h = -1; h <= 1; h++) for (int a : new int[] {-2, 2}) s.set(x + a, y + h, pz, BuildingBlocks.PANEL_BRASS.get());
    }

    /** A wall across the hull with a gate in it. */
    private void bulkhead(String id, int x, int feet, Direction faces, boolean shut) {
        for (int pz = z - WIDE; pz <= z + WIDE; pz++) for (int y = BEACH; y < ABOVE - 5; y++) {
            if (inside(x, y, pz) && !wall(x, y, pz)) s.set(x, y, pz, y == BELOW - 1 || y == BELOW + 6 ? s.look.border : s.look.body);
        }
        Halls.gate(site, s, id, x, feet, z, faces, shut);
        for (int side : new int[] {-5, 5}) s.set(x, feet + 3, z + side, s.look.light);
    }

    /** Floor that stays where it is. */
    private void landing(int x0, int x1) {
        for (int x = x0; x <= x1; x++) for (int pz = z - WIDE; pz <= z + WIDE; pz++) {
            if (!inside(x, BELOW - 1, pz) || wall(x, BELOW - 1, pz)) continue;
            s.set(x, BELOW - 1, pz, s.look.floor);
            s.box(x, BEACH, pz, x, BELOW - 2, pz, s.look.under);
            s.clear(x, BELOW, pz, x, BELOW + 4, pz);
        }
    }

    /**
     * A floor that tips.
     *
     * @param gutter down either side, that nobody walks out of; otherwise a buffer that stops whatever slides
     */
    private void below(String id, int x0, int x1, boolean gutter, double most) {
        deck(x0, x1, NARROW, BELOW - 1);
        TippingDeck.author(site, new TippingDeck.Shape(id, new BlockPos(x0, BELOW - 1, z - NARROW), new BlockPos(x1, BELOW - 1, z + NARROW), BELOW, most));
        if (!gutter) {
            for (int side : new int[] {-1, 1}) s.box(x0, BEACH, Math.min(z + side * 7, z + side * 8), x1, BELOW + 1, Math.max(z + side * 7, z + side * 8), s.look.under);
            return;
        }
        s.box(x0, BEACH - 1, z - 8, x1, BEACH - 1, z + 8, Blocks.DARK_OAK_PLANKS);
        site.pits.add(box(x0, BEACH - 1, z - 9, x1, BEACH, z + 9));
        for (int x = x0 + 1; x < x1; x += 4) for (int side : new int[] {-8, 8}) s.set(x, BEACH - 1, z + side, s.look.light);
    }

    private void deck(int x0, int x1, int half, int y) {
        BlockState planks = DeckModule.PLANKS.get().defaultBlockState();
        for (int x = x0; x <= x1; x++) for (int pz = z - half; pz <= z + half; pz++) {
            s.set(x, y, pz, planks.setValue(DeckPlanksBlock.EDGE, Math.abs(pz - z) == half || pz == z));
        }
    }

    /** A hatch in the lid that a powder keg comes out of, again and again ({@link BoatKegs}). */
    private void barrel(String id, int x) {
        s.box(x - 1, BELOW + 5, z - 1, x + 1, BELOW + 9, z + 1, Blocks.STRIPPED_SPRUCE_WOOD);
        s.clear(x, BELOW + 4, z, x, BELOW + 8, z);
        BlockPos at = new BlockPos(x, BELOW + 5, z);
        s.set(at.getX(), at.getY(), at.getZ(), ToysModule.POWDER_KEG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        site.body(new Site.Body(id, at, at, Toys.BARREL_MASS, null, null, null));
    }

    // ---- 1. In at the stern, and three trunks on one rope ------------------------------------------------------

    private void entrance() {
        s.flight(STERN - 4, BEACH, z - 2, Direction.EAST, 5, 3, Blocks.SPRUCE_STAIRS, s.look.under);
        s.box(STERN - 1, BEACH, z - 2, STERN - 1, BELOW - 1, z + 2, s.look.floor);
        s.clear(STERN - 1, BELOW, z - 2, STERN - 1, BELOW + 4, z + 2);
        landing(STERN + 1, 57);
        s.clear(STERN, BELOW, z - 2, STERN + 1, BELOW + 3, z + 2);
        s.box(STERN, BELOW - 1, z - 2, STERN, BELOW - 1, z + 2, s.look.floor);
        Halls.gate(site, s, "gate_" + ID, STERN, BELOW, z, Direction.WEST, true);
        for (int side : new int[] {-4, 4}) Props.lampPost(s, STERN - 3, BEACH, z + side, 3);
        site.slots.add(ID);
        site.arrival("gate_" + ID, STERN - 4.5, BEACH, cz, 90);
        site.arrival("in_" + ID, STERN + 2, BELOW, cz, -90);
        site.labels.put("gate_" + ID, new Vec3(STERN - 1.5, BELOW + 6, cz));
        site.buildings.put(ID, new Site.Building(ID, List.of(box(STERN, BEACH - 1, z - 13, STEM + 1, ABOVE + 34, z + 13)), box(STERN - 2, BELOW, z - 2, STERN - 1, BELOW + 2, z + 2)));
        s.text(56, BELOW, z - 4, "killclaude.sign.stowage", 3);
    }

    /** Nothing to fight. Two trunks belong in the south and one in the north, so that one has to be tied there first. */
    private void steerage() {
        below(STEERAGE, 58, 66, false, 11);
        trunks(STOWAGE, 0);
        landing(67, 69);
        bulkhead("boat_hold_in", 68, BELOW, Direction.WEST, true);
    }

    /**
     * The trunks of a room, the yellow marks in the floor that each belongs on, and the wheel over its lane.
     *
     * @param start how far south of the middle they stand at first
     */
    private void trunks(BoatTrunks.Room room, int start) {
        for (BoatTrunks.Lane lane : room.lanes()) {
            for (int d = -1; d <= 1; d++) {
                s.set(lane.x(), BELOW - 1, z + lane.home() + d, RoomBlocks.GOAL_MARK.get());
                for (int y = BELOW; y <= BELOW + 1; y++) s.set(lane.x(), y, z + start + d, d == 0 ? BuildingBlocks.PANEL_BRASS.get() : Blocks.STRIPPED_DARK_OAK_WOOD);
            }
            BlockPos lamp = lane.lamp();
            s.set(lamp.getX(), lamp.getY(), lamp.getZ(), Blocks.REDSTONE_LAMP);
            for (int y = lamp.getY() + 1; y < ABOVE - 5; y++) if (s.v.at(lamp.getX(), y, z).isAir()) s.set(lamp.getX(), y, z, Blocks.CHAIN);
            site.body(new Site.Body(lane.body(), new BlockPos(lane.x(), BELOW, z + start - 1), new BlockPos(lane.x(), BELOW + 1, z + start + 1), TRUNK_MASS, null, null, null));
        }
        BoatTrunks.add(site, room);
    }

    // ---- 2. The hold: a fight where everything rolls ------------------------------------------------------

    private void hold() {
        below(CARGO, 70, 84, true, 12);
        landing(85, 87);
        int k = 0;
        for (int x : BoatKegs.HATCHES) barrel(BoatKegs.BODY + k++, x);
        s.text(69, BELOW, z - 4, "killclaude.sign.powder", 2);
        for (int side : new int[] {-1, 1}) for (int x : new int[] {70, 75, 80, 84}) s.set(x, BELOW + 8, z + side * 6, s.look.light);
        bulkhead("boat_hold_out", 86, BELOW, Direction.WEST, true);
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int x : new int[] {74, 77, 80, 83}) {
            spawns.add(ground(x, BELOW, z - 2));
            spawns.add(ground(x, BELOW, z + 2));
        }
        for (int x : new int[] {75, 82}) for (int side : new int[] {-1, 1}) spawns.add(air(x, BELOW + 4, z + side * 4));
        site.fights.add(new Site.Fight(HOLD, box(71, BELOW, z - 6, 83, BELOW + 3, z + 6), List.of("boat_hold_in"), List.of("boat_hold_out"), spawns, 15, 3, false, null, null)
                .wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.one(Tag.FLYING), Asks.many(Tag.GROUND)));
    }

    // ---- 3. Three more trunks: what opens the boss, where nobody hurts you ----------------------------------

    /** The floor rocks, one trunk belongs in the middle, where nothing stops, and there are two ropes. */
    private void trunk() {
        below(TRUNK, 88, 96, false, 10);
        trunks(LASHING, 4);
        landing(97, 100);
        bulkhead("boat_trunk", 98, BELOW, Direction.WEST, true);
        s.text(87, BELOW, z - 4, "killclaude.sign.lashing", 3);
        for (int side : new int[] {-1, 1}) s.set(90, BELOW + 8, z + side * 5, s.look.light);
    }

    // ---- 4. The bow: up, and a quiet cabin ------------------------------------------------------------------

    private void forecastle() {
        landing(99, STEM);
        // One step up, so that the flight has room at both its ends.
        for (int x = 101; x <= STEM; x++) for (int pz = z - WIDE; pz <= z + WIDE; pz++) if (inside(x, BELOW, pz) && !wall(x, BELOW, pz)) s.set(x, BELOW, pz, s.look.floor);
        for (int pz = z - WIDE; pz <= z + WIDE; pz++) if (inside(100, BELOW, pz) && !wall(100, BELOW, pz)) s.set(100, BELOW, pz, Sculpt.stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
        // One straight flight across the bow, from its north side to its south side.
        s.flight(105, BELOW + 1, z - 6, Direction.SOUTH, 3, ABOVE - BELOW - 1, Blocks.SPRUCE_STAIRS, Mix.of(Blocks.STRIPPED_SPRUCE_WOOD));
        s.box(102, ABOVE, z + 3, 102, ABOVE, z + 5, Blocks.SPRUCE_FENCE);
        s.box(106, ABOVE, z + 3, 106, ABOVE, z + 5, Blocks.SPRUCE_FENCE);
        s.box(103, ABOVE, z + 2, 106, ABOVE, z + 2, Blocks.SPRUCE_FENCE);
        for (int y : new int[] {BELOW + 3, BELOW + 9}) s.set(108, y, z, s.look.light);
        // The cabin over it: its front wall looks out on the main deck.
        for (int pz = z - WIDE; pz <= z + WIDE; pz++) for (int y = ABOVE; y <= ABOVE + 5; y++) if (inside(FORE, y, pz)) {
            boolean window = Math.abs(pz - z) >= 5 && Math.abs(pz - z) <= 7 && y >= ABOVE + 1 && y <= ABOVE + 3;
            s.set(FORE, y, pz, window ? Blocks.GLASS : y == ABOVE ? Blocks.STRIPPED_SPRUCE_WOOD : BuildingBlocks.CLAPBOARD_WHITE.get());
        }
        Halls.gate(site, s, "boat_deck_in", FORE, ABOVE, z, Direction.EAST, false);
        site.arrival("boss_" + ID, 102.6, ABOVE, cz - 4, 60);
        site.supply("boat_cabin", 103, ABOVE, z - 7, Direction.SOUTH);
        for (int side : new int[] {-1, 1}) {
            s.set(104, ABOVE + 5, z + side * 5, s.look.light);
            for (int px : new int[] {105, 108}) {
                int pz = z + side * (int) Math.floor(half(px, ABOVE + 2));
                s.set(px, ABOVE + 2, pz, Blocks.GLASS);
            }
        }
        // On its roof: a funnel, and a bowsprit with a brass ball.
        s.fill(Sdf.cylinder(105.5, cz, 2.6, ABOVE + 7, ABOVE + 12), Mix.of(BuildingBlocks.CLAPBOARD_WHITE.get()));
        s.fill(Sdf.cylinder(105.5, cz, 2.6, ABOVE + 13, ABOVE + 15), Mix.of(Blocks.RED_CONCRETE));
        s.fill(Sdf.cylinder(105.5, cz, 1.5, ABOVE + 15, ABOVE + 15), Mix.of(Blocks.BLACK_CONCRETE));
    }

    // ---- 5. The main deck -----------------------------------------------------------------------------------

    /** Thirty-seven by twenty-one, its edges open, with one mast in the middle. All of it is one body. */
    private void main() {
        int x0 = AFT + 1, x1 = FORE - 1, mast = (x0 + x1) / 2, top = ABOVE + 32;
        deck(x0, x1, WIDE, ABOVE - 1);
        s.clear(x0, ABOVE, z - WIDE, x1, top, z + WIDE);
        s.box(mast, ABOVE, z, mast, top, z, Blocks.STRIPPED_SPRUCE_LOG);
        // A sail over everybody's heads, in broad stripes.
        for (int h = 15; h <= 30; h++) for (int k = 1; k <= (31 - h) * 0.8 + 1; k++) s.set(mast - k, ABOVE + h, z, Math.floorMod(h, 6) < 3 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL);
        for (int k = 1; k <= 14; k++) s.set(mast - k, ABOVE + 14, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        TippingDeck.author(site, new TippingDeck.Shape(MAIN, new BlockPos(x0, ABOVE - 1, z - WIDE), new BlockPos(x1, top, z + WIDE), ABOVE, 12));
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int x : new int[] {68, 74, 78, 87, 91, 97}) for (int side : new int[] {-3, 3}) spawns.add(ground(x, ABOVE, z + side));
        for (int x : new int[] {70, 80, 94}) spawns.add(air(x, ABOVE + 7, z + (x == 80 ? -7 : 7)));
        site.fights.add(new Site.Fight(DECK, box(67, ABOVE, z - 8, 98, ABOVE + 3, z + 8), List.of("boat_deck_in"), List.of("cage_" + ID, "off_" + ID), spawns, 20, 3, true, null, live -> BoatDecks.of(live).won()));
        SkipperArena.build(site, DECK, MAIN, new Vec3(mast + 0.5, ABOVE, z + 0.5), (x1 - x0 + 1) / 2.0, WIDE + 0.5);
        // Between the deck and the lid of the hold, and beside the hull: whoever goes overboard is put back.
        site.pits.add(box(x0, ABOVE - 4, z - WIDE, x1, ABOVE - 4, z + WIDE));
        for (int side : new int[] {-1, 1}) {
            int in = z + side * (WIDE + 1), out = z + side * 24;
            site.pits.add(box(x0 - 1, BEACH + 6, Math.min(in, out), x1 + 1, BEACH + 11, Math.max(in, out)));
        }
    }

    // ---- 6. The stern: the wool, and the way off -------------------------------------------------------------

    private void stern() {
        // A cabin of glass: no move gets anybody to a wool before a door opens.
        for (int x = STERN; x <= AFT; x++) for (int pz = z - WIDE; pz <= z + WIDE; pz++) for (int y = ABOVE; y <= ABOVE + 8; y++) {
            if (!inside(x, ABOVE, pz)) continue;
            boolean side = x == AFT || wall(x, ABOVE, pz), roof = y == ABOVE + 8;
            boolean post = y == ABOVE || side && (roof || Math.abs(pz - z) % 4 == 1 && (x == AFT || x == STERN) || Math.abs(pz - z) > 7 && x % 4 == 2);
            s.set(x, y, pz, !side && !roof ? Sculpt.AIR : (post ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.GLASS).defaultBlockState());
        }
        Halls.gate(site, s, "cage_" + ID, AFT, ABOVE, z, Direction.WEST, true);
        WoolStand.build(site, s, ID, 58, ABOVE, z, Direction.EAST);
        // Off again: out of the transom on to a ledge, and down a line to the way back to the castle.
        s.box(STERN - 3, ABOVE - 1, z + 3, STERN, ABOVE - 1, z + 7, Blocks.STRIPPED_SPRUCE_WOOD);
        s.clear(STERN - 3, ABOVE, z + 4, STERN, ABOVE + 3, z + 6);
        site.door("off_" + ID, STERN, ABOVE, z + 4, STERN, ABOVE + 3, z + 6, Onb.DOOR, true);
        BlockPos post = new BlockPos(STERN - 3, ABOVE, z + 5);
        int ex = 34, ez = -34, ey = s.top(ex, ez, 80, 40) + 1;
        ZipLine.build(site, s, post, new BlockPos(ex - 1, ey, ez), Blocks.STRIPPED_SPRUCE_WOOD);
        site.route(post.getX() + 1, ABOVE, post.getZ(), ex, ey, ez);
    }

    private void rules() {
        site.hints(ID)
                .step("stowage", live -> !live.facts().has("progress", STOWAGE.door()))
                .step("hold", live -> !live.isCleared(HOLD))
                .step("lashing", live -> !live.facts().has("progress", LASHING.door()))
                .step("boss", live -> !live.isCleared(DECK))
                .step("wool", live -> true);
        site.mapInsides.add(box(STERN + 1, BEACH, z - 9, STEM - 1, ABOVE - 6, z + 9));
        BoatDecks.add(site, new AABB(STERN - 2, BEACH - 2, z - 26, STEM + 2, ABOVE + 40, z + 26));
        site.camera("boat_outside", 40, 84, -14, 84, 78, -50).camera("boat_side", 82, 84, -8, 82, 80, -50).camera("boat_door", 40, 69, -44, 56, 71, -50)
                .camera("boat_steerage", 56, BELOW + 3, z - 3, 66, BELOW, z + 2).camera("boat_hold", 71, BELOW + 5, z - 5, 84, BELOW, z + 3)
                .camera("boat_trunk", 89, BELOW + 5, z - 6, 95, BELOW, z + 6).camera("boat_stair", 99, BELOW + 2, z + 6, 106, BELOW + 4, z - 4)
                .camera("boat_cabin", 110, ABOVE + 3, z - 2, 102, ABOVE + 1, z - 3).camera("boat_deck", 99, ABOVE + 7, z + 7, 78, ABOVE, z - 2)
                .camera("boat_wool", 68, ABOVE + 3, z + 3, 56, ABOVE + 1, z).camera("boat_line", 36, 74, -8, 46, 74, -42).camera("boat_down", 58, ABOVE + 3, z + 4, 34, 66, -34);
    }
}
