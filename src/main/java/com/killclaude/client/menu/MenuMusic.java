package com.killclaude.client.menu;

import com.killclaude.KcIds;
import com.killclaude.world.Home;
import com.killclaude.world.Playground;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.sound.SoundEngineLoadEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * The music before the game starts (docs/HUD_AND_UI.md §6): Ward, or Wait once Claude is saved, then Taswell
 * for as long as you stay. The menus and the invite lobby share it, and the song runs on through the
 * loading screen between them. All of it is C418's, from the player's own game files.
 */
public final class MenuMusic {
    private MenuMusic() {}

    public static final Music BEFORE = new Music(SoundEvents.MUSIC_DISC_WARD, 20, 60, true);
    public static final Music AFTER = new Music(SoundEvents.MUSIC_DISC_WAIT, 20, 60, true);
    /** Minecraft has Taswell only as one of the creative-mode tracks, so sounds.json gives it a name of its own. */
    public static final Music LOOP = new Music(Holder.direct(SoundEvent.createVariableRangeEvent(KcIds.id("music.taswell"))), 0, 0, true);

    /** Aria Math, with a minute or two of quiet before it comes round again: people test here for hours. */
    public static final Music PLAYGROUND = new Music(Holder.direct(SoundEvent.createVariableRangeEvent(KcIds.id("music.aria_math"))), 20 * 60, 20 * 120, true);

    /** A world starts in the empty overworld, for as long as the hub takes to build, and then you stand with your party. */
    private static final int BUILDING_TICKS = 20 * 60, ARRIVING_TICKS = 40;

    /** The first song has been heard to start; once nothing plays after that, it is over. */
    private static boolean started, over;
    private static int inWorld;
    private static long lastFed;
    private static @Nullable SoundInstance track;

    static void init(IEventBus modBus) {
        OneSong.init();
        // Another sound device, like headphones plugged in, silences everything. That is not the end of the first song: play it again.
        modBus.addListener((SoundEngineLoadEvent event) -> started = false);
        NeoForge.EVENT_BUS.addListener(MenuMusic::onSelect);
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> feed());
    }

    /**
     * Minecraft draws the loading screen without ticking, and a streamed song that is not topped up runs dry
     * after about four seconds. This tops it up from the frames instead.
     */
    private static void feed() {
        long now = Util.getMillis();
        if (now - lastFed < 250 || track() == null) return;
        lastFed = now;
        Minecraft.getInstance().getSoundManager().tick(true);
    }

    /** Back to the first song. */
    static void restart() {
        started = over = false;
    }

    /** The song of ours that is playing right now. */
    public static @Nullable SoundInstance track() {
        return track != null && Minecraft.getInstance().getSoundManager().isActive(track) ? track : null;
    }

    /** Minecraft silences everything when a world loads or closes ({@code mixin/client/KeepMenuMusicMixin} and {@code KeepMenuMusicOnMoveMixin}); our song stays. */
    public static void stopTheRest(SoundManager sounds) {
        if (track() == null) {
            sounds.stop();
            return;
        }
        for (SoundSource source : SoundSource.values()) if (source != SoundSource.MUSIC) sounds.stop(null, source);
    }

    private static void onSelect(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        SoundInstance playing = event.getPlayingMusic();
        track = playing != null && (is(playing, BEFORE) || is(playing, AFTER) || is(playing, LOOP)) ? playing : null;
        if (!belongs(mc)) {
            // The game has begun. Its own music does not cut ours off, so we do.
            if (track != null) mc.getMusicManager().stopPlaying();
            track = null;
            restart();
            if (Playground.isPlayground(mc.level)) event.setMusic(PLAYGROUND);
            return;
        }
        Music first = Menus.saved() ? AFTER : BEFORE;
        if (!over) {
            if (playing != null && is(playing, first) && mc.getSoundManager().isActive(playing)) started = true;
            else if (started && playing == null) over = true;
        }
        event.setMusic(over ? LOOP : first);
    }

    private static boolean belongs(Minecraft mc) {
        if (mc.level == null) {
            inWorld = 0;
            return true;
        }
        if (com.killclaude.lobby.client.LobbyClient.waiting()) {
            inWorld = BUILDING_TICKS;
            return true;
        }
        if (track == null || mc.isLocalServer() && Home.door() != Home.Door.LOBBY && Home.door() != Home.Door.SOLO) return false;
        if (mc.level.dimension() == Level.OVERWORLD) return inWorld++ < BUILDING_TICKS;
        inWorld = Math.max(inWorld, BUILDING_TICKS - ARRIVING_TICKS);
        return inWorld++ < BUILDING_TICKS;
    }

    private static boolean is(SoundInstance sound, Music music) {
        return music.getEvent().value().getLocation().equals(sound.getLocation());
    }
}
