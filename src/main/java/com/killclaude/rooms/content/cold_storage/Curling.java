package com.killclaude.rooms.content.cold_storage;

import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.content.branches.rink.RinkTuning;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Frost;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.phys.Vec3;

/**
 * A curling sheet on the open lake (docs/layers/cold_storage/README.md §6): three stones at one end, a ring at the other.
 * All three lying in it open the case beside it. A hit sends a stone 24 to 30 blocks, all of which is ring or the board behind
 * it, and walking into one sends it less far: what counts is the aim. A snowman stands in the middle stone's way, and stones
 * knock each other out. The bell puts them back.
 */
final class Curling {
    private Curling() {}

    private static final int X = 44, HALF = 6, SOUTH = 3, RING = -26, NORTH = -29, GUARD = -12, ICE = ColdStorage.LAKE, FEET = ICE + 1;
    /** From the ring's middle to a stone's. */
    private static final double IN = 5.2;
    private static final int LOOK = 10;
    private static final String CASE = "curling_case", STONE = "curling_";
    private static final BlockPos BELL = new BlockPos(X - HALF - 1, FEET + 1, 1);

    static boolean near(int x, int z) {
        return x >= X - HALF - 6 && x <= X + HALF + 3 && z >= NORTH - 3 && z <= SOUTH + 3;
    }

    static void build(Site site, Sculpt s) {
        s.clear(X - HALF - 1, FEET, NORTH - 1, X + HALF + 1, FEET + 4, SOUTH);
        for (int z = NORTH; z <= SOUTH; z++) for (int x = X - HALF; x <= X + HALF; x++) {
            double r = Math.hypot(x - X, z - RING);
            // Blue ice slides like the rest of it, so the ring can be painted with it.
            boolean line = r <= 4.9 && r > 3.8 || r <= 1.2 || z == 0;
            s.set(x, ICE, z, z > 0 ? Blocks.SNOW_BLOCK : line ? Blocks.BLUE_ICE : Blocks.PACKED_ICE);
        }
        // Boards of snow, so that no stone leaves for the arena.
        s.box(X - HALF - 1, FEET, NORTH - 1, X - HALF - 1, FEET, 0, Blocks.SNOW_BLOCK);
        s.box(X + HALF + 1, FEET, NORTH - 1, X + HALF + 1, FEET, 0, Blocks.SNOW_BLOCK);
        s.box(X - HALF - 1, FEET, NORTH - 1, X + HALF + 1, FEET + 1, NORTH - 1, Blocks.SNOW_BLOCK);
        for (int z : new int[] {NORTH - 1, -15, 0}) for (int side = -1; side <= 1; side += 2) s.set(X + side * (HALF + 1), FEET + (z < NORTH ? 2 : 1), z, Blocks.LANTERN);

        s.set(X, FEET, GUARD, Blocks.WHITE_WOOL);
        s.set(X, FEET + 1, GUARD, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.SOUTH));

        for (int i = 0; i < 3; i++) {
            BlockPos at = new BlockPos(X - 3 + 3 * i, FEET, 0);
            s.set(at.getX(), FEET, at.getZ(), RinkTuning.STONE_BLOCK);
            site.body(new Site.Body(STONE + i, at, at, RinkTuning.STONE_MASS, null, null, null));
        }
        s.box(BELL.getX(), ICE, BELL.getZ(), BELL.getX(), FEET, BELL.getZ(), Frost.TIMBER);
        s.set(BELL.getX(), BELL.getY(), BELL.getZ(), Blocks.BELL);
        site.interacts.add(new Site.Interact("curling_back", BELL, (live, player) -> live.resetBodies(STONE)));

        // The case: glass on three sides, and in front the pane that goes.
        int cx = X - HALF - 3, cz = -23;
        s.box(cx - 1, ICE, cz - 1, cx + 1, ICE, cz + 1, Blocks.SNOW_BLOCK);
        s.clear(cx - 3, FEET, cz - 1, cx - 2, FEET + 2, cz + 1);
        s.box(cx - 1, FEET, cz - 1, cx + 1, FEET + 2, cz + 1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        s.box(cx - 1, FEET + 3, cz - 1, cx + 1, FEET + 3, cz + 1, Blocks.SNOW_BLOCK);
        s.clear(cx - 1, FEET, cz, cx, FEET + 2, cz);
        site.door(CASE, cx - 1, FEET, cz, cx - 1, FEET + 2, cz, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), true);
        site.supply("curling", cx, FEET, cz, Direction.WEST, Site.SupplyKind.MONEY);
        site.arrival("curling", X + 0.5, FEET, SOUTH + 0.5, 180);
        site.camera("curling", X - 9, FEET + 7, 8, X, FEET, -14);

        site.onSetup.add(live -> {
            if (live.facts().has("progress", CASE)) live.openDoor(CASE);
            else live.after(LOOK, () -> look(live));
        });
    }

    private static void look(LiveSite live) {
        for (int i = 0; i < 3; i++) {
            UUID id = live.bodyId(STONE + i);
            Vec3 at = id == null ? null : SableBridge.position(live.level, id);
            Vec3 middle = live.site.world(new Vec3(X + 0.5, FEET + 0.5, RING + 0.5));
            if (at == null || at.subtract(middle).horizontalDistance() > IN) {
                live.after(LOOK, () -> look(live));
                return;
            }
        }
        won(live);
    }

    private static void won(LiveSite live) {
        if (!live.facts().mark("progress", CASE)) return;
        live.openDoor(CASE);
        live.sound(new BlockPos(X, FEET, RING), SoundEvents.BELL_BLOCK, 2, 1.2f);
        Vec3 at = live.site.world(new Vec3(X + 0.5, FEET + 1, RING + 0.5));
        live.level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y, at.z, 60, 2, 0.6, 2, 0.12);
    }
}
