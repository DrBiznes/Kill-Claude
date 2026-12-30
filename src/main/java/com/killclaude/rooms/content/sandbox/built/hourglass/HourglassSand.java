package com.killclaude.rooms.content.sandbox.built.hourglass;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sand.SandGlass;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What The Hourglass does with its sand in one run: it runs out in the middle of the fight below, and afterwards a stone figure on the
 * ring shows what the boss upstairs will do. Server thread only.
 */
public final class HourglassSand {
    /**
     * @param middle the lowest sand of the lower glass, in its middle
     * @param inside all of the branch
     */
    record Plan(BlockPos middle, AABB inside) {}

    /** In ticks: until the first sand comes, how long it stays up, how long it takes to run out, and how fast a wheel is. */
    private static final int FIRST = 90, STAYS = 80, RUNS_OUT = 340, FILLS = 70, EMPTIES = 50;
    private static final int FALL = 24, HINT_FIRST = 60, HINT_EVERY = 500;
    /** How far the figure goes into the neck, and so how far it still sticks out. */
    private static final int STUCK = 2;
    /** From its foot up: how far each layer reaches, and what it is of. */
    private static final int[] WIDE = {1, 1, 0, 0, 0};
    private static final BlockState[] STONE = {Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), Blocks.STONE_BRICKS.defaultBlockState(),
            Blocks.STONE_BRICKS.defaultBlockState(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState()};

    /** The figure: not there, falling, standing on the sand, stuck in the neck. */
    private enum Figure { AWAY, FALLING, STANDS, STUCK }

    private final LiveSite live;
    private final Plan plan;
    private Figure figure = Figure.AWAY;
    /** Feet of the figure over the lowest sand. */
    private int figureAt = Integer.MIN_VALUE;
    private int now, fightFrom = -1, fullSince = -1, fell, hintAt;

    private HourglassSand(LiveSite live, Plan plan) {
        this.live = live;
        this.plan = plan;
    }

    static void add(Site site, Plan plan) {
        // After the glasses themselves, which are set up in the order they were authored.
        site.onSetup.add(live -> {
            HourglassSand sand = new HourglassSand(live, plan);
            live.memory().put("hourglass", sand);
            if (live.isCleared(Hourglass.LOWER)) sand.after();
            sand.again();
        });
    }

    public static HourglassSand of(LiveSite live) {
        return (HourglassSand) live.memory().get("hourglass");
    }

    private void again() {
        live.after(1, () -> {
            tick();
            again();
        });
    }

    private SandGlass well() {
        return SandGlass.of(live, "well");
    }

    private SandGlass low() {
        return SandGlass.of(live, "low");
    }

    private void tick() {
        List<ServerPlayer> here = live.playersHere().stream().filter(p -> !p.isSpectator() && live.site.world(plan.inside()).contains(p.position())).toList();
        if (here.isEmpty()) return;
        now++;
        boolean fight = live.fighting(Hourglass.LOWER);
        if (fight && fightFrom < 0) begin();
        if (fight) runOut();
        if (figure != Figure.AWAY) figure();
    }

    // ---- The fight ---------------------------------------------------------------------------------

    private void begin() {
        fightFrom = now;
        fullSince = -1;
        // The well is the floor now.
        well().put(well().top());
        well().onWheel((player, wheel) -> {});
        low().onWheel((player, wheel) -> {
            // The low wheels fill, the high ones empty.
            if (wheel < 2) low().run(low().top(), FILLS);
            else low().run(0, EMPTIES);
        });
        say("fight");
    }

    /** It always runs out again, a while after it was full. */
    private void runOut() {
        SandGlass low = low();
        if (now == fightFrom + FIRST) low.run(low.top(), FILLS * 2);
        if (low.height() < low.top()) {
            fullSince = -1;
        } else if (fullSince < 0) {
            fullSince = now;
        } else if (now == fullSince + STAYS) {
            low.run(0, RUNS_OUT);
        }
    }

    /** The fight is won: the glass fills once more, and something heavy comes with the sand. */
    void won() {
        low().run(low().top(), FILLS);
        low().onWheel((player, wheel) -> {
            if (figure == Figure.STANDS) low().run(0, 90);
        });
        figure = Figure.FALLING;
        fell = -1;
        hintAt = now + HINT_FIRST;
    }

    // ---- The figure on the ring --------------------------------------------------------------------

    private void figure() {
        SandGlass low = low();
        switch (figure) {
            case FALLING -> {
                if (low.moving()) return;
                if (fell < 0) fell = now;
                int left = FALL - (now - fell);
                // Out of the neck, slowly at first.
                int up = (int) Math.round(low.height() + 5 * (left / (double) FALL));
                stand(up);
                if (left > 0) return;
                figure = Figure.STANDS;
                thud(0.6f);
                say("figure");
                hintAt = now + HINT_EVERY;
            }
            case STANDS -> {
                int up = (int) Math.floor(low.height() + 0.01);
                if (low.height() > 0) {
                    stand(up);
                } else {
                    // It goes on down when the sand has gone from under it, and there it stays.
                    stand(-STUCK);
                    figure = Figure.STUCK;
                    thud(0.45f);
                    live.facts().mark("progress", "hourglass_figure");
                    live.openDoor("glass_out");
                    low.onWheel(null);
                    say("stuck");
                }
                if (now >= hintAt) {
                    hintAt = now + HINT_EVERY;
                    say("figure");
                }
            }
            default -> {}
        }
    }

    /** Puts it with its foot this far over the lowest sand. Its lower part is in the well's sand when it is stuck. */
    private void stand(int up) {
        if (up == figureAt) return;
        figureAt = up;
        Map<BlockPos, BlockState> above = new HashMap<>(), below = new HashMap<>();
        for (int h = 0; h < WIDE.length; h++) {
            for (int dx = -WIDE[h]; dx <= WIDE[h]; dx++) {
                for (int dz = -WIDE[h]; dz <= WIDE[h]; dz++) (up + h < 0 ? below : above).put(plan.middle().offset(dx, up + h, dz), STONE[h]);
            }
        }
        low().things(above);
        well().things(below);
        // Nobody may end up inside it.
        for (ServerPlayer player : live.playersHere()) {
            Vec3 middle = live.site.world(Vec3.atBottomCenterOf(plan.middle().above(up)));
            if (!new AABB(middle.x - 1.5, middle.y, middle.z - 1.5, middle.x + 1.5, middle.y + WIDE.length, middle.z + 1.5).intersects(player.getBoundingBox())) continue;
            Vec3 out = player.position().subtract(middle).multiply(1, 0, 1);
            out = out.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : out.normalize();
            live.run.teleport(player, new Vec3(middle.x + out.x * 2.6, middle.y + 0.1, middle.z + out.z * 2.6), player.getYRot());
        }
    }

    private void thud(float pitch) {
        live.sound(plan.middle().above(figureAt), SoundEvents.ANVIL_LAND, 1.2f, pitch);
        Vec3 at = live.site.world(Vec3.atBottomCenterOf(plan.middle().above(Math.max(0, figureAt))));
        live.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), at.x, at.y + 0.3, at.z, 60, 1.6, 0.2, 1.6, 0.1);
    }

    /** As it is once all this has happened, for a run that was left and opened again. */
    private void after() {
        figure = Figure.STUCK;
        well().put(well().top());
        well().onWheel((player, wheel) -> {});
        stand(-STUCK);
        // A run left between the fight and the thud comes back with it stuck: the steps should know (Hourglass's hints).
        live.facts().mark("progress", "hourglass_figure");
        live.openDoor("glass_out");
    }

    /** The boss upstairs is itself again: high sand, and it stays there. */
    void free() {
        SandGlass top = SandGlass.of(live, "top");
        top.onWheel((player, wheel) -> top.run(top.top()));
        top.run(top.top(), FILLS);
    }

    private void say(String line) {
        live.run.say(Component.translatable("killclaude.hourglass." + line));
    }

    // ---- For the robot and the tests ---------------------------------------------------------------

    /** Whether a wheel has to be turned to go on: the figure stands on the ring. */
    public boolean waitsForWheel() {
        return figure == Figure.STANDS;
    }

    public boolean open() {
        return figure == Figure.STUCK;
    }
}
