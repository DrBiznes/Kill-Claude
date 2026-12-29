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

    private static Track extra(String id, String composer, int seconds, int colour, Track orElse) {
        Track track = new Track(id, composer, seconds, colour, orElse.id());
        ALL.put(id, track);
        return track;
    }

    // Home is C418's: the menu, the hub, the playground.
    private static final Track WARD = track("ward", "c418", 252, 0x2F7D4F), WAIT = track("wait", "c418", 238, 0x5AA0D8), TASWELL = track("taswell", "c418", 516, 0x8A6FC0);
    private static final Track SWEDEN = track("sweden", "c418", 230, 0x4C8C4A), MICE_ON_VENUS = track("mice_on_venus", "c418", 281, 0xD9A441),
            WET_HANDS = track("wet_hands", "c418", 90, 0x4F9BC4), HAGGSTROM = track("haggstrom", "c418", 192, 0xB5603C);
    private static final Track ARIA_MATH = track("aria_math", "c418", 310, 0x6A5ACD), BIOME_FEST = track("biome_fest", "c418", 383, 0x6FBF73), BLIND_SPOTS = track("blind_spots", "c418", 332, 0xC2607A),
            HAUNT_MUSKIE = track("haunt_muskie", "c418", 362, 0xD6A24A), DREITON = track("dreiton", "c418", 497, 0x4FA8A0), MOOG_CITY_2 = track("moog_city_2", "c418", 184, 0xE0C36A);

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

    private static final Track INFINITE_AMETHYST = track("infinite_amethyst", "raine", 272, 0xA58BE0), SO_BELOW = track("so_below", "raine", 319, 0x4C8E95),
            RUBEDO = track("rubedo", "raine", 312, 0xA8322E), CHRYSOPOEIA = track("chrysopoeia", "raine", 303, 0xD9A62E), FIREBUGS = track("firebugs", "raine", 313, 0xE08A3C),
            LABYRINTHINE = track("labyrinthine", "raine", 325, 0x5E8C6A), AERIE = track("aerie", "raine", 297, 0x86A88F), ANCESTRY = track("ancestry", "raine", 344, 0x2F5D66),
            DEEPER = track("deeper", "raine", 303, 0x2E4A6B), ELD_UNKNOWN = track("eld_unknown", "raine", 297, 0x6B5B8C), ENDLESS = track("endless", "raine", 402, 0xB9D3E8);
    private static final Track AXOLOTL = track("axolotl", "c418", 303, 0xE79AB8), DRAGON_FISH = track("dragon_fish", "c418", 372, 0x3F8FA0), SHUNIJI = track("shuniji", "c418", 244, 0x5FB3B3);
    private static final Track PUZZLEBOX = track("puzzlebox", "cherof", 300, 0xC08A4A), WATCHER = track("watcher", "cherof", 332, 0x7A8A99), FEATHERFALL = track("featherfall", "cherof", 344, 0xDDE3C2);
    private static final Track POKOPOKO = track("pokopoko", "tanioka", 305, 0xE8B84C);
    // What 1.21.1 has and no other world uses: C418's oldest, and the menu's.
    private static final Track CLARK = track("clark", "c418", 202, 0xC9A66B), DANNY = track("danny", "c418", 255, 0xB8794A), DRY_HANDS = track("dry_hands", "c418", 68, 0xD8C8A0);
    private static final Track YAKUSOKU = track("yakusoku", "tanioka", 271, 0xF0E6D2), FLOATING_TREES = track("floating_trees", "c418", 245, 0x9CC6A0),
            BEGINNING_2 = track("beginning_2", "c418", 183, 0xB7B0D8), MUTATION = track("mutation", "c418", 195, 0x8C8FB0);
    private static final Track BALLAD_OF_THE_CATS = track("ballad_of_the_cats", "c418", 280, 0x7A4B3A), DEAD_VOXEL = track("dead_voxel", "c418", 304, 0x5A3A3A);
    /**
     * From Minecraft 1.21.6, by Amos Roddy; Tears is its record. 1.21.1 doesn't have their files and we ship no audio, so they only play for somebody
     * whose resource packs bring them, under Minecraft's own file names. Everybody else hears the song named last (docs/SOUND.md §3d).
     */
    private static final Track LILYPAD = extra("lilypad", "roddy", 236, 0x7FB77E, YAKUSOKU), FIREFLIES = extra("fireflies", "roddy", 156, 0xE6D36A, FLOATING_TREES),
            OS_PIANO = extra("os_piano", "roddy", 275, 0xE8E0D0, BALLAD_OF_THE_CATS), BROKEN_CLOCKS = extra("broken_clocks", "roddy", 214, 0xB08D57, PRECIPICE),
            BELOW_AND_ABOVE = extra("below_and_above", "roddy", 212, 0x6C9BD1, STRAD), TEARS = extra("tears", "roddy", 175, 0xDDE6F0, OTHERSIDE);
    /** From Minecraft 26.2, by fingerspit, on the same terms. */
    private static final Track EBB = extra("ebb", "fingerspit", 306, 0x3E7C8C, AXOLOTL), SHORES = extra("shores", "fingerspit", 320, 0xD9C9A3, DRAGON_FISH),
            MEMORIES = extra("memories", "fingerspit", 245, 0xC4A484, CLARK), NIGHTLY = extra("nightly", "fingerspit", 302, 0x2E3A5F, DANNY),
            HOME = extra("home", "fingerspit", 380, 0x8FBF6A, SWEDEN), BOUNCE = extra("bounce", "fingerspit", 235, 0xF25C54, PIGSTEP);
    /** Songs you know, played too slowly: something is only pretending to be home. */
    private static final Track SWEDEN_WRONG = track("sweden_wrong", "c418", 320, 0x4A4A4A), CAT_WRONG = track("cat_wrong", "c418", 238, 0x4A4A4A);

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
    /** What C418 wrote for building in creative mode. */
    public static final Moment PLAYGROUND = Moment.of("playground", "Playground", Choice.of(ARIA_MATH, BIOME_FEST, BLIND_SPOTS, HAUNT_MUSKIE, DREITON, MOOG_CITY_2));

    public static final List<World> WORLDS = List.of(new World("terraces",
            Moment.of("terraces", "The Terraces", Choice.of(FLOATING_DREAM, COMFORTING_MEMORIES, AN_ORDINARY_DAY, KOMOREBI),
                    Choice.of(STAND_TALL, LEFT_TO_BLOOM, ONE_MORE_DAY, WENDING), Choice.of(MINECRAFT, SUBWOOFER_LULLABY, LIVING_MICE)),
            bosses(Moment.boss("moving_parts", "Stationmaster", BLOCKS, MALL, CHIRP),
                    Moment.boss("containment", "Hall Monitor", CHIRP, MELLOHI, STRAD),
                    Moment.boss("load_test", "Dockhand", STAL, STRAD, RELIC),
                    Moment.boss("line_of_sight", "Stargazer", OTHERSIDE, FAR, RELIC),
                    Moment.boss("drop_tower", "High Striker", MALL, CAT, PIGSTEP),
                    Moment.boss("clock_tower", "Grandfather", MELLOHI, STAL),
                    Moment.boss("playhouse", "Prompter", RELIC, FAR),
                    Moment.boss("greenhouse", "Gardener", CAT, MELLOHI, FAR),
                    Moment.boss("firework_shed", "Firework bosses", STRAD, PIGSTEP, MALL)),
            Moment.boss("tutorial", "The Tutorial", CREATOR, PRECIPICE, PIGSTEP), true),
            new World("sandbox", Moment.of("sandbox", "The Sandbox", Choice.of(CRESCENT_DUNES, ECHO_IN_THE_WIND, A_FAMILIAR_ROOM, BROMELIAD),
                    Choice.of(STAND_TALL, LEFT_TO_BLOOM, ONE_MORE_DAY, WENDING)),
                    bosses(Moment.boss("hourglass", "Egg Timer", FAR, STAL),
                            Moment.boss("toy_boat", "Skipper", MELLOHI, MALL),
                            Moment.boss("pyramid", "Sphinx", STAL, BLOCKS),
                            Moment.boss("high_noon", "Brain Freeze", RELIC, BLOCKS),
                            Moment.boss("toy_chest", "Jack", MUSIC_BOX, CAT),
                            Moment.boss("garbage_collection", "Sweeper", STRAD, CHIRP),
                            Moment.boss("pull_request", "Stacker", PIGSTEP, OTHERSIDE)),
                    Moment.boss("sandbox_finale", "Castle King", PRECIPICE, CREATOR), true),
            new World("cold_storage", Moment.of("cold_storage", "Cold Storage", Choice.of(INFINITE_AMETHYST, STAND_TALL, ONE_MORE_DAY, WENDING),
                    Choice.of(AERIE, ANCESTRY, LEFT_TO_BLOOM)),
                    bosses(Moment.boss("snow_globe", "Skater", PUZZLEBOX, MUSIC_BOX),
                            Moment.boss("ice_hotel", "Concierge", BLOCKS, CHIRP),
                            Moment.boss("lighthouse", "Mountain slide", MALL, STRAD),
                            Moment.boss("slippery_slope", "Slippery Slope", OTHERSIDE, CHIRP),
                            Moment.boss("gradient_descent", "Gradient Descent", PIGSTEP, OTHERSIDE),
                            Moment.boss("rink", "Goalkeeper", POKOPOKO, OTHERSIDE),
                            Moment.boss("thaw", "Boiler", FIREBUGS, SO_BELOW)),
                    Moment.boss("cold_storage_finale", "Thermostat", RUBEDO, LABYRINTHINE), true),
            new World("cache", Moment.of("cache", "The Cache", Choice.of(AXOLOTL, DRAGON_FISH, SHUNIJI, EBB, SHORES), Choice.of(AERIE, ANCESTRY, INFINITE_AMETHYST)),
                    bosses(Moment.boss("pump_house", "Siphon", LABYRINTHINE, MELLOHI),
                            Moment.boss("finders_keepers", "Magpie", SO_BELOW, CAT),
                            Moment.boss("sonar", "Angler", DEEPER, ELD_UNKNOWN),
                            Moment.boss("wreck", "Figurehead", STAL, RELIC)),
                    Moment.boss("cache_finale", "Collector", CHRYSOPOEIA, ELD_UNKNOWN), true),
            new World("fine_print", Moment.of("fine_print", "The Fine Print", Choice.of(YAKUSOKU, FLOATING_TREES, BEGINNING_2, MUTATION, LILYPAD, FIREFLIES),
                    Choice.of(A_FAMILIAR_ROOM, SHUNIJI, BROMELIAD), Choice.of(LEFT_TO_BLOOM, WENDING, AERIE)),
                    bosses(Moment.boss("paper_dragon", "Paper Dragon", RELIC, FIREBUGS),
                            Moment.boss("magic_lantern", "Tall Tale", MUSIC_BOX, STAL),
                            Moment.boss("page_turner", "Stapler", CHIRP, POKOPOKO)),
                    Moment.boss("fine_print_finale", "Ghostwriter", LABYRINTHINE, STRAD), true),
            // A piano somewhere: C418's oldest pieces, which no other world has.
            new World("frontier", Moment.of("frontier", "The Frontier", Choice.of(CLARK, DANNY, DRY_HANDS, MEMORIES, NIGHTLY), Choice.of(CRESCENT_DUNES, ECHO_IN_THE_WIND, BROMELIAD)),
                    bosses(Moment.boss("derby", "Odds-On", CHIRP, FAR, MALL),
                            Moment.boss("few_shot", "Barker", MUSIC_BOX, CAT),
                            Moment.boss("last_call", "Player Piano", OS_PIANO, BALLAD_OF_THE_CATS, CAT),
                            Moment.boss("short_fuse", "Stamp Mill", MELLOHI, DEAD_VOXEL, RELIC),
                            Moment.boss("heist", "Mail Hook", STAL, BLOCKS)),
                    Moment.boss("frontier_finale", "Express", BROKEN_CLOCKS, PRECIPICE, BELOW_AND_ABOVE, STRAD), true));

    /** Bosses that have no song of their own yet share these out by the name of their branch. */
    private static final List<Track> SPARE = List.of(WATCHER, FEATHERFALL, ELD_UNKNOWN);

    /**
     * The end of the game has a song for each part of the way, and whoever runs the part asks for it with {@link Conductor#cue}
     * (docs/FINALE.md). Home comes back wrong at first, and right at the end.
     */
    public static final String ROAD_VERSIONS = "road_versions", ROAD_FALLS = "road_falls", ROAD_DRIVE = "road_drive", ROAD_HOME = "road_home",
            LAST_TABLE = "last_table", LAST_MECHA = "last_mecha", LAST_TOWER = "last_tower";
    private static final Map<String, Moment> ENDING = bosses(Moment.boss(ROAD_VERSIONS, "Road: start", SWEDEN_WRONG, ANCESTRY), Moment.boss(ROAD_FALLS, "Road: it falls", LABYRINTHINE, OTHERSIDE),
            Moment.boss(ROAD_DRIVE, "Road: machines", PRECIPICE, STAL), Moment.boss(ROAD_HOME, "Road: the shore", SWEDEN, HOME),
            Moment.boss(LAST_TABLE, "Last: \"Claude\"", CAT_WRONG, MELLOHI), Moment.boss(LAST_MECHA, "Last: MechaGrok", BOUNCE, PIGSTEP, ELD_UNKNOWN),
            Moment.boss(LAST_TOWER, "Last: the tower", ENDLESS, TEARS, OTHERSIDE));

    public static @Nullable Moment ending(String id) {
        return ENDING.get(id);
    }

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
        List<Moment> out = new ArrayList<>(List.of(HUB, PLAYGROUND));
        for (World world : WORLDS) {
            out.add(world.calm());
            out.addAll(world.bosses().values());
            out.add(world.finale());
        }
        out.addAll(ENDING.values());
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
        return SPARE.get(Math.floorMod(place.hashCode(), SPARE.size()));
    }

    /** The music of this boss's fight wherever it is fought, or null if it has none of its own. For the playground, which has no run. */
    public static @Nullable Moment of(net.minecraft.resources.ResourceLocation boss, String name) {
        for (Wings.Wing wing : Wings.all()) {
            if (!boss.equals(wing.boss())) continue;
            for (World world : WORLDS) if (world.bosses().containsKey(wing.id())) return world.bosses().get(wing.id());
        }
        for (World world : WORLDS) if (world.finale().label().equals(name) || world.finale().label().equals("The " + name)) return world.finale();
        return null;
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
        // Whoever doesn't have a newer song's file gets the record of the one that stands in for it.
        if (track.extra() && ALL.containsKey(track.orElse())) add(out, had, ALL.get(track.orElse()), needs, of);
    }
}
