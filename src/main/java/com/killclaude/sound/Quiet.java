package com.killclaude.sound;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.jetbrains.annotations.Nullable;

/**
 * Music as Minecraft has it: one song, then minutes of nothing but the place itself (docs/SOUND.md §3). One of these for each place
 * where people hear the same: a run's main area, a hub, the playground. Its clock only runs while somebody is there.
 */
public final class Quiet {
    /** A little longer than the song: some games start it late. */
    private static final int MARGIN = 20 * 3;

    /** @param open whoever comes in later hears it too, from its start */
    record Cue(int serial, Track track, boolean open) {}

    private final Supplier<List<Track>> songs;
    private final int first, gapFrom, gapTo;
    private final Random random = new Random();
    private final List<Track> bag = new ArrayList<>();
    private final Set<UUID> hears = new HashSet<>();
    private @Nullable Cue cue;
    /** Ticks until the song is over, or until the next one. */
    private int left;
    /** The song that ended by itself, for those who are a little behind. */
    private int over;

    /** All in ticks. @param first until the first song, from when somebody is there */
    public Quiet(Supplier<List<Track>> songs, int first, int gapFrom, int gapTo) {
        this.songs = songs;
        this.first = left = first;
        this.gapFrom = gapFrom;
        this.gapTo = gapTo;
    }

    /** @param held a fight has the word: time stands still */
    public void tick(int ticks, Collection<UUID> here, boolean held) {
        if (here.isEmpty()) {
            quiet(first);
            return;
        }
        if (cue != null) {
            if (cue.open()) hears.addAll(here);
            hears.retainAll(here);
            if (hears.isEmpty()) {
                quiet(first);
                return;
            }
        }
        if (held) return;
        left -= ticks;
        if (left > 0) return;
        if (cue != null) {
            int serial = cue.serial();
            quiet(gapFrom + random.nextInt(gapTo - gapFrom + 1));
            over = serial;
            return;
        }
        start(next(), here, false);
    }

    private Track next() {
        List<Track> all = songs.get();
        bag.retainAll(all);
        if (bag.isEmpty()) {
            bag.addAll(all);
            Collections.shuffle(bag, random);
        }
        return bag.removeLast();
    }

    /** Somebody put this on. It takes the place of whatever plays. */
    public void play(Track track, Collection<UUID> here) {
        start(track, here, true);
    }

    private void start(Track track, Collection<UUID> here, boolean open) {
        cue = new Cue(Conductor.serial(), track, open);
        left = track.seconds() * 20 + MARGIN;
        over = 0;
        hears.clear();
        hears.addAll(here);
    }

    /** Off, and nothing by itself for a while. */
    public void stop() {
        quiet(gapFrom);
    }

    private void quiet(int until) {
        cue = null;
        over = 0;
        left = until;
        hears.clear();
    }

    /** Nothing plays, and the next song is on its way. */
    boolean waiting() {
        return cue == null;
    }

    /** The song somebody put on and that still plays, or null. */
    public @Nullable Track chosen() {
        return cue != null && cue.open() ? cue.track() : null;
    }

    public MusicPayload heardBy(UUID player) {
        if (cue == null) return new MusicPayload(over, "", false, false, false, 0, -1);
        return hears.contains(player) ? new MusicPayload(cue.serial(), cue.track().id(), false, cue.open(), false, 0, -1) : MusicPayload.SILENCE;
    }
}
