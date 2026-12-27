package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.STEPS;
import static com.killclaude.dev.PlaygroundSelfTest.Step;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.onboarding.Terraces;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.Playground;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The Play a run console, for {@link PlaygroundSelfTest}. */
final class RunScripts {
    private RunScripts() {}

    /** Starts a run from each button, picks another starting set, and leaves by the button on the entry pad. */
    static void runs(Map<String, PlacedButton> buttons) {
        view(60, 9.0, Playground.STAND_Y, -37.0, -90, 0, false);
        String[] seen = {null};
        for (String id : new String[] {"plateau", "campus", "terraces", "again", "start"}) {
            press(buttons, "run/" + id, 5);
            until("run/" + id, 1200, player -> player.level().dimension() == KcIds.RUN && RunManager.current() != null);
            then(60, player -> {
                String map = RunManager.current().hub().site.id;
                boolean right = switch (id) {
                    case "plateau" -> map.equals("plateau");
                    case "campus" -> map.equals("campus");
                    case "terraces" -> map.equals("terraces");
                    case "again" -> map.equals(seen[0]);
                    default -> true;
                };
                seen[0] = map;
                KillClaude.LOGGER.info("[selftest] {} run/{} opened {}", right ? "PASS" : "FAIL", id, map);
            });
            then(20, player -> interact(player, "set_" + StartingSet.REVOLVER.id()));
            then(5, player -> KillClaude.LOGGER.info("[selftest] {} run/{}: the revolver pedestal gives {}",
                    GunKit.isGun(player.getInventory().getItem(0)) ? "PASS" : "FAIL", id, player.getInventory().getItem(0)));
            if (id.equals("terraces")) drain();
            then(20, player -> interact(player, "leave"));
            then(20, player -> {
                KillClaude.LOGGER.info("[selftest] {} run/{}: one press of the way out ends nothing", RunManager.current() != null ? "PASS" : "FAIL", id);
                interact(player, "leave");
            });
            until("run/" + id + " leaving", 400, player -> Playground.isPlayground(player.level()) && !RunManager.busy());
            then(40, player -> {});
        }
    }

    /** The Terraces' lake empties for the finale and stays empty: no stream finds its way back in. */
    static void drain() {
        then(200, player -> {
            for (String stage : new String[] {"lake_drained", "island_gone", "walks_gone", "steps_gone"}) RunManager.current().hub().stage(stage);
        });
        then(5, player -> {
            Site site = RunManager.current().hub().site;
            int left = 0;
            for (BlockPos p : BlockPos.betweenClosed(-38, Terraces.BED + 1, -38, 37, Terraces.WATER, 37)) if (Math.hypot(p.getX() + 0.5, p.getZ() + 0.5) < 38 && !player.serverLevel().getFluidState(site.world(p)).isEmpty()) left++;
            KillClaude.LOGGER.info("[selftest] {} the drained lake holds {} blocks of water after ten seconds", left == 0 ? "PASS" : "FAIL", left);
        });
    }

    /** Stands at a button of the run's hub and uses it like a player. */
    static void interact(ServerPlayer player, String id) {
        Site site = RunManager.current().hub().site;
        Site.Interact target = site.interacts.stream().filter(i -> i.id().equals(id)).findFirst().orElseThrow();
        BlockPos at = site.world(target.pos());
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    /** Holds the script until something is so, and says when it never was. */
    static void until(String what, int ticks, Predicate<ServerPlayer> so) {
        int[] left = {ticks};
        STEPS.add(new Step(0, new Consumer<>() {
            @Override
            public void accept(ServerPlayer player) {
                if (so.test(player)) return;
                if (left[0]-- <= 0) KillClaude.LOGGER.error("[selftest] FAIL {}: gave up waiting", what);
                else STEPS.addFirst(new Step(0, this));
            }
        }));
    }
}
