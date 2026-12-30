package com.killclaude.physics;

import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Test platforms for the playground's platform yard: each one stamps a deck, hands it to Sable and
 * puts it on a {@link KinematicMover} path. Stand-ins until the room kit's {@code Phys.platform} and
 * {@code Phys.ring} pieces exist (ROOM_KIT §5a). The yard's docks are built around these numbers.
 */
public enum PlatformProps {
    /** A 5x5 deck that runs back and forth between two docks. */
    SHUTTLE,
    /** A 4x4 deck that goes up to a tower landing and back down. */
    LIFT,
    /** A round deck, 7 across, that turns on the spot just above the floor. */
    TURNTABLE;

    public static final int SHUTTLE_SIZE = 5;
    /** Blocks between the two docks, so the deck's run is this minus its own length. */
    public static final int SHUTTLE_LANE = 22;
    public static final int LIFT_SIZE = 4;
    public static final int LIFT_RISE = 10;
    /** The turntable is cut from a square this wide; its centre is the square's centre. */
    public static final int TURNTABLE_BOX = 8;

    /** Gap left between a deck and a dock: wide enough not to rub, narrow enough to walk across. */
    private static final double GAP = 0.25;
    /**
     * Every platform is this heavy, whatever it is built from (the room kit's "mass does not change
     * with the skin"). Heavy next to a crate (0.5), so cargo landing on a deck barely nudges it.
     */
    public static final double PLATFORM_MASS = 100.0;

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final BlockState DECK = Blocks.WAXED_CUT_COPPER.defaultBlockState();
    private static final BlockState DECK_MARK = Blocks.WAXED_COPPER_BULB.defaultBlockState();

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Builds the deck with its lowest north-west corner at {@code min} and starts it on its path.
     * Replaces whatever {@code owner} had before.
     *
     * @return the deck's body id, or null if Sable assembled nothing
     */
    public @Nullable UUID spawn(ServerLevel level, BlockPos min, String owner) {
        PhysicsRegistry.remove(level, owner);
        BlockPos max;
        KinematicMover.Path path;
        switch (this) {
            case SHUTTLE -> {
                max = min.offset(SHUTTLE_SIZE - 1, 0, SHUTTLE_SIZE - 1);
                fill(level, min, max, false);
                path = KinematicMover.shuttle(new Vec3(0, 0, GAP), new Vec3(0, 0, SHUTTLE_LANE - SHUTTLE_SIZE - GAP), 3.0, 2.0);
            }
            case LIFT -> {
                max = min.offset(LIFT_SIZE - 1, 0, LIFT_SIZE - 1);
                fill(level, min, max, false);
                path = KinematicMover.shuttle(new Vec3(GAP, 0, GAP), new Vec3(GAP, LIFT_RISE, GAP), 2.5, 3.0);
            }
            default -> {
                max = min.offset(TURNTABLE_BOX - 1, 0, TURNTABLE_BOX - 1);
                fill(level, min, max, true);
                // Lifted a little so the disc does not drag on the floor.
                path = KinematicMover.turntable(new Vec3(0, 0.15, 0), 0.5);
            }
        }
        UUID body = SableBridge.assemble(level, min, max, min, "kc_platform_" + id());
        if (body == null) return null;
        SableBridge.setMass(level, body, PLATFORM_MASS);
        KinematicMover.start(level, body, path);
        if (this == LIFT) PlatformGuard.watch(level, body, min, max, 0, LIFT_RISE);
        return PhysicsRegistry.track(level, owner, body);
    }

    /** A flat deck with its centre marked; {@code round} keeps only the blocks inside the inscribed circle. */
    private static void fill(ServerLevel level, BlockPos min, BlockPos max, boolean round) {
        double cx = (min.getX() + max.getX() + 1) / 2.0;
        double cz = (min.getZ() + max.getZ() + 1) / 2.0;
        // A little under the half-width, so no block corner sticks out past the disc's flat sides.
        double radiusSqr = round ? 12.4 : Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            double dx = pos.getX() + 0.5 - cx;
            double dz = pos.getZ() + 0.5 - cz;
            if (dx * dx + dz * dz > radiusSqr) continue;
            // A line of marked blocks from the centre to one edge shows which way a turntable faces.
            boolean mark = Math.abs(dx) < 1.0 && dz < 1.0;
            level.setBlock(pos, mark ? DECK_MARK : DECK, FLAGS);
        }
    }

    /**
     * Drops loose crates onto a deck, wherever it is right now.
     *
     * @return how many crates were made
     */
    public static int cargo(ServerLevel level, UUID deck, String owner, int count) {
        Vec3 centre = SableBridge.position(level, deck);
        if (centre == null) return 0;
        int made = 0;
        for (int i = 0; i < count; i++) {
            // One block of air between the deck and the crate, so it lands rather than starts in contact.
            BlockPos pos = BlockPos.containing(centre.x + CARGO_SPOTS[i % CARGO_SPOTS.length][0], centre.y + 1.6 + (i / CARGO_SPOTS.length) * 2,
                    centre.z + CARGO_SPOTS[i % CARGO_SPOTS.length][1]);
            if (!level.getBlockState(pos).isAir()) continue;
            level.setBlock(pos, Blocks.OAK_PLANKS.defaultBlockState(), FLAGS);
            if (PhysicsRegistry.track(level, owner, SableBridge.assemble(level, pos, pos, pos, "kc_cargo")) != null) made++;
        }
        return made;
    }

    private static final double[][] CARGO_SPOTS = {{-1.0, -1.0}, {1.0, 1.0}, {0.0, 0.0}, {1.0, -1.0}, {-1.0, 1.0}};

    /** Spots on a deck for riders, wherever the deck is right now: standing positions, on the deck's top face. */
    public static Vec3[] riderSpots(ServerLevel level, UUID deck, int count) {
        Vec3 centre = SableBridge.position(level, deck);
        if (centre == null) return new Vec3[0];
        Vec3[] spots = new Vec3[count];
        for (int i = 0; i < count; i++) {
            double[] spot = RIDER_SPOTS[i % RIDER_SPOTS.length];
            spots[i] = new Vec3(centre.x + spot[0], centre.y + 0.6, centre.z + spot[1]);
        }
        return spots;
    }

    private static final double[][] RIDER_SPOTS = {{-1.5, 1.5}, {1.5, 1.5}, {0.0, -1.5}, {1.5, -1.5}, {-1.5, -1.5}};
}
