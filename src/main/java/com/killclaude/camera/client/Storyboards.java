package com.killclaude.camera.client;

import static com.killclaude.camera.client.Key.party;
import static com.killclaude.camera.client.Key.round;

import com.killclaude.camera.client.Shot.Pace;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.Entity;

/**
 * Every boss's own film (docs/CAMERA.md §4a): how the camera leaves the player, the pictures in which the boss gets up, and the one
 * it gets its name in. Each is shot the way the boss is fought: the one you look up at from below, the one that falls from above.
 * A boss without a line here gets {@link #PLAIN}.
 */
final class Storyboards {
    private Storyboards() {}

    /**
     * @param shots the first shows the place, the last has the name, and the ones between share the time it takes to get up
     */
    record Storyboard(List<Shot> shots) {}

    private static final Map<String, Storyboard> ALL = new HashMap<>();
    private static final Storyboard PLAIN = board(over(), rise(), hero());

    static Storyboard of(String id) {
        return ALL.getOrDefault(id, PLAIN);
    }

    private static Storyboard board(Shot... shots) {
        return new Storyboard(List.of(shots));
    }

    private static void add(String id, Shot... shots) {
        ALL.put(id, board(shots));
    }

    static List<String> ids() {
        return new ArrayList<>(ALL.keySet());
    }

    // ---- Leaving the player ---------------------------------------------------------------------

    /** Back out of their head and over their shoulder, with the place beyond them. */
    private static Shot over() {
        return Shot.of(party(0.7, 0.4, 0.2, 0.5, 70), party(1.4, 3.4, 1.3, 0.5, 62));
    }

    /** Straight up behind them until the whole room lies below. */
    private static Shot crane() {
        return Shot.of(party(0, 0.8, 0.6, 0.2, 70), party(0, 4.5, 7, 0.2, 72));
    }

    /** Down to their knees, looking up at where it will stand. */
    private static Shot knees() {
        return Shot.of(party(0.8, 0.6, -0.4, 0.9, 70), party(1.2, 2.8, -1.25, 1.1, 74));
    }

    /** Ahead of them along the floor, towards the place. */
    private static Shot creep() {
        return Shot.of(round(5, 1.9, 0.02, 0.2, 72), round(5, 1.25, 0.02, 0.3, 72)).pace(Pace.EVEN);
    }

    // ---- It gets up -----------------------------------------------------------------------------

    /** From its feet up to its face. */
    private static Shot rise() {
        return Shot.of(round(18, 0.72, 0.04, 0.12, 62), round(26, 0.9, 0.5, 0.72, 58));
    }

    /** Wide, then all at once close on its face. */
    private static Shot crash(double look) {
        return Shot.of(round(-10, 1.55, 0.42, look, 76), round(-10, 1.5, 0.42, look, 20)).pace(Pace.SNAP);
    }

    /** Round it by so many degrees. */
    private static Shot orbit(double from, double to, double up) {
        return Shot.of(round(from, 1, up, 0.55, 60), round(to, 0.92, up, 0.55, 60)).pace(Pace.EVEN);
    }

    /** From the floor with the picture crooked, and it comes straight as the boss does. */
    private static Shot crooked(double roll) {
        return Shot.of(round(34, 0.85, 0.08, 0.6, 68).roll(roll), round(28, 0.7, 0.1, 0.62, 64).roll(roll * 0.25)).pace(Pace.SETTLE);
    }

    /** From high above, coming down on it in a turn. */
    private static Shot above() {
        return Shot.of(round(-50, 0.12, 2.6, 0.4, 74).roll(-25), round(10, 0.3, 1.5, 0.4, 66)).pace(Pace.SETTLE);
    }

    /** The camera backs off while it zooms in: the boss stays as big, and the room closes in behind it. */
    private static Shot vertigo() {
        return Shot.of(round(0, 0.62, 0.5, 0.55, 86), round(0, 1.5, 0.5, 0.55, 38));
    }

    /** Towards it along the floor, fast. */
    private static Shot charge() {
        return Shot.of(round(8, 2.1, 0.06, 0.45, 80), round(8, 0.62, 0.1, 0.55, 80)).pace(Pace.RUSH);
    }

    /** Still, from the front, swinging like a pendulum. */
    private static Shot pendulum(double degrees, double times) {
        return Shot.of(round(0, 1.25, 0.4, 0.55, 58), round(0, 1.05, 0.4, 0.55, 54)).swing(degrees, times);
    }

    /** The picture stands on its head and turns over. */
    private static Shot turnOver() {
        return Shot.of(round(14, 1.05, 0.45, 0.5, 60).roll(180), round(14, 1.05, 0.45, 0.5, 60));
    }

    /** Up along it, however tall it is. */
    private static Shot climb() {
        return Shot.of(round(12, 0.55, 0.05, 0.1, 70), round(12, 0.75, 0.95, 1, 70)).pace(Pace.EVEN);
    }

    // ---- And stands there, with its name --------------------------------------------------------

    /** From low and to one side, slowly closer. The name is at the lower left, so it stands to the right. */
    private static Shot hero() {
        return Shot.of(round(-24, 0.98, 0.2, 0.62, 56).roll(-3), round(-30, 0.86, 0.2, 0.62, 54)).aside(9);
    }

    /** From its feet, with all of it above. */
    private static Shot looming() {
        return Shot.of(round(-16, 0.66, 0.03, 0.7, 80), round(-20, 0.6, 0.03, 0.74, 76)).aside(13);
    }

    /** Dead ahead and level. */
    private static Shot facing() {
        return Shot.of(round(-4, 1.2, 0.5, 0.55, 46), round(-4, 1.08, 0.5, 0.55, 44)).aside(8);
    }

    /** From above it, looking down. */
    private static Shot beneath() {
        return Shot.of(round(-20, 0.75, 1.25, 0.45, 60), round(-28, 0.68, 1.2, 0.45, 58)).aside(9);
    }

    static {
        // The Terraces.
        // You look up at it the whole fight: from the knees, up along it, and into its eye.
        add("stargazer", knees(), climb().weight(1.2), crash(0.6), looming());
        // It charges: the camera does it first.
        add("hall_monitor", over(), charge().weight(1.3), crooked(16), hero());
        // Clamped to its pole: up the pole.
        add("stationmaster", over(), climb(), orbit(40, -10, 0.6), hero());
        // A crane: seen the way it sees the floor.
        add("dockhand", crane(), above(), hero());
        // The one you fall onto: all the way up it, then the drop.
        add("high_striker", knees(), climb().weight(1.4), vertigo(), looming());
        // He keeps time.
        add("grandfather", over(), pendulum(9, 2), crash(0.75), facing());
        // On a stage: from the stalls, then the spotlight.
        add("prompter", over(), vertigo(), crash(0.6).weight(0.8), facing());
        // In the middle of its garden: from over the beds.
        add("gardener", crane(), above(), orbit(-60, -20, 0.35).weight(0.8), hero());
        add("party_popper", over(), crash(0.6).weight(0.7), orbit(50, -20, 0.3), hero());
        // It only knows one way round, and so does the picture.
        add("catherine_wheel", over(), turnOver(), crooked(-20).weight(0.7), hero());
        // The last of the layer, and the longest: the room, the height of it, its face.
        add("tutorial", crane(), creep().weight(0.8), climb().weight(1.3), crash(0.7), looming());

        // The Sandbox.
        add("sweeper", creep(), charge(), crooked(12).weight(0.8), hero());
        add("stacker", knees(), climb().weight(1.4), crash(0.9), looming());
        // An hourglass is turned over.
        add("egg_timer", over(), turnOver().weight(1.3), crash(0.5), hero());
        // The deck rolls under it.
        add("skipper", over(), pendulum(12, 1.5), orbit(30, -24, 0.3), hero());
        add("sphinx", creep(), vertigo(), facing());
        // The sun is what melts it: from where the sun is.
        add("brain_freeze", crane(), above(), vertigo().weight(0.9), hero());
        // Surprise: nothing but a box for a long while.
        add("jack", creep(), pendulum(2, 1).weight(1.5), crash(0.7), hero());
        add("core_dumper", creep(), charge(), orbit(-70, -24, 0.3), hero());
        add("bit_bucket", crane(), above(), climb().weight(0.8), looming());
        // Whoever stands highest is king.
        add("castle_king", knees(), climb().weight(1.4), crash(0.85), beneath());

        // Cold Storage.
        add("skater", over(), orbit(80, -40, 0.3).weight(1.5), crooked(-14), hero());
        add("concierge", over(), rise(), crash(0.8).weight(0.7), facing());
        add("goalkeeper", creep(), charge(), vertigo().weight(0.8), facing());
        add("boiler", over(), crooked(18), vertigo(), looming());
        // Two tempers: one side, then the other.
        add("thermostat", crane(), crooked(18), crooked(-18), crash(0.6).weight(0.8), facing());

        // The Cache.
        add("figurehead", knees(), pendulum(14, 1).weight(1.2), climb(), looming());
        add("siphon", over(), vertigo().weight(1.3), crooked(-12), hero());
        // It dives: down with it.
        add("mail_hook", knees(), above(), crash(0.6).weight(0.7), beneath());
        add("stamp_mill", knees(), above(), crash(0.6).weight(0.7), beneath());
        add("player_piano", knees(), above(), crash(0.6).weight(0.7), beneath());
        add("magpie", knees(), above(), crash(0.6).weight(0.7), beneath());
        // Out of the dark with its lamp first.
        add("angler", creep(), vertigo(), crash(0.75).weight(0.7), looming());
        // Eight arms: all the way round them.
        add("collector", crane(), orbit(150, 30, 0.45).weight(1.6), crash(0.6), looming());

        // The Frontier.
        // A showdown down the rail: at it along the track, up its plough to the stack, and then it looks straight back.
        add("express", over(), charge().weight(1.3), rise(), facing());
        // He is on a horse: round the pair of them, then the pistol goes up.
        add("odds_on", over(), orbit(-70, 20, 0.3).weight(1.2), crash(0.8).weight(0.7), hero());
        // A showman rolls out: the hall from the counter, a swing like a fairground ride, and his megaphone in your face.
        add("barker", over(), pendulum(10, 1.5), crash(0.75).weight(0.7), facing());

        // The Fine Print.
        // Nothing but its own back, and then a head comes over it: along the neck, and into its mouth.
        add("paper_dragon", creep(), orbit(75, 25, 0.7).weight(1.3), crash(0.45), facing());
        // A shadow has no other side: only ever from the seats.
        add("tall_tale", facing(), crash(0.75).weight(0.8), pendulum(5, 1.5));
    }
}
