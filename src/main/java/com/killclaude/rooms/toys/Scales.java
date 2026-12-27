package com.killclaude.rooms.toys;

import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.building.PuzzleTile;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A bin and a platform on the same scales: every crate in the bin lifts the platform a third of the way. With all three it is won for good,
 * and from then on the platform goes up and down by itself, so nobody who comes later is stuck below.
 */
public final class Scales extends Show {
    /** @param tiles one lights up for each crate */
    public record Plan(String id, AABB bin, List<BlockPos> tiles, int rise, Consumer<LiveSite> won) {
        /** Adds the platform and starts it with every run. {@code feet} is where the platform's top is flush. */
        public void build(Site site, Sculpt s, int x0, int z0, int x1, int z1, int feet) {
            Halls.deck(site, s, id, x0, z0, x1, z1, feet, KinematicMover.hold());
            site.laterPaths.put(id, KinematicMover.shuttle(new Vec3(0, FLOAT, 0), new Vec3(0, rise, 0), SPEED, DWELL));
            for (BlockPos tile : tiles) s.set(tile.getX(), tile.getY(), tile.getZ(), BuildingBlocks.PUZZLE_TILE.get().showing(PuzzleTile.Mark.OFF));
            int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
            site.link(cx, feet, cz, cx, feet + rise, cz);
            site.onSetup.add(live -> live.play(new Scales(live, this)));
        }
    }

    /** A hair above the floor it left, so its underside never grinds on what is below. */
    private static final double SPEED = 2.4, DWELL = 2.5, FLOAT = 0.05;

    private final Plan plan;
    private final Lift lift;
    private int crates;
    private boolean won;

    private Scales(LiveSite live, Plan plan) {
        super(live);
        this.plan = plan;
        this.lift = new Lift();
        this.won = live.facts().has("progress", plan.id());
        live.drive(plan.id(), lift);
        if (!won) return;
        lights();
        plan.won().accept(live);
    }

    /** Climbs to where the crates want it and stays there; once won, it rides up and down for ever. One path for both, because a new one would start from where the platform is then. */
    private final class Lift implements KinematicMover.Path {
        private double last, at = FLOAT, waited;
        private boolean up = true;

        @Override
        public Vec3 offset(double seconds) {
            // A path that starts over after its body was built again counts from zero.
            double passed = Math.clamp(seconds - last, 0, 0.1);
            last = seconds;
            double want = won ? up ? plan.rise() : FLOAT : Math.max(FLOAT, plan.rise() * Math.min(crates, plan.tiles().size()) / (double) plan.tiles().size());
            at += Math.clamp(want - at, -SPEED * passed, SPEED * passed);
            waited = won && at == want ? waited + passed : 0;
            if (waited > DWELL) {
                waited = 0;
                up = !up;
            }
            return new Vec3(0, at, 0);
        }

        @Override
        public double topSpeed() {
            return SPEED;
        }
    }

    @Override
    protected boolean play() {
        if (won) return true;
        if (t % 5 != 0 || site.playersHere().isEmpty()) return false;
        AABB bin = site.site.world(plan.bin());
        int now = 0;
        for (SableBridge.Body body : SableBridge.bodies(site.level)) if (bin.contains(body.position()) && isCrate(body.id())) now++;
        if (now == crates) return false;
        site.sound(BlockPos.containing(plan.bin().getCenter()), now > crates ? SoundEvents.NOTE_BLOCK_XYLOPHONE.value() : SoundEvents.NOTE_BLOCK_BASS.value(), 1.6f, 0.7f + 0.25f * now);
        crates = now;
        for (int i = 0; i < plan.tiles().size(); i++) site.set(plan.tiles().get(i), BuildingBlocks.PUZZLE_TILE.get().showing(i < now ? PuzzleTile.Mark.ON : PuzzleTile.Mark.OFF));
        if (now < plan.tiles().size()) return false;
        won = true;
        site.facts().mark("progress", plan.id());
        lights();
        plan.won().accept(site);
        return true;
    }

    private void lights() {
        for (BlockPos tile : plan.tiles()) site.set(tile, BuildingBlocks.PUZZLE_TILE.get().showing(PuzzleTile.Mark.DONE));
    }

    private boolean isCrate(UUID id) {
        var block = SableBridge.block(site.level, id);
        return block != null && block.is(RoomBlocks.PUSH_CRATE.get());
    }
}
