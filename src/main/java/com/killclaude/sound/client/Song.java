package com.killclaude.sound.client;

import com.killclaude.mixin.client.SongChannelAccess;
import com.killclaude.mixin.client.SoundEngineAccess;
import com.killclaude.sound.Track;
import com.mojang.blaze3d.audio.Channel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** One song on its way through the game: it can fade, hold its breath and climb, all of it smoothly. */
final class Song extends AbstractTickableSoundInstance {
    /** Ticks a rise in pitch takes. */
    private static final int CLIMB = 24;

    final int serial;
    final Track track;
    private float loud = 1, wants = 1, perTick = 1 / 40f;
    private int step, climbing;
    private float from = 1;
    private boolean held, leaving, paused;

    Song(int serial, Track track, boolean loop) {
        super(SoundEvent.createVariableRangeEvent(track.sound()), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.serial = serial;
        this.track = track;
        looping = loop;
        delay = 0;
        relative = true;
        attenuation = Attenuation.NONE;
    }

    /** Gone after this many ticks. */
    void leave(int ticks) {
        if (leaving) return;
        leaving = true;
        perTick = 1f / Math.max(1, ticks);
        if (paused) stop();
    }

    /** Silent, and later on from the same note. */
    void hold(boolean hold) {
        held = hold;
    }

    /** @param share of its full loudness */
    void loudness(float share) {
        wants = share;
    }

    /** It begins this loud instead of at full strength. Before it is played. */
    void from(float share) {
        loud = wants = share;
    }

    /** Whatever it is on its way to, it gets there in a few ticks: a boss's name has come down. */
    void swell() {
        if (!leaving) perTick = 1 / 6f;
    }

    /** How many rounds of the fight are behind you: each lifts it by half a tone. */
    void step(int rounds) {
        if (rounds == step) return;
        step = rounds;
        from = pitch;
        climbing = CLIMB;
    }

    @Override
    public void tick() {
        float target = leaving || held ? 0 : wants;
        loud = loud < target ? Math.min(target, loud + perTick) : Math.max(target, loud - perTick);
        float to = (float) Math.pow(2, step / 12.0), dip = 1;
        if (climbing > 0) {
            climbing--;
            float t = 1 - climbing / (float) CLIMB;
            // It sinks and gathers itself before it goes up.
            float sink = (float) Math.sin(Math.PI * t);
            dip = 1 - 0.55f * sink;
            pitch = (from + (to - from) * t) * (1 - 0.06f * sink);
        } else {
            pitch = to;
        }
        volume = loud * dip;
        if (leaving && loud <= 0) {
            stop();
            return;
        }
        boolean pause = held && loud <= 0;
        // Again each tick: when the game itself is unpaused, so is every sound.
        if (pause) channel(Channel::pause);
        else if (paused) channel(Channel::unpause);
        paused = pause;
    }

    private void channel(java.util.function.Consumer<Channel> what) {
        ChannelAccess.ChannelHandle handle = ((SongChannelAccess) ((SoundEngineAccess) Minecraft.getInstance().getSoundManager()).killclaude$engine()).killclaude$channels().get(this);
        if (handle != null) handle.execute(what);
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    int step() {
        return step;
    }

    boolean paused() {
        return paused;
    }
}
