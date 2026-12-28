package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.meta.Branches;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.sound.Air;
import com.killclaude.sound.AirStation;
import com.killclaude.sound.Jukebox;
import com.killclaude.sound.MusicStation;
import com.killclaude.sound.SoundModule;
import com.killclaude.sound.Tracks;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** The music as the client really plays it, and the jukebox (docs/SOUND.md §3), for {@link PlaygroundSelfTest}. */
final class MusicScript {
    private MusicScript() {}

    static void music(Map<String, PlacedButton> buttons) {
        // A command block far away doesn't answer.
        BlockPos stand = MusicStation.jukebox().offset(0, 0, -3);
        PlaygroundSelfTest.view(10, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0, false);
        // The playground's own comes by itself.
        then(200, p -> {});
        then(1, p -> check("music", Tracks.PLAYGROUND.songs().stream().anyMatch(song -> song.id().equals(SoundModule.sounding.get())), "the playground's own: " + SoundModule.sounding.get()));
        for (Tracks.Moment moment : Tracks.moments()) {
            press(buttons, "music/" + moment.id(), 1);
            hears(75, moment.first().id());
        }
        String boss = Tracks.WORLDS.getLast().finale().first().id();
        press(buttons, "music/" + Tracks.WORLDS.getLast().finale().id(), 1);
        hears(75, boss);
        press(buttons, "music/round", 1);
        hears(30, boss + "+1");
        press(buttons, "music/round", 1);
        hears(30, boss + "+2");
        Tracks.Moment calm = Tracks.WORLDS.getFirst().calm();
        press(buttons, "music/" + calm.id(), 1);
        hears(75, calm.first().id());
        press(buttons, "music/next", 1);
        hears(75, calm.songs().get(1).id());
        press(buttons, "music/" + calm.id(), 1);
        then(75, p -> {});
        then(1, p -> check("music", SoundModule.sounding.get().equals(calm.choices().get(1).songs().getFirst().id()), "the second choice: " + SoundModule.sounding.get()));
        press(buttons, "music/pulse", 1);
        // Only the beat.
        hears(75, "");
        for (int i = 0; i < 5; i++) press(buttons, "music/pulse", 25);
        press(buttons, "music/wool", 1);
        hears(40, "victory");
        hears(100, "");
        press(buttons, "music/stop", 70);

        ambience(buttons);
        press(buttons, "music/jukebox", 60);
        then(20, p -> look(p, Vec3.atCenterOf(MusicStation.jukebox()).add(0, 0.5, 0)));
        String locked = Tracks.WORLDS.getFirst().bosses().values().iterator().next().first().id();
        open();
        then(20, p -> check("jukebox", !Jukebox.use(p, MusicStation.jukebox(), Tracks.WORLDS.getFirst().finale().first().id()) || Profiles.get(p, Worlds.PART).hasBeaten("terraces"), "a locked record stays quiet"));
        then(2, net.minecraft.server.level.ServerPlayer::closeContainer);
        press(buttons, "music/unlock", 20);
        then(5, p -> check("jukebox", Tracks.jukebox().stream().allMatch(e -> e.open(Profiles.get(p, Worlds.PART), Profiles.get(p, Branches.PART))), "every record is open"));
        then(15, p -> check("jukebox", Jukebox.use(p, MusicStation.jukebox(), locked), "a record goes on"));
        hears(75, locked);
        open();
        then(25, net.minecraft.server.level.ServerPlayer::closeContainer);
        then(40, p -> check("jukebox", Jukebox.use(p, MusicStation.jukebox(), ""), "and off again"));
        hears(75, "");
    }

    /** The waterfall is found, the air changes, and a fight pushes both back. */
    private static void ambience(Map<String, PlacedButton> buttons) {
        then(80, p -> AirStation.toWater(p));
        for (Air air : Air.values()) {
            press(buttons, "air/air_" + air.id(), 25);
            sounds("falls=1 streams=1 shores=0 air=" + air.name());
        }
        press(buttons, "air/fight", 25);
        sounds("room=12");
        press(buttons, "air/inside", 80);
        sounds("room=50");
        press(buttons, "air/open", 90);
        sounds("room=100");
        press(buttons, "air/off", 25);
        press(buttons, "music/stop", 5);
    }

    private static void sounds(String what) {
        then(1, p -> check("ambience", SoundModule.ambient.get().contains(what), SoundModule.ambient.get() + ", should have " + what));
    }

    private static void open() {
        then(4, p -> PlaygroundSelfTest.holdUse = true);
        then(40, p -> PlaygroundSelfTest.holdUse = false);
    }

    private static void hears(int after, String song) {
        then(after, p -> {});
        then(1, p -> check("music", SoundModule.sounding.get().equals(song), "hears \"" + SoundModule.sounding.get() + "\", should be \"" + song + "\""));
    }
}
