package com.killclaude.rooms.content.branches.wreck;

import com.killclaude.rooms.content.branches.wreck.BallMaze.Cell;
import com.killclaude.rooms.content.branches.wreck.BallMaze.Run;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The box with the ball on the galley's bulkhead: {@link BallMaze} in blocks. Server thread only. */
public final class Galley {
    /** The layer the ball runs in, right behind the glass. */
    private static final int Z = Hull.Hold.GALLEY.to + 1;
    private static final int LEFT = -(BallMaze.WIDE / 2), TOP = 4;
    private static final Block BALL = Blocks.GOLD_BLOCK, PATH = Blocks.SMOOTH_QUARTZ;
    static final String FACT = "galley";
    /** Ticks for each cell, and until the first: by then the ship has stopped turning. */
    private static final int PACE = 2, AFTER = Ship.TURNS;

    private final Ship ship;
    private final BallMaze maze = new BallMaze();
    private Cell shown;

    static void build(Hull hull) {
        hull.box(LEFT - 1, TOP - BallMaze.HIGH, Z, -LEFT + 1, TOP + 1, Z, Blocks.STRIPPED_DARK_OAK_WOOD);
        hull.box(LEFT - 1, TOP - BallMaze.HIGH, Z - 1, -LEFT + 1, TOP + 1, Z - 1, Blocks.STRIPPED_DARK_OAK_WOOD);
        hull.box(LEFT, TOP - BallMaze.HIGH + 1, Z - 1, -LEFT, TOP, Z - 1, Blocks.GLASS);
        for (int y = 0; y < BallMaze.HIGH; y++) for (int x = 0; x < BallMaze.WIDE; x++) hull.set(LEFT + x, TOP - y, Z, block(new Cell(x, y)).defaultBlockState());
    }

    private static Block block(Cell c) {
        return switch (BallMaze.at(c.x(), c.y())) {
            case '#' -> Blocks.DARK_OAK_PLANKS;
            case 'x' -> Blocks.BLACK_CONCRETE;
            case 'G' -> Blocks.EMERALD_BLOCK;
            default -> PATH;
        };
    }

    Galley(Ship ship) {
        this.ship = ship;
        if (done()) {
            ship.live.openDoor("galley_out");
            return;
        }
        ship.live.after(5, () -> put(maze.fresh(ship.side()).end()));
        ship.onRoll((from, to) -> {
            if (done()) return;
            // Rolls for the other holds don't solve it by accident: with nobody here, the ball is back at the start.
            if (manned()) play(maze.lean(to), AFTER);
            else put(maze.fresh(to).end());
        });
    }

    private boolean manned() {
        double from = ship.live.site.world(new Vec3(0, 0, Hull.Hold.GALLEY.from - 1)).z, to = ship.live.site.world(new Vec3(0, 0, Hull.Hold.GALLEY.to + 1)).z;
        return ship.aboard().stream().anyMatch(p -> !p.isSpectator() && p.getZ() >= from && p.getZ() <= to);
    }

    public boolean done() {
        return ship.live.facts().has(Wreck.ID, FACT);
    }

    /** For the robot: the shortest way from here. */
    public java.util.List<Integer> solution() {
        return maze.solution(ship.side());
    }

    private void put(Cell cell) {
        if (shown != null) ship.set(LEFT + shown.x(), TOP - shown.y(), Z, block(shown).defaultBlockState());
        shown = cell;
        if (cell != null) ship.set(LEFT + cell.x(), TOP - cell.y(), Z, BALL.defaultBlockState());
    }

    private Vec3 at(Cell cell) {
        return ship.at(LEFT + cell.x(), TOP - cell.y(), Z - 1);
    }

    private void play(Run run, int wait) {
        int cells = run.cells().size() - 1;
        ship.hold(wait + cells * PACE + 4);
        for (int i = 1; i <= cells; i++) {
            Cell cell = run.cells().get(i);
            ship.live.after(wait + i * PACE, () -> {
                put(cell);
                ship.live.sound(net.minecraft.core.BlockPos.containing(at(cell)), SoundEvents.WOOD_STEP, 1.4f, 0.6f);
            });
        }
        ship.live.after(wait + cells * PACE + 1, () -> ended(run));
    }

    private void ended(Run run) {
        Vec3 at = at(run.end());
        net.minecraft.core.BlockPos block = net.minecraft.core.BlockPos.containing(at);
        Vec3 world = ship.live.site.world(at);
        if (run.home()) {
            ship.live.facts().mark(Wreck.ID, FACT);
            ship.live.sound(block, SoundEvents.BELL_BLOCK, 2f, 1.2f);
            ship.live.sound(block, SoundEvents.PLAYER_LEVELUP, 1f, 1.2f);
            ship.live.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, world.x, world.y, world.z, 20, 1.2, 1.2, 0.4, 0);
            ship.live.openDoor("galley_out");
            return;
        }
        if (!run.lost()) {
            if (run.cells().size() > 1) ship.live.sound(block, SoundEvents.WOOD_HIT, 1.6f, 0.7f);
            return;
        }
        ship.live.sound(block, SoundEvents.BARREL_CLOSE, 1.6f, 0.6f);
        ship.live.level.sendParticles(ParticleTypes.SMOKE, world.x, world.y, world.z, 12, 0.3, 0.3, 0.2, 0.01);
        put(null);
        ship.hold(20);
        ship.live.after(12, () -> {
            // It drops in at the top and runs as the ship lies.
            Run fresh = maze.fresh(ship.side());
            put(fresh.cells().getFirst());
            play(fresh, 4);
        });
    }
}
