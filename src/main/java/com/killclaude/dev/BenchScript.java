package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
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
            // Fullscreen changes the window the pictures are taken in, the big one opens a menu and the last lever is pulled at the end.
            if (dial == Dial.FULLSCREEN || dial == Dial.HUD || dial == Dial.RESET) continue;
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
        reset(left);
        press(buttons, "bench/stand", 50);
    }

    /** A dial is turned away from where the game starts it. One pull of the last lever changes nothing, a second puts it back. */
    private static void reset(BlockPos left) {
        Vec3 volume = Vec3.atCenterOf(Bench.at(left, Direction.NORTH, Dial.VOLUME)), at = Vec3.atCenterOf(Bench.at(left, Direction.NORTH, Dial.RESET));
        then(12, p -> {
            BEFORE.put(Dial.DISTANCE, Bench.reading.applyAsDouble(Dial.DISTANCE));
            p.teleportTo(volume.x, p.getY(), volume.z - 1.9);
            look(p, volume);
            PlaygroundSelfTest.walk = "c";
        });
        click();
        then(12, p -> {
            PlaygroundSelfTest.walk = "";
            BEFORE.put(Dial.VOLUME, Bench.reading.applyAsDouble(Dial.VOLUME));
            check("bench", BEFORE.get(Dial.VOLUME) < 0.99, "the volume is down, at " + BEFORE.get(Dial.VOLUME));
        });
        // Standing up again first: the eyes are higher then.
        then(10, p -> {
            p.teleportTo(at.x, p.getY(), at.z - 1.9);
            look(p, at);
        });
        click();
        then(12, p -> check("bench", Bench.reading.applyAsDouble(Dial.RESET) == 1 && Bench.reading.applyAsDouble(Dial.VOLUME) == BEFORE.get(Dial.VOLUME), "one pull only asks: the volume is " + Bench.reading.applyAsDouble(Dial.VOLUME)));
        click();
        then(12, p -> check("bench", Bench.reading.applyAsDouble(Dial.RESET) == 0 && Bench.reading.applyAsDouble(Dial.VOLUME) > 0.99, "the second puts the volume back to " + Bench.reading.applyAsDouble(Dial.VOLUME)));
        // The robot's own view was shorter than the game's, and its renderer is slow: down again, a step at a time.
        Vec3 distance = Vec3.atCenterOf(Bench.at(left, Direction.NORTH, Dial.DISTANCE));
        then(5, p -> {
            p.teleportTo(distance.x, p.getY(), distance.z - 1.9);
            look(p, distance);
        });
        for (int i = 0; i < 15; i++) {
            then(6, p -> PlaygroundSelfTest.walk = Bench.reading.applyAsDouble(Dial.DISTANCE) > BEFORE.get(Dial.DISTANCE) + 0.01 ? "ck" : "");
            then(8, p -> PlaygroundSelfTest.walk = PlaygroundSelfTest.walk.replace("k", ""));
        }
        then(2, p -> PlaygroundSelfTest.walk = "");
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
