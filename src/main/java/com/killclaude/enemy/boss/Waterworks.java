package com.killclaude.enemy.boss;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Valves that fill a garden with water, and the water running out again (docs/BOSSES.md §13). The Greenhouse's three lessons and
 * the Gardener's three rounds run on this same class, so what a lesson teaches is exactly what the fight asks for.
 */
public final class Waterworks {
    /** Layers of water in a full garden. */
    public static final int FULL = 4;
    private static final int FILL_TICKS = 7, DRAIN_TICKS = 30, EMPTY_TICKS = 5;
    /** A valve after a turn: long enough that in rounds 2 and 3 running to another one is quicker than waiting. */
    private static final int VALVE_REST = 200;
    /** How long the water stands after the last turn, by round. */
    private static final int[] STANDS = {320, 260, 240};

    public enum Valve { READY, RESTING, ROOTED }

    /** The place it runs in. */
    public interface Pipes {
        int valves();

        void showValve(int valve, Valve look);

        /** Puts one layer of water in or takes it out, counted from 0 at the floor. */
        void water(int layer, boolean in);
    }

    public interface Speaker {
        void play(SoundEvent sound, float volume, float pitch);
    }

    private final Pipes pipes;
    private final Speaker speaker;
    private final Valve[] valves;
    private final int[] readyAt;
    private int now, round = 1;
    /** Layers there are, layers there should be, and when it next changes or starts to drain. */
    private int water, wanted, waterAt, drainAt;
    private boolean shut = true;

    public Waterworks(Pipes pipes, Speaker speaker) {
        this.pipes = pipes;
        this.speaker = speaker;
        this.valves = new Valve[pipes.valves()];
        this.readyAt = new int[pipes.valves()];
        Arrays.fill(valves, Valve.RESTING);
    }

    public int water() {
        return water;
    }

    public boolean full() {
        return water >= FULL;
    }

    public Valve valve(int i) {
        return valves[i];
    }

    private void show(int valve, Valve look) {
        valves[valve] = look;
        pipes.showValve(valve, look);
    }

    /** Opens it for a round, from 1: one valve is enough, then it takes two, then roots hold all of them but one. */
    public void open(int round, RandomSource random) {
        this.round = Mth.clamp(round, 1, STANDS.length);
        this.shut = false;
        int free = random.nextInt(Math.max(1, valves.length));
        for (int i = 0; i < valves.length; i++) show(i, this.round >= 3 && i != free ? Valve.ROOTED : Valve.READY);
    }

    /** No valve does anything, and whatever water there is runs out, until {@link #open}. */
    public void shut() {
        this.shut = true;
        this.wanted = 0;
        for (int i = 0; i < valves.length; i++) show(i, Valve.RESTING);
    }

    /** A click on a valve. The first pulls the roots off, the next turns it. @return false if it did nothing */
    public boolean turn(int valve) {
        if (shut || valve >= valves.length || valves[valve] == Valve.RESTING) return false;
        if (valves[valve] == Valve.ROOTED) {
            show(valve, Valve.READY);
            speaker.play(SoundEvents.MANGROVE_ROOTS_BREAK, 1.6f, 0.8f);
            return true;
        }
        show(valve, Valve.RESTING);
        readyAt[valve] = now + VALVE_REST;
        wanted = Math.min(FULL, Math.max(wanted, water) + (round == 1 ? FULL : FULL / 2));
        drainAt = now + STANDS[round - 1];
        speaker.play(SoundEvents.BUCKET_EMPTY, 2f, 0.6f);
        return true;
    }

    /** Roots over one of the valves that could be used. Never the last one, or there would be nothing left to see that it can be used. */
    public void root(RandomSource random) {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < valves.length; i++) if (valves[i] == Valve.READY) free.add(i);
        if (free.size() > 1) show(free.get(random.nextInt(free.size())), Valve.ROOTED);
    }

    /** @param emptying it runs out fast and the valves stay as they are: the boss is down */
    public void tick(boolean emptying) {
        now++;
        emptying |= shut;
        for (int i = 0; i < valves.length && !emptying; i++) if (valves[i] == Valve.RESTING && now >= readyAt[i]) show(i, Valve.READY);
        if (emptying) wanted = 0;
        if (water == wanted) {
            if (wanted == 0 || now < drainAt) return;
            wanted--;
            waterAt = now;
            drainAt = now + DRAIN_TICKS;
        }
        if (now < waterAt) return;
        waterAt = now + (emptying ? EMPTY_TICKS : FILL_TICKS);
        if (water < wanted) {
            pipes.water(water++, true);
            speaker.play(SoundEvents.BUCKET_EMPTY, 1.2f, 0.7f);
        } else {
            pipes.water(--water, false);
            speaker.play(SoundEvents.BUCKET_FILL, 1.2f, 0.7f);
        }
    }
}
