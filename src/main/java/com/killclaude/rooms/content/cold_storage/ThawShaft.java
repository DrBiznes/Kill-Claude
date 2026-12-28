package com.killclaude.rooms.content.cold_storage;

import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Space;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Thaw's third room (docs/layers/cold_storage/README.md §4d): three pieces of a drive shaft turn over a drop for as long as the water beside
 * them falls. Frozen, they stay as they are. The first alone is the way to the island, the other two have to lie in line at the
 * same moment, and then they also drive the door: whoever jumps across finds it shut. Server thread only.
 */
public final class ThawShaft {
    /**
     * Lowest z of each piece: eight long and three wide, but one wide at both ends, so that it turns between two edges and still
     * leaves no gap to walk into. Seconds for half a turn, after which each lies in line again.
     */
    private static final int[] AT = {106, 117, 125};
    private static final double[] HALF_TURN = {6, 4, -6};
    /** This close to in line counts, and it settles the rest of the way. */
    private static final double CLOSE = Math.toRadians(16);
    private static final int NEAR = 105, ISLAND0 = 114, ISLAND1 = 116, FAR = 133, BOTTOM = -16;

    private final LiveSite live;
    private final int feet;
    private final double[] from = new double[3];
    private boolean frozen = true;
    private long since;

    private ThawShaft(LiveSite live, int feet) {
        this.live = live;
        this.feet = feet;
        // As the party finds it: stopped at the wrong moment.
        from[0] = Math.toRadians(70);
        from[1] = Math.toRadians(35);
        from[2] = Math.toRadians(-60);
    }

    public static ThawShaft of(LiveSite live) {
        return (ThawShaft) live.memory().get("thaw_shaft");
    }

    static void build(Site site, Sculpt s, int feet) {
        Sdf hall = Sdf.slabRound(-11, BOTTOM, 100, 11, 17, 136, 1);
        Space.build(s, hall, Space.gable(-11, 11, 13, 0.38), feet, Space.Bays.STRAIGHT);
        Halls.pool(s, hall, BOTTOM);
        Halls.platform(s, hall, Sdf.box(-14, feet - 1, 98, 14, feet - 1, NEAR), feet);
        Halls.platform(s, hall, Sdf.box(-2, feet - 1, ISLAND0, 2, feet - 1, ISLAND1), feet);
        Halls.platform(s, hall, Sdf.box(-14, feet - 1, FAR, 14, feet - 1, 138), feet);
        s.box(-1, BOTTOM, ISLAND0, 1, feet - 3, ISLAND1, Blocks.POLISHED_DEEPSLATE);
        site.pits.add(Site.box(-13, BOTTOM - 4, 98, 13, feet - 8, 138));

        for (int i = 0; i < AT.length; i++) {
            int z = AT[i];
            s.box(-1, feet - 1, z + 1, 1, feet - 1, z + 6, Blocks.SPRUCE_PLANKS);
            s.box(0, feet - 1, z, 0, feet - 1, z + 7, Blocks.OCHRE_FROGLIGHT);
            s.set(0, feet - 1, z, PoolBlocks.AXLE.get().defaultBlockState());
            s.set(0, feet - 1, z + 7, PoolBlocks.AXLE.get().defaultBlockState().setValue(PoolBlocks.Axle.FACING, Direction.SOUTH));
            site.body(new Site.Body("shaft_" + i, new BlockPos(-1, feet - 1, z), new BlockPos(1, feet - 1, z + 7), 100, KinematicMover.turntable(Vec3.ZERO, Math.PI / HALF_TURN[i]), null, null));
        }
        site.link(0, feet, NEAR, 0, feet, ISLAND0).link(0, feet, ISLAND1, 0, feet, FAR);

        // The water beside them, off the wall into the drop, and what is behind it on this side.
        s.box(12, feet - 2, 101, 15, feet + 5, 106, Blocks.POLISHED_DEEPSLATE);
        s.box(13, feet - 1, 102, 14, feet - 1, 105, Blocks.SPRUCE_PLANKS);
        s.clear(12, feet, 102, 14, feet + 2, 105);
        s.set(14, feet + 3, 103, Blocks.OCHRE_FROGLIGHT);
        s.box(12, feet - 1, 102, 12, feet - 1, 105, Blocks.SPRUCE_PLANKS);
        s.box(12, feet, 102, 12, feet + 2, 105, Blocks.ICE);
        s.box(11, feet + 3, 102, 11, feet + 3, 105, Blocks.WAXED_COPPER_BLOCK);
        for (int side : new int[] {-11, 11}) s.box(side, BOTTOM + 1, 117, side, 12, 122, Blocks.ICE);
        site.stage("shaft_falls", o -> {
            for (int side : new int[] {-11, 11}) o.box(side, BOTTOM + 1, 117, side, 12, 122, Blocks.WATER);
            o.clear(12, feet, 102, 12, feet + 2, 105);
        });
        site.supply("thaw_behind", 14, feet, 104, Direction.WEST, SupplyKind.MONEY);
        site.link(10, feet, 103, 13, feet, 103);

        BlockPos[] levers = {new BlockPos(-4, feet, NEAR - 1), new BlockPos(2, feet, ISLAND0 + 1), new BlockPos(4, feet, FAR + 1)};
        for (int i = 0; i < levers.length; i++) {
            BlockPos at = levers[i];
            s.set(at.getX(), at.getY(), at.getZ(), PoolBlocks.lever(i == 1 ? Direction.WEST : Direction.NORTH, true));
            site.interacts.add(new Site.Interact("shaft_lever_" + i, at, (live, player) -> of(live).flip(levers)));
        }
        site.onSetup.add(live -> {
            ThawShaft shaft = new ThawShaft(live, feet);
            live.memory().put("thaw_shaft", shaft);
            for (int i = 0; i < AT.length; i++) live.drive("shaft_" + i, shaft.path(i));
            if (live.facts().has("thaw", "r3")) live.openDoor("r3_out");
        });
    }

    private KinematicMover.Path path(int piece) {
        return new KinematicMover.Path() {
            @Override
            public Vec3 offset(double seconds) {
                return Vec3.ZERO;
            }

            @Override
            public double yaw(double seconds) {
                return angle(piece);
            }

            @Override
            public double topSpeed() {
                return 0;
            }

            @Override
            public double topSpin() {
                return Math.PI / 4;
            }
        };
    }

    /** How far a piece is turned out of line now. */
    public double angle(int piece) {
        return frozen ? from[piece] : from[piece] + (live.level.getGameTime() - since) / 20.0 * Math.PI / HALF_TURN[piece];
    }

    /** From the nearest way of lying in line, which is the same after half a turn. */
    public static double off(double angle) {
        return angle - Math.round(angle / Math.PI) * Math.PI;
    }

    public boolean inLine(int piece) {
        return Math.abs(off(angle(piece))) < CLOSE;
    }

    public boolean frozen() {
        return frozen;
    }

    private void flip(BlockPos[] levers) {
        if (frozen) {
            frozen = false;
            since = live.level.getGameTime();
            live.stage("shaft_falls");
        } else {
            // Nobody is shut in behind the ice.
            AABB behind = live.site.world(Site.box(12, feet, 102, 14, feet + 2, 105));
            if (live.playersHere().stream().anyMatch(p -> p.getBoundingBox().intersects(behind))) return;
            for (int i = 0; i < AT.length; i++) from[i] = inLine(i) ? angle(i) - off(angle(i)) : angle(i);
            frozen = true;
            live.unstage("shaft_falls");
            if (inLine(1) && inLine(2) && live.facts().mark("thaw", "r3")) live.openDoor("r3_out");
        }
        BlockPos middle = new BlockPos(0, feet + 1, 116);
        live.sound(middle, frozen ? SoundEvents.GLASS_PLACE : SoundEvents.BUCKET_EMPTY, 1.6f, frozen ? 0.7f : 0.85f);
        if (frozen && (inLine(0) || inLine(1) && inLine(2))) live.sound(middle, SoundEvents.PISTON_EXTEND, 1.4f, 0.6f);
        List<Direction> faces = List.of(Direction.NORTH, Direction.WEST, Direction.NORTH);
        for (int i = 0; i < levers.length; i++) live.set(levers[i], PoolBlocks.lever(faces.get(i), frozen));
        live.level.getFluidTicks().clearArea(net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(
                live.site.world(new BlockPos(-13, BOTTOM - 2, 98)), live.site.world(new BlockPos(16, 15, 138))));
    }
}
