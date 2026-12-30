package com.killclaude.sound.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.HudState;
import com.killclaude.sound.MusicPayload;
import com.killclaude.sound.SoundModule;
import com.killclaude.sound.Track;
import com.killclaude.sound.Tracks;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.jetbrains.annotations.Nullable;

/** Makes what the server asked for sound (docs/SOUND.md §3): one song at a time, and never a hard edge, except where a boss falls. Client thread only. */
public final class GameMusic {
    private GameMusic() {}

    /** Ticks. A boss does not wait for the last song to leave slowly. */
    private static final int LEAVE = 60, LEAVE_FOR_BOSS = 12, AGAIN = 40;
    /** How loud it is for somebody who is out. */
    private static final float OUT = 0.35f;
    private static final int MOST_STEPS = 3;

    /** What the server asked for, and what counts: the credits have a song of their own while they roll. */
    private static MusicPayload asked = MusicPayload.SILENCE, want = MusicPayload.SILENCE;
    /** The server counts its songs up from 0, the credits theirs down. */
    private static int credits;
    private static boolean rolling;
    private static @Nullable Song song;
    /** The calm song that has been heard: it does not start again. */
    private static int heard;
    private static int wait;

    /**
     * Where a boss's film is (docs/SOUND.md §3c): the fight's song waits while the film shows the place without the boss, begins under
     * the picture on the cut to it, and is at full strength when its name comes down.
     */
    public enum Entrance { NONE, PLACE, RISES }

    /** How loud the fight's song is while the boss gets up. */
    private static final float UNDER = 0.5f;
    /** Ticks. No film is longer, so a film that never says it ended can't keep a fight silent. */
    private static final int LONGEST_FILM = 200;
    private static Entrance entrance = Entrance.NONE;
    private static int entranceLeft;

    static void init() {
        SoundModule.onMusic = payload -> {
            asked = payload;
            if (!rolling) want = payload;
        };
        SoundModule.onVictory = payload -> Victory.start(payload.count());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel().isClientSide()) forget();
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> forget());
        NeoForge.EVENT_BUS.addListener(GameMusic::onSound);
    }

    /** The record somebody put on here, or null. */
    static @Nullable Track record() {
        return want.jukebox() ? Tracks.get(want.track()) : null;
    }

    /** What the player is busy with, so that the place itself can step back. */
    static MusicPayload.Focus focus() {
        return asked.focus();
    }

    /** See {@link SoundModule#sounding}. */
    public static String playing() {
        if (Victory.on()) return "victory";
        if (Rag.on()) return Tracks.GALLERY_RAG;
        Song now = song;
        return now != null && !now.paused() && Minecraft.getInstance().getSoundManager().isActive(now) ? now.track.id() + (now.step() > 0 ? "+" + now.step() : "") : "";
    }

    /** Told by the film of a boss that comes in. {@link Entrance#NONE} when its name is up, or when the film is over or skipped. */
    public static void entrance(Entrance now) {
        if (now == Entrance.NONE && entrance != Entrance.NONE && song != null) song.swell();
        entrance = now;
        entranceLeft = now == Entrance.NONE ? 0 : LONGEST_FILM;
    }

    /** For the robots: where the film has the fight's song. */
    public static Entrance entrance() {
        return entrance;
    }

    /** A fight's song that rounds lift is a boss's. A ride's and a part of the ending's keep their own time. */
    private static boolean boss() {
        return want.loop() && want.step() >= 0;
    }

    /** The song of the menu once Claude is saved, for as long as the credits roll in a world. */
    public static void credits(boolean on) {
        if (on == rolling) return;
        rolling = on;
        want = on ? new MusicPayload(--credits, Tracks.CREDITS.first().id(), false, false, false, 0, -1) : asked;
    }

    private static void forget() {
        rolling = false;
        asked = want = MusicPayload.SILENCE;
        entrance = Entrance.NONE;
        silence();
        Pulse.stop();
        Victory.stop();
        Rag.stop();
        heard = wait = 0;
    }

    private static void silence() {
        if (song != null) Minecraft.getInstance().getSoundManager().stop(song);
        song = null;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        if (mc.level == null || mc.player == null || MenuMusic.on()) {
            silence();
            Pulse.stop();
            Victory.stop();
            Rag.stop();
            return;
        }
        // Turned off, Minecraft drops the song but still counts it as playing.
        if (mc.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0) {
            if (song != null && !want.loop()) heard = song.serial;
            silence();
            Pulse.stop();
            Victory.stop();
            Rag.stop();
            return;
        }
        Victory.tick();
        if (entranceLeft > 0 && --entranceLeft == 0) entrance(Entrance.NONE);
        float share = !boss() ? 1 : switch (entrance) {
            case NONE -> 1;
            case PLACE -> 0;
            case RISES -> UNDER;
        };
        // Whatever begins meanwhile waits for its last chord.
        Pulse.tick(Victory.on() ? -1 : want.pulse());
        if (song != null && (song.isStopped() || !mc.getSoundManager().isActive(song))) {
            // A fight's song only ends by itself when another sound device takes over.
            if (!song.isStopped()) wait = AGAIN;
            if (!song.isLooping()) heard = song.serial;
            song = null;
        }
        if (song != null) {
            if (song.serial != want.serial()) {
                if (want.cut()) silence();
                else song.leave(want.loop() || Victory.on() ? LEAVE_FOR_BOSS : LEAVE);
            } else {
                song.hold(want.pulse() >= 0);
                song.loudness((mc.player.isSpectator() ? OUT : 1) * share);
                if (want.loop() && want.step() >= 0) song.step(Math.min(MOST_STEPS, Math.max(want.step(), HudState.bossRound() - 1)));
            }
        }
        // The one song that is no file: ours, played note by note (docs/SOUND.md §3e).
        // It waits until whatever played before has left, so that two tunes never sound at once.
        boolean rag = Rag.is(want.track()) && song == null && want.serial() != heard && !Victory.on() && want.pulse() < 0;
        if (Rag.tick(rag, want.loop(), mc.player.isSpectator() ? OUT : 1)) heard = want.serial();
        if (Rag.is(want.track())) return;
        if (wait > 0) wait--;
        else if (song == null && !Victory.on() && want.serial() != heard && want.pulse() < 0 && share > 0) {
            Track track = Extras.real(Tracks.get(want.track()));
            if (track == null) return;
            song = new Song(want.serial(), track, want.loop());
            if (share < 1) song.from(share);
            mc.getSoundManager().play(song);
        }
    }

    /** Minecraft's cave noises mean nothing in our levels (docs/SOUND.md §4). */
    private static void onSound(PlaySoundEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getSound() == null || mc.level == null || !mc.level.dimension().location().getNamespace().equals(KcIds.id("x").getNamespace())) return;
        String name = event.getSound().getLocation().getPath();
        if (name.equals("ambient.cave") || name.startsWith("ambient.") && name.endsWith(".mood")) event.setSound(null);
    }
}
