package com.killclaude.run;

import com.killclaude.rooms.level.Site;
import com.killclaude.run.save.SaveFile;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * A run for a game test: one level without its branches, in whatever world the test has, because the test server doesn't load the one
 * runs are played in. {@link RunManager} knows nothing of it, so the test ticks its levels and ends it.
 */
public final class TestRun {
    public final Run run;
    private final SaveFile file;
    private final Site site;

    private TestRun(ServerLevel level, Site site, RunChoices choices, SaveFile file, boolean again) {
        this.site = site;
        this.file = file;
        run = new Run(level, choices, site, Map.of(), file, again ? file.read() : null);
    }

    /** @param layer whose map the site is. @param dealt the branch behind each of its doors, whose levels are not there */
    public static TestRun begin(ServerLevel level, String layer, Site site, Map<String, String> dealt, Path save) {
        return new TestRun(level, site, RunChoices.start(List.of(layer), 4711).onMap(site.id).deal(dealt), new SaveFile(save), false);
    }

    /** Through several layers, in the first of them. */
    public static TestRun begin(ServerLevel level, List<String> route, Site site, Path save) {
        return new TestRun(level, site, RunChoices.start(route, 4711).onMap(site.id), new SaveFile(save), false);
    }

    /** All of a tick of the run. @return whether it is over, or can go on to the next layer */
    public boolean tick() {
        return run.tick();
    }

    /** Saved, left, and opened again. */
    public TestRun again() {
        if (!run.saveNow()) throw new IllegalStateException("This is no moment to save");
        file.flush();
        run.end();
        return new TestRun(run.level(), site, run.choices(), file, true);
    }

    public boolean join(ServerPlayer player) {
        return run.join(player, List.of());
    }

    public void leave(ServerPlayer player) {
        run.leave(player);
    }

    /** The party carries this wool from now on. */
    public void hold(String wing) {
        run.hold(wing);
    }

    public void end() {
        run.end();
        file.close();
    }
}
