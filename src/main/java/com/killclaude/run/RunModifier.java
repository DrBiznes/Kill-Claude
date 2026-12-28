package com.killclaude.run;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * A rule that changes a whole run, switched on before it starts (docs/MODIFIERS.md): what Risk of Rain 2 calls an artifact. Not an
 * enemy's modifier, which is {@code enemy.mod.Modifier}.
 *
 * <p>A new one is a line here, three lines of text ({@code killclaude.run_modifier.<id>}, {@code .what} and {@code .short}), a picture
 * ({@code textures/gui/run_modifier/<id>.png}), and {@code run.has(...)} wherever it changes something. The start screen, the
 * pause screen, the chat and the save take it from this list.
 *
 * <p>Like the {@link Temperature}, the choice for the next run belongs to the world ({@link #next}), and a run keeps what it began with.
 */
public enum RunModifier {
    /** A chest opens once, for one player (MODIFIERS §3). */
    GREED(0xFFFFC21E);

    /** Of its name, and of the edge round it when it is on. */
    public final int colour;

    RunModifier(int colour) {
        this.colour = colour;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Null for one this build doesn't know, such as in a save from a later one. */
    public static @Nullable RunModifier byId(String id) {
        for (RunModifier modifier : values()) if (modifier.id().equals(id)) return modifier;
        return null;
    }

    public Component displayName() {
        return Component.translatable("killclaude.run_modifier." + id());
    }

    /** What it does, in a sentence or two. */
    public Component describe() {
        return Component.translatable("killclaude.run_modifier." + id() + ".what");
    }

    /** The same in a few words, for where there is little room. */
    public Component brief() {
        return Component.translatable("killclaude.run_modifier." + id() + ".short");
    }

    /** "Modifier: Greed", the name in its colour. */
    public Component line() {
        return Component.translatable("killclaude.run_modifier.on", displayName().copy().withColor(colour & 0xFFFFFF));
    }

    /**
     * Whether it can be switched on in this world. All of them, until they are earned on layer 4 (MODIFIERS §5): that is the one place
     * to ask.
     */
    public boolean unlocked(MinecraftServer server) {
        return true;
    }

    // ---- Lists of them ---------------------------------------------------------------------------

    public static List<String> ids(Collection<RunModifier> modifiers) {
        return modifiers.stream().sorted().map(RunModifier::id).toList();
    }

    /** What this build knows of them, in the order of this list. */
    public static Set<RunModifier> byIds(Collection<String> ids) {
        Set<RunModifier> out = EnumSet.noneOf(RunModifier.class);
        for (String id : ids) {
            RunModifier modifier = byId(id);
            if (modifier != null) out.add(modifier);
        }
        return out;
    }

    static ListTag write(Collection<RunModifier> modifiers) {
        ListTag list = new ListTag();
        ids(modifiers).forEach(id -> list.add(StringTag.valueOf(id)));
        return list;
    }

    static Set<RunModifier> read(CompoundTag tag, String key) {
        return byIds(tag.getList(key, Tag.TAG_STRING).stream().map(Tag::getAsString).toList());
    }

    // ---- The choice for the next run -------------------------------------------------------------

    private static final String DATA_NAME = "killclaude_run_modifiers";

    /** What the next run in this world starts with. Server thread. */
    public static Set<RunModifier> next(MinecraftServer server) {
        Choice data = data(server);
        // One that was taken away again since it was chosen.
        if (data.chosen.removeIf(modifier -> !modifier.unlocked(server))) data.setDirty();
        return Collections.unmodifiableSet(data.chosen);
    }

    /** A run that is on, or was left, keeps its own. @return false if it can't be switched on here */
    public static boolean choose(MinecraftServer server, RunModifier modifier, boolean on) {
        if (on && !modifier.unlocked(server)) return false;
        Choice data = data(server);
        if (on ? data.chosen.add(modifier) : data.chosen.remove(modifier)) data.setDirty();
        return true;
    }

    /** On if it was off, and off if it was on. @return whether it is on now */
    public static boolean toggle(MinecraftServer server, RunModifier modifier) {
        choose(server, modifier, !next(server).contains(modifier));
        return next(server).contains(modifier);
    }

    private static Choice data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Choice::new, Choice::load), DATA_NAME);
    }

    private static final class Choice extends SavedData {
        final Set<RunModifier> chosen = EnumSet.noneOf(RunModifier.class);

        static Choice load(CompoundTag tag, HolderLookup.Provider registries) {
            Choice choice = new Choice();
            choice.chosen.addAll(read(tag, "Chosen"));
            return choice;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.put("Chosen", write(chosen));
            return tag;
        }
    }
}
