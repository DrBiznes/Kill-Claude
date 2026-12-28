package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KillClaude;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.torpedo.TorpedoEntity;
import com.killclaude.physics.torpedo.TorpedoPlot;
import com.killclaude.physics.torpedo.Tube;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;

/** The torpedo tubes, ridden by a real client, for {@link PlaygroundSelfTest}. */
final class TorpedoScript {
    private TorpedoScript() {}

    private static void result(boolean ok, String what) {
        KillClaude.LOGGER.info("[selftest] {} torpedo: {}", ok ? "ok" : "FAIL", what);
    }

    static void torpedo(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("torpedo")).findFirst().orElseThrow();
        List<Tube> tubes = TorpedoPlot.tubes(board.plot());
        press(buttons, "torpedo/there", 100);
        then(0, p -> {
            for (Tube tube : tubes) result(tube.inTheWay(p.serverLevel()).isEmpty(), tube.id() + ": in the way " + tube.inTheWay(p.serverLevel()) + ", " + tube.ticks() + " ticks");
        });
        press(buttons, "torpedo/reset", 20);
        then(0, p -> PlaygroundSelfTest.closeUp = true);
        // There and back to the end.
        for (int way = 0; way < 2; way++) {
            Tube tube = tubes.get(way);
            Vec3[] crates = new Vec3[1];
            press(buttons, "torpedo/" + tube.id(), 20);
            then(0, p -> crates[0] = crates(p.serverLevel(), tube));
            then(16, p -> PlaygroundSelfTest.walk = "w");
            then(8, p -> PlaygroundSelfTest.walk = "");
            then(0, p -> result(p.getVehicle() instanceof TorpedoEntity, tube.id() + ": in after walking forward, at " + p.position()));
            for (int i = 0; i < 13; i++) {
                then(10, p -> KillClaude.LOGGER.info("[selftest] torpedo {}: at {}, riding {}", tube.id(), p.position(), p.getVehicle() != null));
            }
            then(50, p -> result(p.getVehicle() == null && p.position().distanceTo(tube.land()) < 5 && p.getHealth() >= p.getMaxHealth(), tube.id() + ": off at " + p.position() + ", wanted " + tube.land() + ", health " + p.getHealth()));
            then(0, p -> result(crates(p.serverLevel(), tube).distanceTo(crates[0]) > 0.8, tube.id() + ": the torpedo moved the crates from " + crates[0] + " to " + crates(p.serverLevel(), tube)));
        }
        // Letting go in the air with the real sneak key: you fly on. More than once, because it depends on which packet comes first.
        for (int i = 0; i < 4; i++) {
            Vec3[] from = new Vec3[1];
            press(buttons, "torpedo/there", 20);
            then(16, p -> PlaygroundSelfTest.walk = "w");
            then(48, p -> PlaygroundSelfTest.walk = "");
            then(6, p -> {
                result(p.getVehicle() instanceof TorpedoEntity, "in the air at " + p.position());
                from[0] = p.position();
                PlaygroundSelfTest.holdSneak = true;
            });
            then(80, p -> {
                PlaygroundSelfTest.holdSneak = false;
                result(p.getVehicle() == null, "let go at " + p.position());
            });
            then(0, p -> result(p.getHealth() >= p.getMaxHealth() && p.position().z - from[0].z > 8, "flew on " + (p.position().z - from[0].z) + " blocks, down at " + p.position() + ", health " + p.getHealth()));
        }
        then(0, p -> result(PhysicsRegistry.count(p.serverLevel(), TorpedoPlot.OWNER) == 18, "bodies " + PhysicsRegistry.count(p.serverLevel(), TorpedoPlot.OWNER)));
    }

    /** The middle of the crates behind this tube's landing. */
    private static Vec3 crates(net.minecraft.server.level.ServerLevel level, Tube tube) {
        Vec3 sum = Vec3.ZERO;
        int n = 0;
        for (UUID id : PhysicsRegistry.bodies(level, TorpedoPlot.OWNER)) {
            Vec3 at = SableBridge.position(level, id);
            if (at == null || at.distanceTo(tube.land()) > 40) continue;
            sum = sum.add(at);
            n++;
        }
        return n == 0 ? Vec3.ZERO : sum.scale(1.0 / n);
    }
}
