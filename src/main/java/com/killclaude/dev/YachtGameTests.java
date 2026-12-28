package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.physics.yacht.Buried;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.physics.yacht.Sailing;
import com.killclaude.physics.yacht.YachtPlot;
import com.killclaude.playground.Plot;
import com.killclaude.rooms.content.sandbox.Dunes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The numbers of the sand yacht, on the playground's loop, without a world. A robot rides the real one: {@code YachtScript}. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class YachtGameTests {
    private YachtGameTests() {}

    private static final double DT = 1 / 60.0;

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) helper.fail(message);
    }

    /** Nothing in The Sandbox stands in the yacht's way. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void yachtHasRoomInTheSandbox(GameTestHelper helper) {
        com.killclaude.rooms.sculpt.Volume land = com.killclaude.rooms.level.Levels.get("sandbox").join().volume;
        java.util.List<String> way = Dunes.RUT.inTheWay(new net.minecraft.world.level.BlockGetter() {
            @Override
            public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos pos) {
                return null;
            }

            @Override
            public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos pos) {
                return land.at(pos.getX(), pos.getY(), pos.getZ());
            }

            @Override
            public net.minecraft.world.level.material.FluidState getFluidState(BlockPos pos) {
                return getBlockState(pos).getFluidState();
            }

            @Override
            public int getHeight() {
                return 384;
            }

            @Override
            public int getMinBuildHeight() {
                return -64;
            }
        });
        check(helper, way.isEmpty(), "in the yacht's way: " + way);
        helper.succeed();
    }

    /** Every step of the sail gets round and is faster than the last, only a full one flies, and from anywhere it comes home. */
    @GameTest(template = "empty")
    public static void yachtSails(GameTestHelper helper) {
        Rut plot = YachtPlot.rut(new Plot(BlockPos.ZERO, new YachtPlot().ground()));
        sails(helper, plot, YachtPlot.buried(plot));
        sails(helper, Dunes.RUT, Dunes.CRATES);
        helper.succeed();
    }

    private static void sails(GameTestHelper helper, Rut rut, java.util.List<Buried> crates) {
        double steep = 0;
        for (double s = 0; s < rut.length(); s += 0.5) steep = Math.max(steep, Math.abs(rut.slope(s)));
        check(helper, steep < 0.45, "the rut is too steep: " + steep);
        double last = 1e9;
        for (int sail = 1; sail <= Sailing.FULL; sail++) {
            Sailing yacht = new Sailing(rut);
            yacht.sail(sail);
            double way = 0, seconds = 0, fastest = 0, air = 0;
            int jumps = 0;
            boolean flew = false;
            java.util.Map<String, Double> past = new java.util.TreeMap<>();
            while (way < rut.length() * 3 && seconds < 400) {
                double from = yacht.along();
                yacht.step(DT);
                way += (yacht.along() - from + rut.length()) % rut.length();
                seconds += DT;
                // Not in the first round, on the way up to speed.
                for (Buried what : crates) if (way > rut.length() && rut.ahead(what.along(), yacht.along()) < 0.5) past.merge(what.id(), yacht.speed(), Math::min);
                fastest = Math.max(fastest, yacht.speed());
                if (yacht.flies()) air += DT;
                if (yacht.flies() && !flew) jumps++;
                flew = yacht.flies();
            }
            double lap = seconds / 3;
            KillClaude.LOGGER.info("[yacht] rut {} long, steepest {}; sail {}: a lap in {} s, fastest {}, {} jumps, {} s in the air", rut.length(), steep, sail, lap, fastest, jumps, air);
            for (Buried what : crates) {
                double speed = past.getOrDefault(what.id(), 0.0);
                KillClaude.LOGGER.info("[yacht] sail {}: past {} at {}, it takes {}", sail, what.id(), speed, what.speed());
                check(helper, sail < what.sail() || speed >= what.speed(), "sail " + sail + " is too slow for " + what.id() + ": " + speed);
                check(helper, sail >= what.sail() || speed < what.speed(), "sail " + sail + " already pulls out " + what.id() + ": " + speed);
            }
            check(helper, lap < last, "more sail isn't faster: " + lap + " after " + last);
            check(helper, sail == Sailing.FULL ? jumps > 0 : sail > 1 || jumps == 0, "sail " + sail + " jumps " + jumps + " times");
            last = lap;
            yacht.send(0);
            for (double t = 0; t < 90 && !yacht.liesAt(0); t += DT) yacht.step(DT);
            check(helper, yacht.liesAt(0), "it doesn't come home, but lies at " + yacht.along());
        }
    }
}
