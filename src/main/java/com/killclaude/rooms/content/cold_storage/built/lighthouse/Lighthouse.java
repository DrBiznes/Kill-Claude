package com.killclaude.rooms.content.cold_storage.built.lighthouse;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Tag;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.slide.SledRun;
import com.killclaude.physics.toys.Toys;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.building.PuzzleTile;
import com.killclaude.rooms.content.cold_storage.HarborLand;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Frost;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.WoolStand;
import com.killclaude.sound.Conductor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Lighthouse, the branch in and on the mountain (docs/layers/cold_storage/README.md §4a). In at the boathouse, up through the
 * cooperage while barrels come down its ramps, and five of those barrels in the counterweight bring the hoist to the top. After a
 * fight under the lamp there is one way down, {@link Slide}, and it ends beside the boathouse, where the wool's cage opens.
 */
public final class Lighthouse {
    private Lighthouse() {}

    public static final String ID = "lighthouse";
    private static final String KEGS = "cold_storage/kegs", SLEDS = "cold_storage/sleds";

    private static final BlockState PLANK = Blocks.SPRUCE_PLANKS.defaultBlockState(), LOG = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState(), LIGHT = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    /** The boathouse's floor, the deck at the top of the ramps, and the top of the mountain: where feet are. */
    private static final int LOW = 63, DECK = 81, TOP = HarborLand.HEAD_TOP + 1;
    /** The hall: x, and z from the deck in the south to the landing in the north. */
    private static final int X0 = 83, X1 = 95, Z0 = -36, Z1 = -9;
    /** The lane the barrels take. */
    private static final int LANE0 = 90, LANE1 = 94;
    /** The hoist's middle. */
    private static final int HOIST_X = 112, HOIST_Z = -34;
    private static final AABB COUNTERWEIGHT = box(LANE0, LOW - 3, -13, LANE1, LOW - 2, -10);
    /** The first stair starts here and climbs north, and the landing between the two flights. */
    private static final int STAIR_Z = -18, FLIGHT = 9, LANDING = LOW + FLIGHT - 1;
    /** At the foot of the lower ramp, beside the shutter it opens. */
    public static final BlockPos LEVER = new BlockPos(88, LOW + 1, -15);
    private static final BlockPos HOIST_TEXT = new BlockPos(HOIST_X, DECK + 1, HOIST_Z + 4);
    /** On the shaft's wall beside the cage, in reach from on it and from in front of it. */
    public static final BlockPos HOIST_LEVER = new BlockPos(HOIST_X + 2, DECK + 1, HOIST_Z + 2);
    /** How fast the hoist goes, blocks a second, and how long it stands empty at the top before it comes back. */
    private static final double HOIST_SPEED = 7;
    private static final int HOIST_WAITS = 60;
    private static final List<BlockPos> TILES = List.of(new BlockPos(90, 69, Z1 + 1), new BlockPos(91, 69, Z1 + 1), new BlockPos(92, 69, Z1 + 1),
            new BlockPos(93, 69, Z1 + 1), new BlockPos(94, 69, Z1 + 1));
    /** Where a ride is over: the end of the ice, on the shore. */
    private static final AABB LANDED = box(58, 60, -36, 70, 66, -23);

    public static void build(Site site, Sculpt s) {
        hall(site, s);
        hoist(site, s);
        boathouse(site, s);
        summit(site, s);
        site.buildings.put(ID, new Site.Building(ID,
                List.of(box(67, LOW - 1, -21, 81, LOW + 12, -7), box(X0 - 1, LOW - 4, Z0 - 1, X1 + 1, LOW + 26, Z1 + 1), box(X1 + 1, DECK - 1, Z0 - 2, HOIST_X + 4, TOP + 6, Z1 + 1),
                        box(84, TOP - 1, -74, 128, TOP + 40, -28)),
                box(65, LOW, -16, 66, LOW + 3, -12)));
        site.mapInsides.add(box(X0 - 1, LOW - 4, Z0 - 1, X1 + 1, LOW + 26, Z1 + 1));
        site.mapInsides.add(box(X1 + 1, DECK - 1, Z0 - 2, HOIST_X + 4, TOP - 4, Z1 + 1));
        site.onSetup.add(live -> live.play(new Works(live)));
        site.hints(ID).step("hall", live -> !live.isCleared("lh_hall")).step("barrels", live -> !live.facts().has("progress", "lh_hoist"))
                .step("summit", live -> !live.isCleared("lh_lamp")).step("slide", live -> !live.facts().has("progress", "lh_down")).step("wool", live -> true);
        site.camera("lh_hall", 84.5, 73, -16.5, 92, 67, -34);
        site.camera("lh_foot", 83.5, 66.5, -10.5, 90, 66, -30);
        site.camera("lh_stairs", 88.5, 76, -34.5, 84, 70, -16);
        site.camera("lh_ramps", 85.5, 83.5, -11, 92, 66, -32);
        site.camera("lh_boathouse", 60, 70, -5, 74, 65, -15);
        site.camera("lh_wool", 69.5, 66, -9.5, 78, 64, -17);
        site.camera("lh_summit", 92, TOP + 14, -28, 112, TOP + 2, -52);
        site.camera("lh_hoist", 112.5, DECK + 2, -12, 112.5, DECK + 3, -36);
    }

    // ---- The boathouse: the way in, and the wool behind bars

    private static void boathouse(Site site, Sculpt s) {
        int x0 = 67, x1 = 81, z0 = -21, z1 = -7;
        s.box(x0, LOW - 1, z0, x1, LOW - 1, z1, Frost.DECK);
        s.box(x0, LOW - 4, z0, x1, LOW - 2, z1, Frost.GRANITE);
        s.box(x0, LOW, z0, x1, LOW + 6, z1, BuildingBlocks.CLAPBOARD_RED.get());
        for (int step = 0; step <= 8; step++) {
            s.box(x0 - 1, LOW + 7 + step, z0 - 1 + step, x1, LOW + 7 + step, z0 - 1 + step, step < 8 ? BuildingBlocks.SHINGLES_SNOWY.block().get() : Blocks.SNOW_BLOCK);
            s.box(x0 - 1, LOW + 7 + step, z1 + 1 - step, x1, LOW + 7 + step, z1 + 1 - step, step < 8 ? BuildingBlocks.SHINGLES_SNOWY.block().get() : Blocks.SNOW_BLOCK);
            if (step > 0) s.box(x0, LOW + 6 + step, z0 - 1 + step, x0, LOW + 6 + step, z1 + 1 - step, BuildingBlocks.CLAPBOARD_RED.get());
            if (step > 0) s.clear(x0 + 1, LOW + 6 + step, z0 - 1 + step, x1 - 1, LOW + 6 + step, z1 + 1 - step);
        }
        s.clear(x0 + 1, LOW, z0 + 1, x1 - 1, LOW + 6, z1 - 1);
        for (int x : new int[] {x0, x1}) for (int z : new int[] {z0, z1}) s.box(x, LOW, z, x, LOW + 6, z, Blocks.WHITE_CONCRETE);
        for (int x = x0 + 4; x < x1; x += 5) {
            s.box(x, LOW + 6, z0 + 1, x, LOW + 6, z1 - 1, LOG);
            s.set(x, LOW + 5, -14, LIGHT);
            for (int z : new int[] {z0, z1}) s.box(x, LOW + 2, z, x + 1, LOW + 3, z, Blocks.GLASS);
        }
        Halls.gate(site, s, "gate_" + ID, x0, LOW, -14, Direction.WEST, true);
        for (int z : new int[] {-18, -10}) Frost.lamp(s, x0 - 3, s.top(x0 - 3, z, 70, 55) + 1, z);
        site.slots.add(ID);
        site.arrival("gate_" + ID, 64.5, LOW, -13.5, 90);
        site.arrival("in_" + ID, 70.5, LOW, -11.5, -90);
        site.labels.put("gate_" + ID, new Vec3(x0 - 1.5, LOW + 6, -13.5));

        // The wool can be seen from the first moment on, and is got to last.
        s.box(73, LOW, z0 + 1, 73, LOW + 5, -13, Blocks.GLASS);
        s.box(74, LOW, -13, 80, LOW + 5, -13, Blocks.GLASS);
        s.box(74, LOW + 5, z0 + 1, 80, LOW + 5, -14, Blocks.GLASS);
        Halls.gate(site, s, "cage_" + ID, 73, LOW, -17, Direction.WEST, true);
        WoolStand.build(site, s, ID, 78, LOW, -17, Direction.WEST);

        // On into the hill.
        s.box(x1, LOW - 1, -13, X0 + 1, LOW + 5, -7, Frost.GRANITE);
        s.box(x1, LOW - 1, -12, X0 - 1, LOW - 1, -8, Frost.DECK);
        s.clear(x1, LOW, -12, X0 + 1, LOW + 3, -9);
        site.door("lh_in", X0 - 1, LOW, -12, X0 - 1, LOW + 3, -9, Blocks.SPRUCE_PLANKS.defaultBlockState(), false);
    }

    // ---- The cooperage

    private static void hall(Site site, Sculpt s) {
        s.room(Sdf.box(X0, LOW, Z0, X1, LOW + 24, Z1), 2, Frost.GRANITE);
        s.box(X0, LOW - 1, Z0, X1, LOW - 1, Z1, Frost.COBBLES);
        for (int z = Z0 + 2; z <= Z1; z += 8) {
            s.box(X0, LOW + 23, z, X1, LOW + 24, z, LOG);
            s.box(X0, LOW, z, X0, LOW + 22, z, LOG);
            for (int y : new int[] {LOW + 4, LOW + 14}) s.set(X0, y, z, LIGHT);
            s.set((X0 + X1) / 2, LOW + 22, z, LIGHT);
        }
        // The upper ramp, down from the deck to the north, and the lower one back again under it.
        ramp(s, -32, -13, 76, DECK - 0.5);
        ramp(s, -32, -14, 69, LOW + 0.5);
        // At its upper end it curls up, so that a barrel that drops there is sent back the other way.
        for (int i = 0; i < 4; i++) ramp(s, -33 - i, -33 - i, new double[] {70, 71, 72.5, 74}[i], 0);
        for (int z = -32; z <= -14; z += 6) for (int x : new int[] {LANE0 - 1, X1}) {
            int under = Mth.floor(lerp(z, -32, -13, 76, DECK - 0.5)) - 1;
            for (int y = LOW; y < under; y++) if (s.v.isAir(x, y, z)) s.set(x, y, z, LOG);
        }
        // Where the barrels turn round, a pier keeps them in the lane.
        s.box(LANE0 - 1, LOW, Z0, LANE0 - 1, 69, -33, LOG);
        // From the floor the lower ramp is seen through its rail, so a barrel is seen coming.
        for (int z = -32; z <= -14; z++) {
            int halves = (int) Math.round(lerp(z, -32, -14, 69, LOW + 0.5) * 2), y = Math.floorDiv(halves - 1, 2);
            s.set(LANE0 - 1, y + 1, z, BuildingBlocks.CLEAR_GLASS.get());
        }
        // The way up is beside the lane and never in it: one flight north along the wall to a landing, one back south to the deck.
        s.box(X0, DECK - 1, STAIR_Z, LANE0 - 2, DECK - 1, -14, PLANK);
        for (int i = 0; i < FLIGHT; i++) {
            s.box(X0, LOW, STAIR_Z - i, X0 + 2, LOW + i, STAIR_Z - i, i % 3 == 2 ? LOG : PLANK);
            s.box(X0 + 3, LANDING + i, STAIR_Z - FLIGHT + 1 + i, LANE0 - 2, LANDING + 1 + i, STAIR_Z - FLIGHT + 1 + i, PLANK);
            // Real stairs, so nobody has to jump their way up.
            s.box(X0, LOW + i, STAIR_Z - i, X0 + 2, LOW + i, STAIR_Z - i, Sculpt.facing(Blocks.SPRUCE_STAIRS, Direction.NORTH));
            s.box(X0 + 3, LANDING + 1 + i, STAIR_Z - FLIGHT + 1 + i, LANE0 - 2, LANDING + 1 + i, STAIR_Z - FLIGHT + 1 + i, Sculpt.facing(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        }
        s.box(X0, LANDING, STAIR_Z - FLIGHT - 4, LANE0 - 2, LANDING, STAIR_Z - FLIGHT, PLANK);
        for (int z : new int[] {STAIR_Z - FLIGHT - 4, STAIR_Z - FLIGHT}) s.box(LANE0 - 2, LOW, z, LANE0 - 2, LANDING - 1, z, LOG);
        s.set(LANE0 - 2, LANDING + 1, STAIR_Z - FLIGHT - 4, LIGHT);
        s.box(LANE0 - 2, LOW, STAIR_Z + 1, LANE0 - 2, DECK - 2, STAIR_Z + 1, LOG);
        for (int x = X0; x <= X0 + 2; x++) s.set(x, DECK, STAIR_Z, Blocks.SPRUCE_FENCE);
        // The deck, and the hole they come out of.
        s.box(X0, DECK - 1, -12, X1, DECK - 1, Z1, PLANK);
        s.box(X0, DECK - 1, -13, LANE0 - 1, DECK - 1, -13, PLANK);
        s.box(LANE0, DECK, Z1 + 1, LANE1, DECK + 3, Z1 + 1, LOG);
        s.box(LANE0 + 1, DECK, Z1 + 1, LANE1 - 1, DECK + 2, Z1 + 1, Blocks.BLACK_CONCRETE);

        // The counterweight: a basket in the floor at the foot of the lower ramp, under a shutter.
        s.box(LANE0 - 1, LOW - 4, -14, LANE1 + 1, LOW - 1, Z1, LOG);
        s.clear(LANE0, LOW - 3, -13, LANE1, LOW - 1, -10);
        // Whoever stands on the shutter when it opens climbs out again.
        for (int y = LOW - 3; y <= LOW - 2; y++) s.set(LANE0, y, -13, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        site.door("lh_shutter", LANE0, LOW - 1, -13, LANE1, LOW - 1, -10, Blocks.WAXED_COPPER_GRATE.defaultBlockState(), true);
        for (BlockPos tile : TILES) s.set(tile.getX(), tile.getY(), tile.getZ(), BuildingBlocks.PUZZLE_TILE.get().showing(PuzzleTile.Mark.OFF));
        s.set(LEVER.getX(), LEVER.getY() - 1, LEVER.getZ(), Blocks.WAXED_CHISELED_COPPER);
        s.set(LEVER.getX(), LEVER.getY(), LEVER.getZ(), Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        s.text(LEVER.getX(), LEVER.getY(), LEVER.getZ(), "killclaude.text.lighthouse.lever");
        site.interacts.add(new Site.Interact("lh_shutter", LEVER, (live, player) -> {
            if (Works.of(live) != null) Works.of(live).lift();
        }));

        s.box(87, LOW, -35, 88, LOW + 1, -35, Blocks.BARREL);
        s.set(86, LOW, -35, Blocks.BARREL);
        s.box(84, LANDING + 1, STAIR_Z - FLIGHT - 4, 85, LANDING + 1, STAIR_Z - FLIGHT - 4, Blocks.BARREL);
        site.supply("lh_hall", 84, LOW, -33, Direction.EAST, SupplyKind.SUPPLY);
        site.supply("lh_deck", 84, DECK, -11, Direction.EAST, SupplyKind.SUPPLY);
        // It starts with the first step into the hall.
        site.fights.add(new Site.Fight("lh_hall", box(X0, LOW, -34, LANE0 - 2, LOW + 3, Z1), List.of("lh_in"), List.of(),
                List.of(ground(87, LOW, -31), ground(87, LOW, -22), ground(86, LOW, -28), ground(86, LANDING + 1, STAIR_Z - FLIGHT - 2), ground(86, DECK, -11)), 7, 1, false, null, null).without(Tag.FLYING));
    }

    private static double lerp(int z, int za, int zb, double ya, double yb) {
        return za == zb ? ya : ya + (yb - ya) * (z - za) / (double) (zb - za);
    }

    /** Boards in the lane from one height to another, in half steps. Heights are where feet are. */
    private static void ramp(Sculpt s, int za, int zb, double ya, double yb) {
        for (int z = za; z <= zb; z++) {
            int halves = (int) Math.round(lerp(z, za, zb, ya, yb) * 2), y = Math.floorDiv(halves - 1, 2);
            boolean half = halves - y * 2 == 1;
            for (int x = LANE0; x <= LANE1; x++) {
                s.set(x, y, z, half ? Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM) : PLANK);
                s.set(x, y - 1, z, PLANK);
            }
            for (int x : new int[] {LANE0 - 1, X1}) s.box(x, y, z, x, y + 1, z, LOG);
        }
    }

    /** The hall by itself, for a test of what rolls in it. */
    public static Site cooperage() {
        Site site = new Site("cooperage", BlockPos.ZERO, 7);
        hall(site, site.sculpt);
        return site;
    }

    // ---- The hoist

    private static void hoist(Site site, Sculpt s) {
        // From the deck over the slide's tunnel, and north to the shaft.
        s.room(Sdf.box(X1 + 1, DECK, -12, HOIST_X + 2, DECK + 4, Z1), 1, Frost.GRANITE);
        s.room(Sdf.box(HOIST_X - 2, DECK, HOIST_Z + 3, HOIST_X + 2, DECK + 4, Z1), 1, Frost.GRANITE);
        s.room(Sdf.box(HOIST_X - 2, DECK, HOIST_Z - 2, HOIST_X + 2, TOP - 2, HOIST_Z + 2), 1, Frost.GRANITE);
        s.clear(X1, DECK, -12, HOIST_X + 2, DECK + 3, Z1);
        s.clear(HOIST_X - 2, DECK, HOIST_Z - 1, HOIST_X + 2, DECK + 3, Z1);
        s.box(X1 + 1, DECK - 1, -12, HOIST_X + 2, DECK - 1, Z1, Frost.DECK);
        s.box(HOIST_X - 2, DECK - 1, HOIST_Z - 2, HOIST_X + 2, DECK - 1, Z1, Frost.DECK);
        for (int x = X1 + 3; x <= HOIST_X + 2; x += 5) s.set(x, DECK + 5, -10, LIGHT);
        for (int z = -14; z > HOIST_Z + 3; z -= 6) s.set(HOIST_X, DECK + 5, z, LIGHT);
        for (int y = DECK + 6; y < TOP - 2; y += 8) {
            for (int x : new int[] {HOIST_X - 3, HOIST_X + 3}) s.set(x, y, HOIST_Z, LIGHT);
            for (int x : new int[] {HOIST_X - 3, HOIST_X + 3}) for (int z : new int[] {HOIST_Z - 3, HOIST_Z + 3}) s.box(x, y - 4, z, x, y + 3, z, LOG);
        }
        for (int y = DECK; y < TOP; y++) for (int side : new int[] {-2, 2}) s.set(HOIST_X + side, y, HOIST_Z - 2, Blocks.CHAIN);
        s.text(HOIST_TEXT.getX(), HOIST_TEXT.getY() - 1, HOIST_TEXT.getZ(), "killclaude.text.lighthouse.hoist");
        Halls.deck(site, s, "lh_cage", HOIST_X - 1, HOIST_Z - 1, HOIST_X + 1, HOIST_Z + 1, DECK, KinematicMover.hold());
        // Only for the level's checks: everything the cage passes through on its way.
        site.laterPaths.put("lh_cage", KinematicMover.shuttle(new Vec3(0, 0.05, 0), new Vec3(0, TOP - DECK, 0), HOIST_SPEED, 4));
        site.link(HOIST_X, DECK, HOIST_Z, HOIST_X, TOP, HOIST_Z);
        // It waits at the bottom and goes when somebody pulls (james, 2026-12-29: "only after you pull a minecraft lever").
        s.set(HOIST_LEVER.getX(), HOIST_LEVER.getY(), HOIST_LEVER.getZ(), hoistLever(false));
        s.text(HOIST_LEVER.getX() - 1, HOIST_LEVER.getY() + 1, HOIST_LEVER.getZ() + 1, "killclaude.text.lighthouse.hoist_lever");
        site.interacts.add(new Site.Interact("lh_hoist", HOIST_LEVER, (live, player) -> {
            if (Works.of(live) != null) Works.of(live).hoist(player);
        }));
    }

    private static BlockState hoistLever(boolean pulled) {
        return Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
                .setValue(BlockStateProperties.POWERED, pulled);
    }

    /** From wherever the cage is by this much, once, and it stays there. */
    private static KinematicMover.Path leg(double travel) {
        double seconds = Math.max(0.5, Math.abs(travel) / HOIST_SPEED);
        return new KinematicMover.Path() {
            @Override
            public Vec3 offset(double at) {
                return new Vec3(0, travel * (0.5 - 0.5 * Math.cos(Math.PI * Math.min(1, at / seconds))), 0);
            }

            @Override
            public double topSpeed() {
                return HOIST_SPEED * Math.PI / 2;
            }
        };
    }

    // ---- Under the lamp

    private static void summit(Site site, Sculpt s) {
        // A roof over the hoist, open to the lamp and the slide.
        s.box(HOIST_X - 3, TOP - 1, HOIST_Z - 3, HOIST_X + 3, TOP - 1, HOIST_Z + 3, Frost.DECK);
        s.clear(HOIST_X - 1, TOP - 1, HOIST_Z - 1, HOIST_X + 1, TOP - 1, HOIST_Z + 1);
        for (int x : new int[] {HOIST_X - 3, HOIST_X + 3}) for (int z : new int[] {HOIST_Z - 3, HOIST_Z + 3}) s.box(x, TOP, z, x, TOP + 4, z, LOG);
        for (int step = 0; step <= 4; step++) s.box(HOIST_X - 4 + step, TOP + 5 + step, HOIST_Z - 4, HOIST_X + 4 - step, TOP + 5 + step, HOIST_Z + 4, step < 4 ? Blocks.DEEPSLATE_TILES : Blocks.SNOW_BLOCK);
        s.set(HOIST_X, TOP + 4, HOIST_Z, LIGHT);
        site.supply("lh_top", HOIST_X - 6, TOP, HOIST_Z - 1, Direction.NORTH, SupplyKind.MONEY);
        s.text(HOIST_X, TOP, HOIST_Z - 3, "killclaude.text.lighthouse.summit");
        site.fights.add(new Site.Fight("lh_lamp", box(98, TOP, -66, 124, TOP + 5, -40), List.of(), List.of(),
                List.of(ground(100, TOP, -46), ground(104, TOP, -40), ground(121, TOP, -50), ground(102, TOP, -52), ground(120, TOP, -56)), 10, 2, false, null, null).endsWith("yeti"));
        site.arrival("boss_" + ID, HOIST_X - 5.5, TOP, HOIST_Z - 4.5, 160);
    }

    // ---- What moves

    /** The barrels, the counterweight, the sleds, and whether anyone has come down. */
    public static final class Works extends Show {
        /** How many barrels the hoist takes: a lamp for each. */
        public static final int NEEDED = TILES.size();
        private static final int EVERY = 70, OPEN = 40, MOST = 6, LIES = 50;
        private static final Map<LiveSite, Works> ALL = new java.util.WeakHashMap<>();

        /** To the tick each last moved in. */
        private final Map<UUID, Integer> kegs = new HashMap<>();
        private int caught, shutAt, sinceKeg;
        /** Where the hoist is going, 0 for the bottom and 1 for the top, whether it is on its way, and for how long nobody has stood on it up there. */
        private int hoistTo, hoistEmpty;
        private boolean hoistMoves;
        private boolean won, down, sleds;

        Works(LiveSite live) {
            super(live);
            ALL.put(live, this);
            won = live.facts().has("progress", "lh_hoist");
            down = live.facts().has("progress", "lh_down");
            if (won) hoisted();
            if (down) {
                live.openDoor("cage_" + ID);
                live.openDoor("gate_" + ID);
            }
        }

        public static Works of(LiveSite live) {
            return ALL.get(live);
        }

        /** Where the barrels are, in the level's own coordinates. */
        public List<Vec3> kegs() {
            return kegs.keySet().stream().map(id -> SableBridge.position(site.level, id)).filter(java.util.Objects::nonNull).map(at -> at.subtract(Vec3.atLowerCornerOf(site.site.origin))).toList();
        }

        public int caught() {
            return won ? TILES.size() : caught;
        }

        /** The sleds at the top, or null before the fight there is won. */
        public SledRun sleds() {
            return sleds ? SledRun.of(site.level, SLEDS) : null;
        }

        /** The lever: the shutter stands open for a moment. */
        public void lift() {
            if (won || shutAt > 0) return;
            site.openDoor("lh_shutter");
            site.sound(LEVER, SoundEvents.LEVER_CLICK, 1, 0.8f);
            site.sound(BlockPos.containing(COUNTERWEIGHT.getCenter()), SoundEvents.IRON_TRAPDOOR_OPEN, 1.5f, 0.6f);
            shutAt = t + OPEN;
        }

        @Override
        protected boolean play() {
            if (shutAt > 0 && t >= shutAt && !won) shut();
            if (!won) barrels();
            if (sleds) Conductor.riding(site.run, ID, sleds().underWay());
            if (won) hoistTick();
            if (t % 5 == 0 && won) {
                ride();
                if (!down && site.playersHere().stream().anyMatch(p -> site.site.world(LANDED).contains(p.position()))) landed();
            }
            return false;
        }

        private void shut() {
            AABB basket = site.site.world(COUNTERWEIGHT.expandTowards(0, 1.5, 0));
            if (site.playersHere().stream().anyMatch(p -> p.getBoundingBox().intersects(basket))) return;
            shutAt = 0;
            site.shutDoor("lh_shutter");
            site.sound(BlockPos.containing(COUNTERWEIGHT.getCenter()), SoundEvents.IRON_TRAPDOOR_CLOSE, 1.5f, 0.6f);
        }

        private void barrels() {
            AABB near = site.site.world(box(X0, LOW - 4, Z0, X1, DECK + 5, Z1).inflate(3));
            boolean here = site.playersHere().stream().anyMatch(p -> near.contains(p.position()));
            sinceKeg++;
            if (here && sinceKeg >= EVERY && kegs.size() < MOST) {
                sinceKeg = 0;
                // Built in the mouth of the chute, lying across the lane, and sent north.
                BlockPos mouth = site.site.world(new BlockPos(LANE0 + 1 + site.level.random.nextInt(3), DECK, Z1 - 1));
                if (site.level.getBlockState(mouth).isAir()) {
                    UUID keg = Toys.barrel(site.level, mouth, Direction.Axis.X, KEGS);
                    if (keg != null) {
                        kegs.put(keg, t);
                        SableBridge.addVelocity(site.level, keg, new Vec3(0, 0, -4));
                        site.sound(new BlockPos(LANE0 + 2, DECK, Z1), SoundEvents.BARREL_OPEN, 1.5f, 0.7f);
                    }
                }
            }
            AABB basket = site.site.world(COUNTERWEIGHT), foot = site.site.world(box(LANE0 - 2, LOW, -13, LANE1 + 1, LOW + 2, Z1));
            for (UUID keg : new ArrayList<>(kegs.keySet())) {
                SableBridge.Body body = SableBridge.info(site.level, keg);
                if (body == null) {
                    kegs.remove(keg);
                } else if (basket.contains(body.position())) {
                    take(keg, body.position());
                    another();
                } else if (urge(site.level, Vec3.atLowerCornerOf(site.site.origin), body) && body.velocity().length() > 0.7 && !foot.contains(body.position())) {
                    kegs.put(keg, t);
                } else if (t - kegs.get(keg) > LIES || foot.contains(body.position()) && (body.velocity().horizontalDistance() < 0.8 || body.position().z > foot.maxZ - 1)) {
                    // Against the wall at the foot of the ramp it goes to pieces.
                    take(keg, body.position());
                }
            }
        }

        /** Down the upper ramp to the north and down the lower one to the south: whichever it is on, a barrel is not to lie about. */
        public static boolean urge(net.minecraft.server.level.ServerLevel level, Vec3 origin, SableBridge.Body body) {
            Vec3 at = body.position().subtract(origin);
            if (at.x < LANE0 || at.x > X1 || at.y < LOW + 0.8) return true;
            int way = at.y > 75.7 ? -1 : 1;
            if (body.velocity().z * way < 4.5) SableBridge.addVelocity(level, body.id(), new Vec3(0, 0, way * 0.3));
            return true;
        }

        private void take(UUID keg, Vec3 at) {
            kegs.remove(keg);
            SableBridge.remove(site.level, List.of(keg));
            site.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BARREL.defaultBlockState()), at.x, at.y, at.z, 30, 0.4, 0.3, 0.4, 0.1);
            site.level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 1, 0.7f);
        }

        private void another() {
            caught++;
            BlockPos lies = new BlockPos(LANE0 - 1 + caught, LOW - 3, -11);
            site.set(lies, Blocks.BARREL.defaultBlockState());
            site.set(TILES.get(caught - 1), BuildingBlocks.PUZZLE_TILE.get().showing(PuzzleTile.Mark.ON));
            site.sound(TILES.get(1), SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 2, 0.7f + 0.25f * caught);
            site.playersHere().forEach(p -> p.displayClientMessage(Component.translatable("killclaude.lighthouse.caught", caught, TILES.size()), true));
            if (caught < TILES.size()) return;
            won = true;
            site.playersHere().forEach(p -> site.run.title(p, Component.translatable("killclaude.lighthouse.hoist"), Component.translatable("killclaude.lighthouse.hoist.sub")));
            site.facts().mark("progress", "lh_hoist");
            kegs.keySet().stream().toList().forEach(keg -> {
                SableBridge.Body body = SableBridge.info(site.level, keg);
                if (body != null) take(keg, body.position());
            });
            hoisted();
        }

        private void hoisted() {
            site.shutDoor("lh_shutter");
            site.set(HOIST_TEXT, Blocks.AIR.defaultBlockState());
            for (BlockPos tile : TILES) site.set(tile, BuildingBlocks.PUZZLE_TILE.get().showing(PuzzleTile.Mark.DONE));
            site.sound(new BlockPos(HOIST_X, DECK, HOIST_Z), SoundEvents.CHAIN_PLACE, 3, 0.5f);
        }

        /** The hoist's lever: up from the bottom, and back down from the top for whoever was left behind. */
        public void hoist(net.minecraft.server.level.ServerPlayer player) {
            if (!won) {
                player.displayClientMessage(Component.translatable("killclaude.lighthouse.hoist.locked"), true);
                site.sound(HOIST_LEVER, SoundEvents.CHAIN_HIT, 1, 0.6f);
                return;
            }
            if (!hoistMoves) send(1 - hoistTo);
        }

        /** Whether the hoist stands at the top. */
        public boolean hoistUp() {
            return hoistTo == 1 && !hoistMoves;
        }

        private double cageY() {
            UUID cage = site.bodyId("lh_cage");
            Vec3 at = cage == null ? null : SableBridge.position(site.level, cage);
            return at == null ? Double.NaN : at.y - site.site.origin.getY();
        }

        /** Where the cage's middle is at the bottom, a hair above the floor it left, and at the top. */
        private static double cageAt(int end) {
            return DECK - 0.5 + (end == 0 ? 0.05 : TOP - DECK);
        }

        private void send(int end) {
            double y = cageY();
            if (Double.isNaN(y)) return;
            hoistTo = end;
            hoistMoves = true;
            hoistEmpty = 0;
            site.drive("lh_cage", leg(cageAt(end) - y));
            site.set(HOIST_LEVER, hoistLever(end == 1));
            site.sound(HOIST_LEVER, SoundEvents.LEVER_CLICK, 1, end == 1 ? 0.8f : 0.6f);
            site.sound(new BlockPos(HOIST_X, DECK, HOIST_Z), SoundEvents.CHAIN_PLACE, 3, 0.5f);
        }

        private void hoistTick() {
            if (hoistMoves) {
                if (!(Math.abs(cageY() - cageAt(hoistTo)) < 0.08)) return;
                hoistMoves = false;
                site.sound(new BlockPos(HOIST_X, hoistTo == 1 ? TOP : DECK, HOIST_Z), SoundEvents.CHAIN_BREAK, 2, 0.6f);
            } else if (hoistTo == 1) {
                // Nobody waits for it: empty at the top, it comes back by itself.
                AABB on = site.site.world(box(HOIST_X - 1, TOP - 1, HOIST_Z - 1, HOIST_X + 1, TOP + 2, HOIST_Z + 1));
                hoistEmpty = site.playersHere().stream().anyMatch(p -> on.intersects(p.getBoundingBox())) ? 0 : hoistEmpty + 1;
                if (hoistEmpty >= HOIST_WAITS) send(0);
            }
        }

        /** Four sleds at the top, from the end of the fight there on. */
        private void ride() {
            if (sleds || !site.isCleared("lh_lamp")) return;
            Vec3 top = site.site.world(Slide.CHUTE.at(6));
            if (site.playersHere().stream().noneMatch(p -> p.position().distanceTo(top) < 80)) return;
            sleds = true;
            SledRun.open(site.level, Slide.CHUTE.moved(Vec3.atLowerCornerOf(site.site.origin)), 4, SLEDS, List.of()).strict();
        }

        private void landed() {
            down = true;
            site.facts().mark("progress", "lh_down");
            site.openDoor("cage_" + ID);
            // The ride ends outside, in front of a shut door with the wool behind it (james, 2026-12-29: "this is confusing"). The
            // branch is done but for picking it up, so its door stands open from here on, as every branch's does once it is done.
            site.openDoor("gate_" + ID);
            site.playersHere().forEach(p -> site.run.title(p, Component.translatable("killclaude.lighthouse.down"), Component.translatable("killclaude.lighthouse.down.sub")));
            site.sound(new BlockPos(73, LOW, -17), SoundEvents.BELL_BLOCK, 3, 1);
        }

        @Override
        public void end() {
            super.end();
            SledRun.close(site.level, SLEDS);
            PhysicsRegistry.remove(site.level, KEGS);
        }
    }
}
