package com.killclaude.world.hub.keepsakes;

import com.killclaude.enemy.Enemy;
import com.killclaude.layout.Layers;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.unlock.Deed;
import com.killclaude.world.hub.keepsakes.RunLog.End;
import com.killclaude.world.hub.keepsakes.RunLog.Entry;
import com.killclaude.world.miniature.MiniWorld;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/** Made-up players for the playground and the robot, on the copy a profile is there. */
public final class Examples {
    private Examples() {}

    /** Has seen it all. */
    public static void fill(ServerPlayer player) {
        Profiles.clearCopy(player);
        UUID id = player.getUUID();
        int n = 0;
        for (Enemy<?> enemy : Keepsakes.exhibits()) Bestiary.beat(id, enemy.id().getPath(), 3 + 17 * n++ % 90);
        for (Enemy<?> boss : Keepsakes.bosses()) Bestiary.beat(id, boss.id().getPath(), 1 + n++ % 4);
        for (Trophies.Trophy trophy : Trophies.ALL) trophy.deed().done(id, trophy.times());
        Layers.ALL.forEach(layer -> {
            Worlds.visit(id, layer.id(), UUID.randomUUID());
            Worlds.played(id, layer.id(), 20_000);
            Worlds.beaten(id, layer.id());
            // Every second branch, and a Guardian that won twice first, for the Keepers to talk about.
            for (int i = 0; i < layer.branches().size(); i += 2) com.killclaude.meta.Branches.finish(id, layer.branches().get(i).id());
        });
        runs(id, 21);
        Layers.ALL.get(2).finals().stream().findFirst().ifPresent(boss -> {
            for (int i = 0; i < 2; i++) RunLog.write(id, new Entry(Layers.ALL.get(2).id(), 3, End.LOST, 1500, 140, 2, boss.id(), 2, System.currentTimeMillis()));
        });
    }

    /** A few runs in: some of everything, and most of it still free. */
    public static void some(ServerPlayer player) {
        Profiles.clearCopy(player);
        UUID id = player.getUUID();
        List<Enemy<?>> met = Keepsakes.exhibits();
        for (int i = 0; i < Math.min(6, met.size()); i++) Bestiary.beat(id, met.get(i).id().getPath(), i * 9);
        Keepsakes.bosses().stream().limit(2).forEach(boss -> Bestiary.beat(id, boss.id().getPath(), 1));
        Deed.RUNS.done(id, 4);
        Deed.DOWNS.done(id, 6);
        Deed.BRANCHES.done(id, 3);
        Deed.BOSSES.done(id, 2);
        Deed.WINS.done(id, 1);
        Deed.AIR_KILLS.done(id, 31);
        String world = Layers.ROUTE.getFirst().getFirst();
        Worlds.visit(id, world, UUID.randomUUID());
        Worlds.played(id, world, 5400);
        Worlds.beaten(id, world);
        Layers.find(world).branches().stream().limit(2).forEach(branch -> com.killclaude.meta.Branches.finish(id, branch.id()));
        runs(id, 4);
    }

    private static void runs(UUID id, int many) {
        String[] by = {"cursor", "", "legacy", "pop_up", "fall"};
        long now = System.currentTimeMillis();
        for (int i = many - 1; i >= 0; i--) {
            End end = i % 4 == 1 ? End.WON : i % 7 == 6 ? End.LEFT : End.LOST;
            RunLog.write(id, new Entry(MiniWorld.ALL.get(i % MiniWorld.ALL.size()).id(), MiniWorld.ALL.get(i % MiniWorld.ALL.size()).layer(), end, 900 + 137 * i, 60 + 11 * i, end == End.WON ? 0 : 1 + i % 3, end == End.LOST ? by[i % by.length] : "", 1 + i % 3, now - i * 86_400_000L));
        }
    }
}
