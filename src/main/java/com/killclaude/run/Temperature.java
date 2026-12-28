package com.killclaude.run;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * How hard a run is, picked before it starts: Claude's temperature (docs/LOOT.md, "Difficulty"). As in Risk of Rain 2 a level sets
 * how fast a run gets harder, and here also how hard enemies hit.
 *
 * <p>The choice for the next run belongs to the world ({@link #next}), so the start screen at the gate, the workshop's dial and the playground all set the
 * same one. A run keeps the one it began with.
 */
public enum Temperature {
    COOL("0.2", 0.5, 0.65, ChatFormatting.AQUA),
    WARM("0.7", 1, 1, ChatFormatting.GOLD),
    HOT("1.0", 1.5, 1.25, ChatFormatting.RED);

    /** As the dial says it. */
    public final String degrees;
    /** How fast finished branches and the clock count. */
    public final double pace;
    /** What an enemy's hit on a player is multiplied by, from the first minute on. */
    public final double hits;
    private final ChatFormatting colour;

    Temperature(String degrees, double pace, double hits, ChatFormatting colour) {
        this.degrees = degrees;
        this.pace = pace;
        this.hits = hits;
        this.colour = colour;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The normal one for anything unknown, such as a save from before there were levels. */
    public static Temperature byId(String id) {
        for (Temperature temperature : values()) if (temperature.id().equals(id)) return temperature;
        return WARM;
    }

    /** "Normal". */
    public Component displayName() {
        return Component.translatable("killclaude.temperature." + id());
    }

    /** What it does, in a sentence. */
    public Component describe() {
        return Component.translatable("killclaude.temperature." + id() + ".what");
    }

    /** "Temperature 0.7, Normal", in its colour. */
    public Component line() {
        return Component.translatable("killclaude.temperature", degrees, displayName()).withStyle(colour);
    }

    /** "0.7 Normal", in its colour. */
    public Component brief() {
        return Component.translatable("killclaude.temperature.button", degrees, displayName()).withStyle(colour);
    }

    public int colour() {
        return 0xFF000000 | java.util.Objects.requireNonNull(colour.getColor());
    }

    // ---- The choice for the next run -------------------------------------------------------------

    private static final String DATA_NAME = "killclaude_temperature";

    /** What the next run in this world starts with. Server thread. */
    public static Temperature next(MinecraftServer server) {
        return data(server).chosen;
    }

    /** A run that is on, or was left, keeps its own. */
    public static void choose(MinecraftServer server, Temperature temperature) {
        Choice data = data(server);
        if (data.chosen == temperature) return;
        data.chosen = temperature;
        data.setDirty();
    }

    private static Choice data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Choice::new, Choice::load), DATA_NAME);
    }

    private static final class Choice extends SavedData {
        Temperature chosen = WARM;

        static Choice load(CompoundTag tag, HolderLookup.Provider registries) {
            Choice choice = new Choice();
            choice.chosen = byId(tag.getString("Chosen"));
            return choice;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putString("Chosen", chosen.id());
            return tag;
        }
    }
}
