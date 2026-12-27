package com.killclaude.rooms.sets;

import com.killclaude.combat.belt.BeltBlock;
import com.killclaude.combat.belt.Belts;
import com.killclaude.combat.keg.KegEntity;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Onb;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One room of a layout while it is being written: a small level of its own, whose doorway is five wide on x -2 to 2 with
 * its floor at y 0, and which goes north from z 0. The first free row inside is z {@value #INSIDE}. Everything has to stand
 * between the two doorways' planes. {@link Layout} turns it and sets it into the branch.
 *
 * <p>A room may hold doors, fights, a boss, supplies, arrivals, portals, pits, stages, routes, buttons, wools and cameras.
 * What only runs in the game (a boss's arena) asks {@link #at} for its places then.
 */
public final class Piece {
    /** The first row of a room behind its doorway: three blocks of wall and one for the way in. */
    public static final int INSIDE = -5;

    /** Where the next room begins: the last cell of this one, feet high, and the way on. */
    record Exit(BlockPos cell, Direction way) {}

    /** @param fight only refilled while this is on. Null: always, a few seconds after it burst */
    record KegSpot(Vec3 at, @org.jetbrains.annotations.Nullable String fight) {}

    /** A paper wall that a keg close by tears open. */
    record Plug(String door, Vec3 at) {}

    /** @param at on top of its post, the middle of the target's underside */
    record SwitchSpot(Vec3 at, String room) {}

    /**
     * @param under who is hit
     * @param head  what its shaft fills while it is down, two blocks above the floor and more
     * @param waits comes down on whoever steps under it, not in a rhythm
     */
    record Press(AABB under, List<BlockPos> head, int offset, boolean waits) {}

    public final String id;
    public final Site site;
    public final Sculpt s;
    /** What this place in the branch asks of a fight: it gets harder along the way, whichever room stands there. */
    public final Strength strength;
    final List<KegSpot> kegs = new ArrayList<>();
    final List<Plug> plugs = new ArrayList<>();
    final List<BlockPos> belts = new ArrayList<>();
    final List<SwitchSpot> switches = new ArrayList<>();
    final List<Press> presses = new ArrayList<>();
    Exit exit;
    Turn turn;
    private boolean fights;

    /** @param budget threat for one player, over all waves */
    public record Strength(int budget, int waves) {}

    Piece(String id, Look look, long seed, Strength strength) {
        this.id = id;
        this.strength = strength;
        this.site = new Site(id, BlockPos.ZERO, seed);
        this.s = site.sculpt;
        s.look = look;
    }

    /** Where a place of this room ended up in the branch. Only once the layout stands. */
    public Vec3 at(Vec3 local) {
        return turn.at(local);
    }

    public AABB at(AABB local) {
        return turn.at(local);
    }

    public BlockPos at(BlockPos local) {
        return turn.at(local);
    }

    /** The way in. Call it after the room behind it is hollow. {@code gated}: a fight shuts it behind you. */
    public void enter(boolean gated) {
        fights = gated;
        Halls.corridor(s, 0, 0, 0, INSIDE - 1, 1);
        if (gated) Halls.gate(site, s, id + "_in", 0, 1, -2, Direction.SOUTH, false);
        else Onb.doorFrame(s, -2, 1, -2, Direction.SOUTH, 5, 4, 1);
        Halls.mouth(s, 0, 1, INSIDE, Direction.NORTH);
    }

    /**
     * The way out, once. Shut until the fight is won if there is one.
     *
     * @param x,z the last free block of the room in the middle of the opening
     */
    public void exit(int x, int feet, int z, Direction way) {
        int dx = way.getStepX(), dz = way.getStepZ();
        Halls.corridor(s, x - dx, z - dz, x + dx * 5, z + dz * 5, feet);
        if (fights) Halls.gate(site, s, id + "_out", x + dx * 3, feet, z + dz * 3, way.getOpposite(), true);
        else Onb.doorFrame(s, x + dx * 3 - way.getClockWise().getStepX() * 2, feet, z + dz * 3 - way.getClockWise().getStepZ() * 2, way.getOpposite(), 5, 4, 1);
        Halls.mouth(s, x, feet, z, way.getOpposite());
        end(x + dx * 5, feet, z + dz * 5, way);
    }

    /** The bare end of a passage. */
    void end(int x, int feet, int z, Direction way) {
        exit = new Exit(new BlockPos(x, feet, z), way);
    }

    /** The room's fight, as strong as its place in the branch says. */
    public void fight(AABB trigger, Site.Spawn... spawns) {
        site.fights.add(new Site.Fight(id, trigger, List.of(id + "_in"), List.of(id + "_out"), List.of(spawns), strength.budget, strength.waves, false, null, null));
    }

    /** A keg stands here, and comes back while the fight lasts. In a room without one it always comes back. */
    public void keg(int x, int feet, int z) {
        kegs.add(new KegSpot(Site.mid(x, feet, z), fights ? id : null));
    }

    /** A floor that runs {@code way} until a switch of this room is hit. Lay it after the chutes it leads to. */
    public void belt(int x0, int z0, int x1, int z1, int feet, Direction way) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) belt(x, z, feet, way);
    }

    public void belt(int x, int z, int feet, Direction way) {
        s.set(x, feet - 1, z, Belts.BELT.get().defaultBlockState().setValue(BeltBlock.FACING, way));
        belts.add(new BlockPos(x, feet - 1, z));
    }

    /** A post with a target on it. Hit it, and every belt of the room turns round. */
    public void turner(int x, int feet, int z) {
        s.set(x, feet, z, s.look.stand);
        switches.add(new SwitchSpot(Site.mid(x, feet + 1, z), id));
    }

    /** A hole that ends whatever enemy falls in and puts a player back. */
    public void chute(int x0, int z0, int x1, int z1, int feet) {
        s.box(x0 - 2, feet - 10, z0 - 2, x1 + 2, feet - 2, z1 + 2, s.look.under);
        s.box(x0 - 1, feet - 1, z0 - 1, x1 + 1, feet - 1, z1 + 1, s.look.rim);
        s.box(x0, feet - 9, z0, x1, feet - 1, z1, net.minecraft.world.level.block.Blocks.AIR);
        s.box(x0, feet - 10, z0, x1, feet - 10, z1, s.look.dark);
        for (int x = x0 + 1; x <= x1; x += 3) for (int z = z0 + 1; z <= z1; z += 3) s.set(x, feet - 10, z, s.look.light);
        site.pits.add(Site.box(x0, feet - 10, z0, x1, feet - 5, z1));
    }

    /**
     * A press that hangs from the ceiling. Black and yellow on the floor beside it shows where it comes down.
     *
     * @param offset where in the rhythm it starts, in ticks
     * @param waits  comes down on whoever steps under it instead
     */
    public void press(int x0, int z0, int x1, int z1, int feet, int ceiling, int offset, boolean waits) {
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                boolean edge = x < x0 || x > x1 || z < z0 || z > z1;
                if (edge && !(s.v.get(x, feet - 1, z).getBlock() instanceof BeltBlock)) s.set(x, feet - 1, z, BuildingBlocks.HAZARD_STRIPE.get());
                if (edge) continue;
                s.set(x, feet + 6, z, BuildingBlocks.HAZARD_STRIPE.get());
                s.box(x, feet + 7, z, x, ceiling, z, s.look.shaft);
            }
        }
        List<BlockPos> head = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(x0, feet + 2, z0, x1, feet + 5, z1)) head.add(p.immutable());
        presses.add(new Press(new AABB(x0, feet, z0, x1 + 1, feet + 2, z1 + 1), head, offset, waits));
    }

    /** A wall of paper that opens when a keg bursts within five blocks of its middle. */
    public void plug(String name, int x0, int y0, int z0, int x1, int y1, int z1, Mix paper) {
        BlockState state = paper.at(x0, y0, z0, s.seed, s.depth);
        String door = id + "_" + name;
        site.door(door, x0, y0, z0, x1, y1, z1, state, true);
        plugs.add(new Plug(door, new Vec3((x0 + x1 + 1) / 2.0, y0 + 1, (z0 + z1 + 1) / 2.0)));
    }

    /** Takes off the shut ends of its passages, so that the next room's can begin there. */
    void trim(boolean start) {
        LongArrayList gone = new LongArrayList();
        site.volume.forEachSection((key, states) -> {
            int sx = SectionPos.x(key) << 4, sy = SectionPos.y(key) << 4, sz = SectionPos.z(key) << 4;
            for (int i = 0; i < 4096; i++) {
                if (states[i] == null) continue;
                int x = sx + (i & 15), z = sz + (i >> 4 & 15);
                boolean before = !start && z > 0;
                boolean beyond = exit != null && (x - exit.cell.getX()) * exit.way.getStepX() + (z - exit.cell.getZ()) * exit.way.getStepZ() > 0;
                if (before || beyond) gone.add(BlockPos.asLong(x, sy + (i >> 8), z));
            }
        });
        for (long p : gone) site.volume.set(BlockPos.getX(p), BlockPos.getY(p), BlockPos.getZ(p), null);
    }

    /** For a boss that brings kegs of its own: this room's are gone, and stay gone. */
    public static void noMoreKegs(LiveSite live, String room) {
        KegRack.of(live).close(room);
    }

    /** @param other whether a room's belts are to run the other way than they were built, whoever turned them last */
    public static void turnBelts(LiveSite live, String room, boolean other) {
        BeltRack.of(live).turn(room, other);
    }

    /** Puts one down that belongs to nobody's spot but tears paper like the others. */
    public static KegEntity extraKeg(LiveSite live, Vec3 world) {
        return KegRack.of(live).extra(world);
    }
}
