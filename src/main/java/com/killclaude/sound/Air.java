package com.killclaude.sound;

import java.util.List;
import java.util.Locale;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * What a place sounds like when nothing happens (docs/SOUND.md §4a): one quiet loop, and now and then something from somewhere. Its
 * names are in {@code sounds.json}. Which one it is follows from the biome a level gives its chunks.
 */
public enum Air {
    TERRACES("Terraces", true, new Loop("air.wind", 0.10f, 1), new Now("air.birds", 90, 260, 0.35f, 1.15f, 1.6f, 18), new Now("air.gust", 500, 1100, 0.7f, 0.9f, 1.1f, 0)),
    /** Dry and wide, and a toy creaks somewhere. */
    SANDBOX("Sandbox", true, new Loop("air.wind", 0.16f, 0.8f), new Now("air.gust", 260, 600, 1, 0.8f, 1, 0), new Now("air.creak", 900, 1800, 0.18f, 1.3f, 1.6f, 24)),
    /** The loudest wind of all, and the ship in the ice. */
    COLD_STORAGE("Cold Storage", true, new Loop("air.wind", 0.22f, 0.65f), new Now("air.gust", 160, 420, 1, 0.65f, 0.9f, 0), new Now("air.ice", 500, 1200, 1, 0.8f, 1.1f, 0),
            new Now("air.creak", 700, 1500, 0.25f, 0.6f, 0.75f, 30)),
    /** Under the sea, in the parked deep ({@code rooms/content/parked/kraken}): it drips, and something big is far away. */
    DEEP("The deep", false, new Loop("air.deep", 0.8f, 0.9f), new Now("air.drip", 40, 160, 0.5f, 0.8f, 1.2f, 14), new Now("air.bubbles", 200, 500, 0.8f, 0.9f, 1.1f, 0),
            new Now("air.whale", 1200, 2600, 0.7f, 0.8f, 1, 0)),
    /** Paper and birch: hardly any wind, a page turns somewhere, a small bell. */
    FINE_PRINT("The Fine Print", true, new Loop("air.wind", 0.07f, 1.15f), new Now("air.pages", 160, 420, 0.5f, 0.8f, 1.2f, 12), new Now("air.birds", 240, 600, 0.25f, 1.3f, 1.7f, 22),
            new Now("air.chimes", 900, 1900, 0.35f, 0.6f, 0.9f, 20)),
    /** The last reel of a western: wind over the mesa, a sign that creaks, and a piano somewhere, a note or two at a time. */
    FRONTIER("The Frontier", true, new Loop("air.wind", 0.19f, 0.72f), new Now("air.gust", 200, 520, 1, 0.7f, 0.95f, 0), new Now("air.creak", 600, 1300, 0.22f, 0.9f, 1.2f, 22),
            new Now("air.piano", 500, 1200, 0.3f, 0.5f, 1.0f, 40)),
    ROAD("The road home", false, new Loop("air.hollow", 0.8f, 0.8f), new Now("air.gust", 300, 700, 1, 0.7f, 0.9f, 0), new Now("air.creak", 400, 900, 0.3f, 0.5f, 0.7f, 26)),
    /** Anything that hangs in the open without a biome of its own, such as the piece of town. Rooms have no sky, so there it is silent. */
    HEIGHT("Up high", true, new Loop("air.wind", 0.16f, 0.75f), new Now("air.gust", 260, 600, 1, 0.75f, 0.95f, 0)),
    HUB("The hub", true, new Loop("air.wind", 0.06f, 1.05f), new Now("air.birds", 70, 220, 0.4f, 1.2f, 1.7f, 16)),
    HUB_BEFORE("Hub, before", true, new Loop("air.hollow", 0.6f, 0.9f), new Now("air.gust", 240, 600, 1, 0.75f, 0.95f, 0));

    /** @param volume of the loop at its loudest */
    public record Loop(String sound, float volume, float pitch) {}

    /** Every {@code from} to {@code to} ticks. @param far how many blocks away, 0 for everywhere at once */
    public record Now(String sound, int from, int to, float volume, float low, float high, int far) {}

    /** For the playground's sign. */
    public final String label;
    /** Needs the sky: indoors there is only a little of it. */
    public final boolean sky;
    public final Loop loop;
    public final List<Now> nows;

    Air(String label, boolean sky, Loop loop, Now... nows) {
        this.label = label;
        this.sky = sky;
        this.loop = loop;
        this.nows = List.of(nows);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static @Nullable Air of(Level level, String biome) {
        return switch (level.dimension().location().getPath()) {
            case "homestead" -> HUB;
            case "homestead_before" -> HUB_BEFORE;
            case "run" -> switch (biome) {
                case "terraces" -> TERRACES;
                case "desert" -> SANDBOX;
                case "ice_spikes" -> COLD_STORAGE;
                case "warm_ocean" -> DEEP;
                case "windswept_hills" -> ROAD;
                case "birch_forest" -> FINE_PRINT;
                case "badlands" -> FRONTIER;
                default -> HEIGHT;
            };
            default -> null;
        };
    }
}
