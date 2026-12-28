package com.killclaude.sound;

import com.killclaude.layout.Wings;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Worlds;
import com.killclaude.run.Run;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * Every song the game uses, and where (docs/SOUND.md §3a). The music system and the jukebox both read this. A new world is one
 * {@link World} here; a new song also needs a line in {@code sounds.json} and one in {@code lang/en_us/music.json}.
 */
public final class Tracks {
    private Tracks() {}

    private static final Map<String, Track> ALL = new LinkedHashMap<>();

    private static Track track(String id, String composer, int seconds, int colour) {
        Track track = new Track(id, composer, seconds, colour);
        ALL.put(id, track);
        return track;
    }

    // Home is C418's: the menu, the hub, the playground.
    private static final Track WARD = track("ward", "c418", 252, 0x2F7D4F), WAIT = track("wait", "c418", 238, 0x5AA0D8), TASWELL = track("taswell", "c418", 516, 0x8A6FC0);
    private static final Track SWEDEN = track("sweden", "c418", 230, 0x4C8C4A), MICE_ON_VENUS = track("mice_on_venus", "c418", 281, 0xD9A441),
            WET_HANDS = track("wet_hands", "c418", 90, 0x4F9BC4), HAGGSTROM = track("haggstrom", "c418", 192, 0xB5603C);
    private static final Track ARIA_MATH = track("aria_math", "c418", 310, 0x6A5ACD);

    private static final Track FLOATING_DREAM = track("floating_dream", "tanioka", 206, 0xE8A0BF), COMFORTING_MEMORIES = track("comforting_memories", "tanioka", 276, 0xF2C36B),
            AN_ORDINARY_DAY = track("an_ordinary_day", "tanioka", 332, 0x8FBF6A), KOMOREBI = track("komorebi", "tanioka", 288, 0x6FB58C);
    private static final Track STAND_TALL = track("stand_tall", "raine", 309, 0x7FA7C9), LEFT_TO_BLOOM = track("left_to_bloom", "raine", 344, 0xD98CB3),
            ONE_MORE_DAY = track("one_more_day", "raine", 279, 0xE0B060), WENDING = track("wending", "raine", 315, 0x6C8F6C);
    private static final Track MINECRAFT = track("minecraft", "c418", 261, 0x7A9A4F), SUBWOOFER_LULLABY = track("subwoofer_lullaby", "c418", 210, 0x4A6FA5),
            LIVING_MICE = track("living_mice", "c418", 188, 0xC98F5A);

    private static final Track BLOCKS = track("blocks", "c418", 346, 0xD8502E), CHIRP = track("chirp", "c418", 186, 0xB02E26), MALL = track("mall", "c418", 198, 0x7B5EA7),
            STAL = track("stal", "c418", 151, 0x3A3A3A), STRAD = track("strad", "c418", 189, 0xE9E9E9), CAT = track("cat", "c418", 186, 0x5BB03A),
            MELLOHI = track("mellohi", "c418", 97, 0xA35BBF), FAR = track("far", "c418", 175, 0x9BCB3C);
    private static final Track OTHERSIDE = track("otherside", "raine", 196, 0x3C8FA8), PIGSTEP = track("pigstep", "raine", 149, 0xC9302C), CREATOR = track("creator", "raine", 177, 0xC77A3F);
    private static final Track PRECIPICE = track("precipice", "cherof", 300, 0x55A39A), RELIC = track("relic", "cherof", 219, 0x4FA3C7);

    private static final Track CRESCENT_DUNES = track("crescent_dunes", "cherof", 249, 0xE3C07A), ECHO_IN_THE_WIND = track("echo_in_the_wind", "cherof", 297, 0xD98A5B),
            A_FAMILIAR_ROOM = track("a_familiar_room", "cherof", 242, 0xB98A6A), BROMELIAD = track("bromeliad", "cherof", 313, 0xD0566E);
    private static final Track MUSIC_BOX = track("creator_music_box", "raine", 74, 0xE7B7C8);

    /** A choice for a moment: one song, or a few that take turns. */
    public record Choice(List<Track> songs) {
        static Choice of(Track... songs) {
            return new Choice(List.of(songs));
        }
    }

    /**
     * Something that has music.
     *
     * @param label   for the playground's sign
     * @param choices the first is what plays. The others are there for james to hear, until he has picked
     */
    public record Moment(String id, String label, List<Choice> choices) {
        static Moment of(String id, String label, Choice... choices) {
            return new Moment(id, label, List.of(choices));
        }

        private static Moment boss(String id, String label, Track... songs) {
            return new Moment(id, label, java.util.Arrays.stream(songs).map(Choice::of).toList());
        }

        public List<Track> songs() {
            return choices.get(PICKED.getOrDefault(id, 0) % choices.size()).songs();
        }

        public Track first() {
            return songs().getFirst();
        }

        /** From now on the next choice counts, until the game is closed. The playground's buttons do this. */
        void pickNext() {
            PICKED.merge(id, 1, Integer::sum);
        }
    }

    /** Only what was tried out in the playground. Any thread. */
    private static final Map<String, Integer> PICKED = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * A world's music.
     *
     * @param map    the id of its main area
     * @param calm   takes turns while you explore
     * @param bosses by branch
     * @param open   whether runs go there. Until then the jukebox doesn't show its records, because nobody could unlock them
     */
    public record World(String map, Moment calm, Map<String, Moment> bosses, Moment finale, boolean open) {}

    /** There from the start. */
    public static final List<Track> MENU = List.of(WARD, WAIT, TASWELL);
    public static final Moment HUB = Moment.of("hub", "The hub", Choice.of(SWEDEN, MICE_ON_VENUS, WET_HANDS, HAGGSTROM));
    public static final Moment CREDITS = Moment.of("credits", "The credits", Choice.of(WAIT));
    public static final Moment PLAYGROUND = Moment.of("playground", "Playground", Choice.of(ARIA_MATH));

    public static final List<World> WORLDS = List.of(new World("terraces",
            Moment.of("terraces", "The Terraces", Choice.of(FLOATING_DREAM, COMFORTING_MEMORIES, AN_ORDINARY_DAY, KOMOREBI),
                    Choice.of(STAND_TALL, LEFT_TO_BLOOM, ONE_MORE_DAY, WENDING), Choice.of(MINECRAFT, SUBWOOFER_LULLABY, LIVING_MICE)),
            bosses(Moment.boss("moving_parts", "Stationmaster", BLOCKS, MALL, CHIRP),
                    Moment.boss("containment", "Hall Monitor", CHIRP, MELLOHI, STRAD),
                    Moment.boss("load_test", "Dockhand", STAL, STRAD, RELIC),
                    Moment.boss("line_of_sight", "Stargazer", OTHERSIDE, FAR, RELIC),
                    Moment.boss("drop_tower", "High Striker", MALL, CAT, PIGSTEP),
                    Moment.boss("greenhouse", "Gardener", CAT, MELLOHI, FAR),
                    Moment.boss("firework_shed", "Firework bosses", STRAD, PIGSTEP, MALL)),
            Moment.boss("tutorial", "The Tutorial", CREATOR, PRECIPICE, PIGSTEP), true),
            // Its branches and bosses aren't built yet, so their ids and labels are the brief's names (docs/layers/sandbox §4).
            new World("sandbox", Moment.of("sandbox", "The Sandbox", Choice.of(CRESCENT_DUNES, ECHO_IN_THE_WIND, A_FAMILIAR_ROOM, BROMELIAD),
                    Choice.of(STAND_TALL, LEFT_TO_BLOOM, ONE_MORE_DAY, WENDING)),
                    bosses(Moment.boss("hourglass", "The Hourglass", FAR, STAL),
                            Moment.boss("toy_boat", "The Toy Boat", MELLOHI, MALL),
                            Moment.boss("high_noon", "High Noon", RELIC, BLOCKS),
                            Moment.boss("toy_chest", "The Toy Chest", MUSIC_BOX, CAT),
                            Moment.boss("garbage_collection", "Garbage Collection", STRAD, CHIRP),
                            Moment.boss("pull_request", "Pull Request", PIGSTEP, OTHERSIDE)),
                    Moment.boss("sandbox_finale", "Sandbox finale", PRECIPICE, CREATOR), false));

    private static Map<String, Moment> bosses(Moment... all) {
        Map<String, Moment> out = new LinkedHashMap<>();
        for (Moment boss : all) out.put(boss.id(), boss);
        return out;
    }

    public static List<Track> all() {
        return List.copyOf(ALL.values());
    }

    public static @Nullable Track get(String id) {
        return ALL.get(id);
    }

    /** Everything that can be tried out. */
    public static List<Moment> moments() {
        List<Moment> out = new ArrayList<>(List.of(HUB));
        for (World world : WORLDS) {
            out.add(world.calm());
            out.addAll(world.bosses().values());
            out.add(world.finale());
        }
        return out;
    }

    /** A map without music of its own borrows the first world's. */
    public static World world(String map) {
        return WORLDS.stream().filter(w -> w.map().equals(map)).findFirst().orElse(WORLDS.getFirst());
    }

    /** What plays in a boss fight: the last one's, or that of the branch it is in. */
    public static Track boss(String map, String place, String fight) {
        World world = world(map);
        if (fight.equals(Run.EXAM)) return world.finale().first();
        for (World any : WORLDS) if (any.bosses().containsKey(place)) return any.bosses().get(place).first();
        return world.finale().first();
    }

    // ---- The jukebox ----------------------------------------------------------------------------

    /** What opens a song. */
    public enum Needs { NOTHING, VISIT, BRANCH, WIN }

    /** @param of the world's or the branch's id */
    public record Entry(Track track, Needs needs, String of) {
        public boolean open(Worlds worlds, Branches branches) {
            return switch (needs) {
                case NOTHING -> true;
                case VISIT -> worlds.hasVisited(of);
                case BRANCH -> branches.has(of);
                case WIN -> worlds.hasBeaten(of);
            };
        }
    }

    /** All its records in order, each song once. A branch that no run can have yet is left out, because nobody could open it. */
    public static List<Entry> jukebox() {
        List<Entry> out = new ArrayList<>();
        Set<Track> had = new HashSet<>();
        for (Track track : MENU) add(out, had, track, Needs.NOTHING, "");
        for (Track track : HUB.songs()) add(out, had, track, Needs.NOTHING, "");
        for (World world : WORLDS) {
            if (!world.open()) continue;
            for (Track track : world.calm().songs()) add(out, had, track, Needs.VISIT, world.map());
            world.bosses().forEach((branch, boss) -> {
                if (Wings.exists(branch)) add(out, had, boss.first(), Needs.BRANCH, branch);
            });
            add(out, had, world.finale().first(), Needs.WIN, world.map());
        }
        return out;
    }

    private static void add(List<Entry> out, Set<Track> had, Track track, Needs needs, String of) {
        if (had.add(track)) out.add(new Entry(track, needs, of));
    }
}
