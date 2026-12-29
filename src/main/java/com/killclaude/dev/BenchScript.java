package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.run.Temperature;
import com.killclaude.world.hub.bench.Bench;
import com.killclaude.world.hub.bench.BenchStation;
import com.killclaude.world.hub.bench.Dial;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** The hub's workbench: every dial one step and back, by the client's own use key, for {@link PlaygroundSelfTest}. */
final class BenchScript {
    private BenchScript() {}

    private static final Map<Dial, Double> BEFORE = new EnumMap<>(Dial.class), TURNED = new EnumMap<>(Dial.class);

    static void bench(Map<String, PlacedButton> buttons) {
        BlockPos left = BenchStation.left(PlaygroundBuilder.layout().boards().stream().filter(b -> b.station() instanceof BenchStation).findFirst().orElseThrow().plot());
        // The first look at a far plot takes its time.
        press(buttons, "bench/stand", 100);
        for (Dial dial : Dial.values()) {
            // Fullscreen changes the window the pictures are taken in, and the last lever opens a menu.
            if (dial == Dial.FULLSCREEN || dial == Dial.TEMPERATURE || dial == Dial.HUD) continue;
            Vec3 at = Vec3.atCenterOf(Bench.at(left, Direction.NORTH, dial));
            then(12, p -> {
                p.teleportTo(at.x, p.getY(), at.z - 1.9);
                look(p, at);
                BEFORE.put(dial, Bench.reading.applyAsDouble(dial));
                // From the top end there is only down.
                PlaygroundSelfTest.walk = !dial.lever() && BEFORE.get(dial) > 0.99 ? "c" : "";
            });
            click();
            then(25, p -> {
                TURNED.put(dial, Bench.reading.applyAsDouble(dial));
                boolean down = PlaygroundSelfTest.walk.equals("c") || dial.lever() && BEFORE.get(dial) == 1;
                check("bench", down ? TURNED.get(dial) < BEFORE.get(dial) : TURNED.get(dial) > BEFORE.get(dial), name(dial) + " turned from " + BEFORE.get(dial) + " to " + TURNED.get(dial));
                PlaygroundSelfTest.walk = dial.lever() || down ? "" : "c";
            });
            click();
            then(5, p -> {
                double back = Bench.reading.applyAsDouble(dial);
                check("bench", dial.lever() ? back == BEFORE.get(dial) : Math.abs(back - BEFORE.get(dial)) < Math.abs(TURNED.get(dial) - BEFORE.get(dial)), name(dial) + " went back to " + back);
                PlaygroundSelfTest.walk = "";
            });
        }
        temperature(left);
        press(buttons, "bench/stand", 50);
    }

    /** From the coldest to the hottest and one too far, then back to what it was. */
    private static void temperature(BlockPos left) {
        Vec3 at = Vec3.atCenterOf(Bench.at(left, Direction.NORTH, Dial.TEMPERATURE));
        Temperature[] was = {Temperature.WARM};
        then(20, p -> {
            was[0] = Temperature.next(p.server);
            Temperature.choose(p.server, Temperature.COOL);
            p.teleportTo(at.x, p.getY(), at.z - 2.6);
            look(p, at.add(0, 0.4, 0));
        });
        for (Temperature expected : new Temperature[] {Temperature.WARM, Temperature.HOT, Temperature.HOT}) {
            click();
            then(20, p -> check("bench", Temperature.next(p.server) == expected, "a click makes the temperature " + Temperature.next(p.server)));
        }
        then(5, p -> PlaygroundSelfTest.walk = "c");
        click();
        then(20, p -> {
            check("bench", Temperature.next(p.server) == Temperature.WARM, "a sneaking click makes it " + Temperature.next(p.server));
            PlaygroundSelfTest.walk = "";
            Temperature.choose(p.server, was[0]);
        });
    }

    /** One press of the use key. Held, the Blade in the hand would leap away with the robot. */
    private static void click() {
        then(6, p -> PlaygroundSelfTest.walk += "k");
        then(10, p -> PlaygroundSelfTest.walk = PlaygroundSelfTest.walk.replace("k", ""));
    }

    private static String name(Dial dial) {
        return dial.name().toLowerCase(Locale.ROOT);
    }
}
