package com.killclaude.dev;

import static com.killclaude.dev.TestKit.fakePlayer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.killclaude.KillClaude;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyVoice;
import com.killclaude.layout.Layers;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.sound.Air;
import com.killclaude.sound.KcSounds;
import com.killclaude.sound.MusicPayload;
import com.killclaude.sound.Quiet;
import com.killclaude.sound.Track;
import com.killclaude.sound.Tracks;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The music's lists and its clock (docs/SOUND.md §3). What the client makes of them is {@code MusicScript}'s. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SoundGameTests {
    private SoundGameTests() {}

    private static JsonObject asset(String path) {
        try (Reader reader = new InputStreamReader(SoundGameTests.class.getResourceAsStream("/assets/killclaude/" + path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(path, e);
        }
    }

    /** Every line of Grok's is recorded, and its words are there to read. If this fails, run {@code art/voice/grok.py}. */
    @GameTest(template = "empty")
    public static void grokIsRecorded(GameTestHelper helper) {
        JsonObject sounds = asset("sounds.json"), texts = asset("lang/en_us.json");
        var lines = com.killclaude.rooms.content.parked.ending.GrokVoice.lines();
        lines.forEach((key, ticks) -> {
            helper.assertTrue(texts.has("killclaude.ending." + key), key + " has no text");
            helper.assertTrue(sounds.has("voice.grok." + key) && ticks > 10 && ticks < 170, key + " is not recorded, or takes " + ticks + " ticks");
            helper.assertTrue(SoundGameTests.class.getResource("/assets/killclaude/sounds/voice/grok/" + key.replace('.', '_') + ".ogg") != null, key + " has no sound");
        });
        for (String key : texts.keySet()) {
            String name = key.replaceFirst("^killclaude\\.ending\\.", "");
            if (!name.equals(key) && name.matches("road\\.\\d+|(mecha|tower)\\.(chat|round|flee)\\.\\d+")) helper.assertTrue(lines.containsKey(name), name + " is not recorded");
            // His name only falls once the mask has cracked.
            if (name.startsWith("road.")) helper.assertTrue(!texts.get(key).getAsString().toLowerCase(java.util.Locale.ROOT).contains("grok"), name + " says who he is");
        }
        helper.succeed();
    }

    /** Every sound of ours is in sounds.json, and has its words. */
    @GameTest(template = "empty")
    public static void soundsAreComplete(GameTestHelper helper) {
        JsonObject sounds = asset("sounds.json"), texts = asset("lang/en_us.json");
        for (String name : KcSounds.names()) {
            helper.assertTrue(sounds.has(name), name + " is not in sounds.json");
            String subtitle = "killclaude.subtitle." + name;
            helper.assertTrue(sounds.getAsJsonObject(name).has("subtitle") && sounds.getAsJsonObject(name).get("subtitle").getAsString().equals(subtitle), name + " has no subtitle");
            helper.assertTrue(texts.has(subtitle), subtitle + " has no text");
        }
        for (Air air : Air.values()) {
            helper.assertTrue(sounds.has(air.loop.sound()), air.loop.sound() + " is not in sounds.json");
            air.nows.forEach(now -> helper.assertTrue(sounds.has(now.sound()), now.sound() + " is not in sounds.json"));
        }
        for (Track track : Tracks.all()) {
            helper.assertTrue(sounds.has("music." + track.id()), track.id() + " is not in sounds.json");
            helper.assertTrue(texts.has("killclaude.music." + track.id()) && texts.has("killclaude.music.by." + track.composer()), track.id() + " has no name");
        }
        helper.succeed();
    }

    /** Who isn't in the list sounds like sheet metal, which is only right for the bosses. */
    @GameTest(template = "empty")
    public static void everyEnemyHasAVoice(GameTestHelper helper) {
        EnemyEntities.all().stream().filter(enemy -> !enemy.isBoss()).forEach(enemy -> helper.assertTrue(EnemyVoice.has(enemy.id().getPath()), enemy.id() + " has no voice: add it to EnemyVoice"));
        helper.succeed();
    }

    /** Every branch has a boss's song, and no two bosses of a world share one, or beating the second would open nothing. */
    @GameTest(template = "empty")
    public static void everyBranchHasItsSong(GameTestHelper helper) {
        for (Tracks.World world : Tracks.WORLDS) {
            Set<Track> had = new HashSet<>();
            world.bosses().values().forEach(boss -> helper.assertTrue(had.add(boss.choices().getFirst().songs().getFirst()), boss.id() + " shares its song"));
            helper.assertTrue(had.add(world.finale().choices().getFirst().songs().getFirst()), "the finale shares its song");
        }
        for (var layer : Layers.ALL) {
            helper.assertTrue(Tracks.WORLDS.stream().anyMatch(world -> Layers.ofMap(world.map()) == layer && world.open()), layer.id() + " has no music: give it a World in sound/Tracks");
            layer.branches().stream().filter(w -> !w.id().equals("start")).forEach(w -> helper.assertTrue(Tracks.WORLDS.stream().anyMatch(world -> world.bosses().containsKey(w.id())),
                    "no song for " + w.id() + ": add a Moment.boss to its world in sound/Tracks"));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recordsHaveToBeEarned(GameTestHelper helper) {
        ServerPlayer player = fakePlayer(helper.getLevel());
        Worlds worlds = Profiles.get(player, Worlds.PART);
        Branches branches = Profiles.get(player, Branches.PART);
        for (Tracks.Entry entry : Tracks.jukebox()) helper.assertTrue(entry.open(worlds, branches) == (entry.needs() == Tracks.Needs.NOTHING), entry.track().id() + " is wrong for a new player");
        TestKit.leave(player);
        helper.succeed();
    }

    /** One song, then quiet, then another. Whoever comes late waits for the next, but hears a record from the jukebox. */
    @GameTest(template = "empty")
    public static void songsLeaveRoom(GameTestHelper helper) {
        List<Track> songs = Tracks.HUB.songs();
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        Quiet quiet = new Quiet(() -> songs, 100, 1000, 1000);
        quiet.tick(99, List.of(a), false);
        helper.assertTrue(quiet.heardBy(a).track().isEmpty(), "it starts too early");
        quiet.tick(1, List.of(a), true);
        helper.assertTrue(quiet.heardBy(a).track().isEmpty(), "it starts in a fight");
        quiet.tick(1, List.of(a), false);
        MusicPayload first = quiet.heardBy(a);
        helper.assertTrue(!first.track().isEmpty() && !first.loop(), "no song");
        quiet.tick(5, List.of(a, b), false);
        helper.assertTrue(quiet.heardBy(b).track().isEmpty(), "somebody who came late hears it");
        quiet.tick(20 * 1000, List.of(a, b), false);
        helper.assertTrue(quiet.heardBy(a).track().isEmpty() && quiet.heardBy(a).serial() == first.serial(), "it is cut off at its end");
        quiet.tick(999, List.of(a, b), false);
        helper.assertTrue(quiet.heardBy(a).track().isEmpty(), "no quiet after it");
        quiet.tick(1, List.of(a, b), false);
        helper.assertTrue(!quiet.heardBy(b).track().isEmpty() && !quiet.heardBy(a).track().equals(first.track()), "the same again, or nothing");
        quiet.play(songs.getFirst(), List.of(a));
        quiet.tick(5, List.of(a, b), false);
        helper.assertTrue(quiet.heardBy(b).jukebox() && quiet.chosen() == songs.getFirst(), "a friend doesn't hear the jukebox");
        quiet.stop();
        helper.assertTrue(quiet.heardBy(a).track().isEmpty(), "it doesn't stop");
        helper.succeed();
    }
}
