package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.unlock.Deed;
import com.killclaude.meta.unlock.Unlocked;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.world.Home;
import com.killclaude.world.hub.keepsakes.Bestiary;
import com.killclaude.world.hub.keepsakes.RunLog;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** For the robot that plays runs: does the hub show a run that was won across all its layers (docs/HUB.md §4c)? */
record WholeRunCheck(UUID id, Worlds worlds, Bestiary met, RunLog log, Unlocked deeds) {
    /** The page is written at the win. The clock goes on until everybody is home. */
    private static final int CHEERS = 20;

    static WholeRunCheck of(ServerPlayer player) {
        return new WholeRunCheck(player.getUUID(), Profiles.get(player, Worlds.PART), Profiles.get(player, Bestiary.PART), Profiles.get(player, RunLog.PART), Profiles.get(player, Unlocked.PART));
    }

    /**
     * @param won  every layer of that run, in order, without the stages of the ending
     * @param last where it was won: the last layer, or the last stage of the ending
     * @return what is wrong
     */
    List<String> after(MinecraftServer server, List<Run> won, Run last) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) return List.of("somebody is gone whose hub was to be checked");
        WholeRunCheck now = of(player);
        List<String> wrong = new ArrayList<>();
        RunLog.Entry page = now.log.entries().isEmpty() ? null : now.log.entries().getFirst();
        KillClaude.LOGGER.info("[runtest] the log's newest page is {}", page);
        if (now.log.total() != log.total() + 1) wrong.add("one run wrote " + (now.log.total() - log.total()) + " pages into the log");
        if (page == null || page.end() != RunLog.End.WON || page.layer() != won.size() || !page.world().equals(last.world().id()) || last.ticks() / 20 - page.seconds() > CHEERS || page.seconds() > last.ticks() / 20 || page.kills() == 0)
            wrong.add("a run won after " + won.size() + " layers and " + last.ticks() / 20 + " s is in the log as " + page);
        for (Deed deed : List.of(Deed.RUNS, Deed.WINS)) {
            int more = now.deeds.count(deed.id()) - deeds.count(deed.id());
            if (more != 1) wrong.add("one won run counts as " + more + " " + deed.id());
        }
        // The same world can come twice in a tryout.
        for (Run layer : won) {
            String world = layer.world().id(), boss = layer.finalBoss().entity().getPath();
            int beaten = now.worlds.get(world).beaten() - worlds.get(world).beaten(), times = (int) won.stream().filter(l -> l.world().id().equals(world)).count();
            int visits = now.worlds.get(world).visits() - worlds.get(world).visits();
            if (visits < 1 || visits > times) wrong.add(world + " was crossed " + times + " times and counts " + visits + " visits");
            if (beaten != times) wrong.add(world + " was won " + times + " times and counts " + beaten);
            int freed = now.met.beaten(boss) - met.beaten(boss), fought = (int) won.stream().filter(l -> l.finalBoss().entity().getPath().equals(boss)).count();
            if (freed != fought) wrong.add(boss + " was beaten " + fought + " times and counts " + freed);
            if (!Profiles.get(player, Branches.PART).finished().containsAll(layer.dealt().values().stream().filter(layer::isDone).toList())) wrong.add("the monument lacks a branch of " + world);
        }
        for (Layer stage : Layers.ENDING) if (now.worlds.hasVisited(stage.id())) wrong.add(stage.id() + " counts as a world");
        List<String> bosses = won.stream().map(layer -> layer.finalBoss().id()).toList();
        if (!last.beaten().equals(bosses)) wrong.add("the run beat " + bosses + " and remembers " + last.beaten());
        // The playground is no save of the game, so it can't keep that. The hub's robot wins in a real one.
        if (Home.isHome(server) && !Home.claudeSaved(server)) wrong.add("Claude is not saved");
        if (RunManager.left(server) != null) wrong.add("a finished run can be gone on with");
        return wrong;
    }
}
