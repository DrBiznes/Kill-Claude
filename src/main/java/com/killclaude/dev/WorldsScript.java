package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.*;
import static com.killclaude.dev.RunScripts.until;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.layout.Layer;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The boards of the worlds, for {@link PlaygroundSelfTest}: does every branch and boss button lead there, and back to the board? */
final class WorldsScript {
    private WorldsScript() {}

    static void world(Map<String, PlacedButton> buttons, Layer layer) {
        layer.branches().forEach(wing -> {
            branch(buttons, layer.id() + "_branches/" + wing.id(), wing.id());
            branch(buttons, layer.id() + "_branches/" + wing.id() + "_boss", wing.id());
        });
        layer.finals().forEach(boss -> branch(buttons, layer.id() + "/final_" + boss.id(), null));
    }

    /** The way on from a world whose last boss is beaten: nobody does anything, and the next one is where they end up. */
    static void on(Map<String, PlacedButton> buttons, Layer layer) {
        String start = layer.id() + "/on_";
        buttons.keySet().stream().filter(key -> key.startsWith(start)).sorted().forEach(key -> {
            String next = key.substring(start.length());
            BlockPos board = buttons.get(key).buttonPos();
            view(30, board.getX() + 0.5, Playground.STAND_Y, board.getZ() - 2.5, 0, -10, false);
            press(buttons, key, 5);
            until(key, 6000, p -> RunManager.current() != null && RunManager.current().hub().site.id.equals(next) && RunManager.current().siteOf(p) != null);
            then(60, p -> check(key, p.isAlive() && p.level().dimension() == KcIds.RUN, "in " + RunManager.current().hub().site.id + " at " + p.position()));
            then(5, p -> RunManager.quit());
            until(key + " leaving", 600, p -> Playground.isPlayground(p.level()) && !RunManager.busy());
        });
    }

    /** @param wing where the button should lead, or null for the main area */
    private static void branch(Map<String, PlacedButton> buttons, String key, String wing) {
        BlockPos board = buttons.get(key).buttonPos();
        view(30, board.getX() + 0.5, Playground.STAND_Y, board.getZ() - 2.5, 0, -10, false);
        press(buttons, key, 5);
        until(key, 2400, p -> p.level().dimension() == KcIds.RUN && RunManager.current() != null);
        then(60, p -> {
            Run run = RunManager.current();
            LiveSite site = run.siteOf(p);
            boolean building = wing != null && com.killclaude.layout.Wings.get(wing).building();
            boolean there = site != null && site.site.id.equals(wing == null || building ? run.hub().site.id : wing);
            // The main area's way in is where somebody ends up whom nobody took further.
            double fromIn = site == null ? 0 : p.position().distanceTo(run.hub().site.world(run.hub().site.arrivals.get("in").pos()));
            List<BossEntity> bosses = p.serverLevel().getEntitiesOfClass(BossEntity.class, new AABB(p.blockPosition()).inflate(80));
            check(key, there && fromIn > 20 && p.isAlive(), "in " + (site == null ? "nothing" : site.site.id) + ", " + (int) fromIn + " from the way in, "
                    + (int) p.getHealth() + " health, bosses near: " + bosses.stream().map(b -> b.getType().toShortString()).toList());
        });
        then(5, p -> RunManager.quit());
        until(key + " leaving", 600, p -> Playground.isPlayground(p.level()) && !RunManager.busy());
        then(10, p -> check(key + " leads back to its board", p.position().distanceTo(Vec3.atBottomCenterOf(board)) < 8, "at " + p.position()));
    }
}
