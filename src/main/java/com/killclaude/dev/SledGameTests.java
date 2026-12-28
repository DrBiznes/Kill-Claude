package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.physics.sled.SledPlot;
import com.killclaude.physics.sled.Sledding;
import com.killclaude.physics.sled.Trough;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.playground.Plot;
import com.killclaude.rooms.content.cold_storage.ColdSled;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The numbers of the sled, on the playground's run, without a world. A robot rides the real one: {@code SledScript}. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SledGameTests {
    private SledGameTests() {}

    private static final double DT = 1 / 60.0;

    /** Up on the rope and down by its weight, never stuck; leaning outwards in the bends rings every gate, and doing nothing rings none. */
    @GameTest(template = "empty")
    public static void sledRuns(GameTestHelper helper) {
        Rut rut = SledPlot.rut(new Plot(BlockPos.ZERO, new SledPlot().ground()));
        List<Trough.Gate> gates = SledPlot.gates(rut);
        ride(helper, "playground", rut, gates);
        ride(helper, "cold storage", ColdSled.rut(), ColdSled.gates(ColdSled.rut()));
        helper.succeed();
    }

    static void ride(GameTestHelper helper, String name, Rut rut, List<Trough.Gate> gates) {
        double steep = 0, tight = 0;
        for (double s = 0; s < rut.length(); s += 0.5) {
            steep = Math.max(steep, Math.abs(rut.slope(s)));
            tight = Math.max(tight, Math.abs(rut.bend(s)));
        }
        KillClaude.LOGGER.info("[sled] {}: {} long, the top at {}, steepest {}, tightest bend {}, gates {}", name, rut.length(), rut.landing(Sledding.TOP), steep, 1 / tight, gates);
        helper.assertTrue(steep < 0.45, "the run is too steep: " + steep);
        helper.assertTrue(1 / tight > 13, "a bend is too tight: " + 1 / tight);
        for (int leans = 0; leans <= 1; leans++) {
            Sledding sled = new Sledding(rut);
            Set<Trough.Gate> rung = new HashSet<>();
            sled.go();
            double up = 0, down = 0, fastest = 0, air = 0;
            for (; up < 120 && !sled.lies(); up += DT) sled.step(DT);
            helper.assertTrue(sled.phase() == Sledding.Phase.TOP, "the rope doesn't get it up: " + sled.along());
            sled.go();
            for (; down < 200 && !sled.lies(); down += DT) {
                double bend = rut.bend(sled.along()), from = sled.along();
                sled.lean(leans == 0 || Math.abs(bend) < 0.02 ? 0 : -Math.signum(bend));
                sled.step(DT);
                fastest = Math.max(fastest, sled.speed());
                if (sled.flies()) air += DT;
                for (Trough.Gate gate : gates) {
                    if (rut.ahead(from, gate.at()) < rut.ahead(from, sled.along()) && (gate.left() ? sled.side() : -sled.side()) >= Sledding.AT_GATE) rung.add(gate);
                }
            }
            KillClaude.LOGGER.info("[sled] {}, {}: up in {} s, down in {} s, fastest {}, {} s in the air, {} of {} gates", name, leans == 0 ? "nobody leans" : "leaning", up, down, fastest, air, rung.size(), gates.size());
            helper.assertTrue(sled.phase() == Sledding.Phase.BOTTOM, "it doesn't come down: " + sled.along());
            helper.assertTrue(rung.size() == (leans == 0 ? 0 : gates.size()), (leans == 0 ? "without leaning " : "leaning ") + rung.size() + " of " + gates.size() + " gates ring");
            helper.assertTrue(air > 0.2, "it never flies");
        }
    }
}
