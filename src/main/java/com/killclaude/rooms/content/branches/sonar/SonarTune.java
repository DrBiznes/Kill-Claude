package com.killclaude.rooms.content.branches.sonar;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sonar's third room (docs/layers/cache/README.md §7d): four chimes on rails across the room, and a bell in each of two corners. A chime
 * sounds when the ring gets to it, so what a bell plays depends on how far off every chime is. Over each bell stands the tune it wants,
 * and one arrangement has to play both. Hitting a chime moves it on. Server thread only.
 */
public final class SonarTune {
    /** Where on their rails they can stand, and the rails. */
    private static final int[] STOPS = {-6, -2, 2, 6}, RAILS = {97, 101, 105, 109};
    /** How tall the chime on each rail is, and so how low: 0 is the shortest. */
    private static final int[] TALL = {1, 3, 0, 2};
    private static final int[] START = {3, 0, 3, 2};
    private static final Block[] GLASS = {Blocks.YELLOW_STAINED_GLASS, Blocks.LIME_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS};
    private static final float[] PITCH = {1.6f, 1.2f, 0.9f, 0.6f};
    /** Closer together than this, two chimes sound as one, and that is no tune. */
    private static final double APART = 1.2;
    private static final String PLACE = "sonar", DOOR = "tune_out";

    /**
     * One of the two bells.
     *
     * @param rails which rail has to sound first, second, third and last
     * @param wall  the x of the wall its picture is on
     */
    private record Tune(String bell, BlockPos at, int[] rails, int wall) {}

    private static final List<Tune> TUNES = List.of(new Tune("west", new BlockPos(-9, 2, 97), new int[] {0, 1, 2, 3}, -12),
            new Tune("east", new BlockPos(9, 2, 109), new int[] {2, 1, 3, 0}, 12));

    private final LiveSite live;
    private final int[] at = START.clone();
    private final boolean[] right = new boolean[TUNES.size()];
    /** Goes up with every change, so that a tune still under way no longer counts. */
    private int change;

    private SonarTune(LiveSite live) {
        this.live = live;
    }

    public static SonarTune of(LiveSite live) {
        return (SonarTune) live.memory().get("sonar_tune");
    }

    // ---- The rules ---------------------------------------------------------------------------------------

    private static double far(Tune tune, int rail, int stop) {
        return Math.hypot(STOPS[stop] - tune.at.getX(), RAILS[rail] - tune.at.getZ());
    }

    private static int[] order(Tune tune, int[] at) {
        return IntStream.range(0, RAILS.length).boxed().sorted(Comparator.comparingDouble(rail -> far(tune, rail, at[rail]))).mapToInt(rail -> rail).toArray();
    }

    /** Which of the four come at the right moment and by themselves. */
    private static boolean[] fits(Tune tune, int[] at) {
        int[] order = order(tune, at);
        boolean[] out = new boolean[order.length];
        for (int i = 0; i < order.length; i++) {
            out[i] = order[i] == tune.rails[i];
            for (int near = i - 1; near <= i + 1; near += 2) {
                if (near >= 0 && near < order.length && Math.abs(far(tune, order[i], at[order[i]]) - far(tune, order[near], at[order[near]])) < APART) out[i] = false;
            }
        }
        return out;
    }

    static boolean plays(int tune, int[] at) {
        for (boolean fits : fits(TUNES.get(tune), at)) if (!fits) return false;
        return true;
    }

    static int[] start() {
        return START.clone();
    }

    /** Every arrangement that plays both. */
    public static List<int[]> solutions() {
        return IntStream.range(0, 256).mapToObj(n -> new int[] {n & 3, n >> 2 & 3, n >> 4 & 3, n >> 6}).filter(a -> plays(0, a) && plays(1, a)).toList();
    }

    // ---- The room ----------------------------------------------------------------------------------------

    static void build(Site site, Sculpt s, SonarWave wave) {
        for (int rail = 0; rail < RAILS.length; rail++) {
            s.box(STOPS[0], 0, RAILS[rail], STOPS[3], 0, RAILS[rail], Blocks.WAXED_CUT_COPPER);
            for (int stop : STOPS) s.set(stop, 0, RAILS[rail], Blocks.WAXED_CHISELED_COPPER);
            for (int up = 0; up <= TALL[rail] + 2; up++) put(s, chime(rail, START[rail], up), part(rail, up, false));
            int nth = rail;
            for (int stop = 0; stop < STOPS.length; stop++) for (int up = 0; up <= Math.min(2, TALL[rail] + 1); up++) {
                site.interacts.add(new Site.Interact("sonar_chime_" + rail + stop + up, chime(rail, stop, up), (live, player) -> of(live).move(nth)));
            }
        }
        for (int t = 0; t < TUNES.size(); t++) {
            Tune tune = TUNES.get(t);
            int nth = t, out = Integer.signum(tune.wall), mid = tune.at.getZ();
            s.box(tune.wall, 1, mid - 4, tune.wall, 8, mid + 4, Blocks.POLISHED_BLACKSTONE);
            for (int note = 0; note < 4; note++) {
                int z = column(tune, note);
                for (int up = 0; up <= TALL[tune.rails[note]]; up++) {
                    s.set(tune.wall, 4 + up, z, GLASS[TALL[tune.rails[note]]]);
                    s.set(tune.wall + out, 4 + up, z, Blocks.PEARLESCENT_FROGLIGHT);
                }
                put(s, lamp(tune, note), bulb(false));
            }
            wave.bell(s, tune.bell, tune.at.getX(), 1, tune.at.getZ(), t == 0 ? 1.0f : 1.2f, false, live -> of(live).play(nth, wave));
        }
        site.onSetup.add(live -> {
            live.memory().put("sonar_tune", new SonarTune(live));
            if (live.facts().has(PLACE, "tune")) live.openDoor(DOOR);
        });
    }

    private static void put(Sculpt s, BlockPos at, BlockState block) {
        s.set(at.getX(), at.getY(), at.getZ(), block);
    }

    /** From left to right, for somebody who looks at that wall. */
    private static int column(Tune tune, int note) {
        return tune.at.getZ() + (tune.wall < 0 ? 3 - 2 * note : 2 * note - 3);
    }

    private static BlockPos lamp(Tune tune, int note) {
        return new BlockPos(tune.wall, 3, column(tune, note));
    }

    private static BlockState bulb(boolean lit) {
        return Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(CopperBulbBlock.LIT, lit);
    }

    private static BlockPos chime(int rail, int stop, int up) {
        return new BlockPos(STOPS[stop], 1 + up, RAILS[rail]);
    }

    /** A copper foot, the glass, and a faint glow over it so that it can be found. */
    private static BlockState part(int rail, int up, boolean sounds) {
        if (up == 0) return Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
        if (up <= TALL[rail] + 1) return (sounds ? Blocks.SEA_LANTERN : GLASS[TALL[rail]]).defaultBlockState();
        return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 6);
    }

    // ---- In a run ----------------------------------------------------------------------------------------

    private void move(int rail) {
        if (live.facts().has(PLACE, "tune")) return;
        change++;
        for (int up = 0; up <= TALL[rail] + 2; up++) live.set(chime(rail, at[rail], up), Blocks.AIR.defaultBlockState());
        at[rail] = (at[rail] + 1) % STOPS.length;
        draw(rail, false);
        live.sound(chime(rail, at[rail], 1), SoundEvents.CHAIN_PLACE, 1.2f, 0.8f);
        Arrays.fill(right, false);
        for (Tune tune : TUNES) for (int note = 0; note < 4; note++) live.set(lamp(tune, note), bulb(false));
    }

    private void draw(int rail, boolean sounds) {
        for (int up = 0; up <= TALL[rail] + 2; up++) live.set(chime(rail, at[rail], up), part(rail, up, sounds));
    }

    /** The bell has just been rung. Each chime sounds when the ring is there, and lights its lamp if that was its turn. */
    private void play(int nth, SonarWave wave) {
        Tune tune = TUNES.get(nth);
        int now = ++change;
        int[] order = order(tune, at);
        boolean[] fits = fits(tune, at);
        boolean done = live.facts().has(PLACE, "tune");
        if (!done) for (int note = 0; note < 4; note++) live.set(lamp(tune, note), bulb(false));
        int last = 0;
        for (int note = 0; note < 4; note++) {
            int rail = order[note], place = note, when = wave.delay(tune.bell, chime(rail, at[rail], 1));
            last = Math.max(last, when);
            live.after(when, () -> {
                if (change != now) return;
                draw(rail, true);
                live.sound(chime(rail, at[rail], 1), SoundEvents.NOTE_BLOCK_CHIME.value(), 2.5f, PITCH[TALL[rail]]);
                if (fits[place]) live.set(lamp(tune, place), bulb(true));
            });
            live.after(when + 14, () -> {
                // One that has been moved meanwhile was drawn anew where it stands now.
                if (chimeSounds(rail)) draw(rail, false);
            });
        }
        boolean all = plays(nth, at);
        live.after(last + 10, () -> {
            if (change != now || done) return;
            right[nth] = all;
            live.sound(tune.at, all ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.NOTE_BLOCK_BASS.value(), 1.6f, all ? 1.4f : 0.6f);
            if (!right[0] || !right[1] || !live.facts().mark(PLACE, "tune")) return;
            live.sound(tune.at, SoundEvents.BEACON_ACTIVATE, 1.4f, 1.3f);
            live.openDoor(DOOR);
        });
    }

    private boolean chimeSounds(int rail) {
        return live.level.getBlockState(live.site.world(chime(rail, at[rail], 1))).is(Blocks.SEA_LANTERN);
    }

    // ---- For the robot -----------------------------------------------------------------------------------

    public int[] stands() {
        return at.clone();
    }

    public BlockPos foot(int rail) {
        return chime(rail, at[rail], 0);
    }

    public static BlockPos bell(int tune) {
        return TUNES.get(tune).at;
    }

    public boolean right(int tune) {
        return right[tune];
    }
}
