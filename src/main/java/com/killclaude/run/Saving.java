package com.killclaude.run;

import com.killclaude.combat.loot.RerollShrine;
import com.killclaude.run.save.RunSave;
import com.killclaude.run.save.SaveFile;
import com.killclaude.run.save.SavePart;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps one run's save up to date while it is played (docs/dev/SAVING.md). It only writes in a quiet main area, so whatever is in the
 * file is a moment one can come back to. Server thread only.
 */
final class Saving {
    /** What happened is written within a second. What only the packs know, like a shot fired, within ten. */
    private static final int LOOK = 20, ANYWAY = 200;

    private final Run run;
    /** Null for a run that is not worth keeping: practice, and the playground's shortcuts. */
    private final @Nullable SaveFile file;
    private final @Nullable RunSave from;
    private final HolderLookup.Provider registries;
    private final List<SavePart> parts = new ArrayList<>();
    /** Nothing yet, so a new run is written as soon as it stands: its first fight may be the last thing that happens. */
    private int written = -1, writtenAt;

    Saving(Run run, @Nullable SaveFile file, @Nullable RunSave from, HolderLookup.Provider registries) {
        this.run = run;
        this.file = file;
        this.from = from;
        this.registries = registries;
    }

    /** From now on this is in every save, and it gets back what it had in the one the run came from. */
    void keep(SavePart part) {
        if (parts.stream().anyMatch(p -> p.id().equals(part.id()))) throw new IllegalArgumentException("Two parts of a save are called " + part.id());
        parts.add(part);
        if (from != null) from.restore(List.of(part), registries);
    }

    List<String> parts() {
        return parts.stream().map(SavePart::id).toList();
    }

    boolean keeps() {
        return file != null;
    }

    void tick() {
        if (file == null || run.ticks() % LOOK != 0) return;
        if (run.changes() != written || run.ticks() - writtenAt >= ANYWAY) now();
    }

    /** Writes if this is a moment to come back to. Otherwise the last one stays. */
    boolean now() {
        if (file == null || !run.quietNow() || RerollShrine.busy()) return false;
        written = run.changes();
        writtenAt = run.ticks();
        file.write(new RunSave(version(), run.choices(), RunSave.collect(parts, registries), run.packs()));
        return true;
    }

    /** The run as it will be at the start of its next layer. */
    RunSave next() {
        return new RunSave(version(), run.choices().next(), RunSave.carry(parts, registries), run.packsForNext());
    }

    /** From here on whoever comes back is in the next layer. */
    void writeNext() {
        if (file != null) file.write(next());
    }

    private static String version() {
        return ModList.get().getModContainerById(com.killclaude.KillClaude.MODID).map(m -> m.getModInfo().getVersion().toString()).orElse("");
    }

    boolean exists() {
        return file != null && file.exists();
    }

    /** The run is over for good. */
    void delete() {
        if (file != null) file.delete();
    }
}
