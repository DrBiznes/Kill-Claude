package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.items.Tokens;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteLoot;
import com.killclaude.run.RunManager;
import com.killclaude.world.locals.Folk;
import com.killclaude.world.locals.LocalEntity;
import com.killclaude.world.locals.Locals;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** The locals (docs/LOCALS.md): all the peoples on their board, then each finished world in a run: its shop, and everybody who lives there. */
final class LocalScripts {
    private LocalScripts() {}

    static void locals(Map<String, PlacedButton> buttons) {
        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("locals")).findFirst().orElseThrow();
        for (int folk = 0; folk < Folk.values().length; folk++) {
            BlockPos at = board.plot().at(3 + 7 * folk, 0, 0);
            view(folk == 0 ? 60 : 30, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 12, true);
            then(60, player -> check(nearest(player).talking(), "somebody on the board greets: \"" + nearest(player).says().getString() + "\""));
        }
        BlockPos all = board.plot().at(7 * Folk.values().length / 2, 2, -5);
        view(40, all.getX(), all.getY(), all.getZ(), 0, 18, true);
        press(buttons, "locals/hide", 50);
        view(1, all.getX(), all.getY(), all.getZ(), 0, 18, true);
        then(40, player -> check(on(player).stream().allMatch(l -> l.mood() == LocalEntity.Mood.HIDING), "they hide"));
        press(buttons, "locals/hide", 10);
        press(buttons, "locals/glad", 10);
        view(1, all.getX(), all.getY(), all.getZ(), 0, 18, true);
        then(50, player -> check(on(player).stream().allMatch(l -> l.mood() == LocalEntity.Mood.CHEERING), "they cheer"));
        // KC_SELFTEST_LOCALS=board looks at the board only: every world after it is a run of some minutes.
        if ("board".equals(System.getenv("KC_SELFTEST_LOCALS"))) return;
        // And =<a shop> looks at that one's world only, after the board.
        String only = System.getenv("KC_SELFTEST_LOCALS");
        if (only != null && buttons.containsKey("locals/" + only)) {
            world(buttons, only);
            return;
        }
        world(buttons, "garden_shed");
        world(buttons, "by_the_bucket");
        world(buttons, "lost_and_warm");
        world(buttons, "finest_findings");
        if (buttons.containsKey("locals/footnote")) world(buttons, "footnote");
        if (buttons.containsKey("locals/lint_trap")) world(buttons, "lint_trap");
    }

    private static void world(Map<String, PlacedButton> buttons, String shop) {
        press(buttons, "locals/" + shop, 5);
        // Until the layer stands: up to a minute and a half on a slow machine.
        for (int i = 0; i < 90; i++) then(0, player -> {
            if (player.level().dimension() != KcIds.RUN) PlaygroundSelfTest.STEPS.addFirst(new PlaygroundSelfTest.Step(20, p -> {}));
        });
        then(100, player -> {});
        for (int i = 0; i < 3; i++) {
            int shelf = i;
            then(5, player -> {
                Vec3 at = hub().site.world(Vec3.atBottomCenterOf(shelves().get(shelf).goods().pos()));
                Site.Local keeper = hub().site.locals.stream().filter(Site.Local::keeper).findFirst().orElseThrow();
                double yaw = Math.toRadians(keeper.yaw());
                player.teleportTo(player.serverLevel(), at.x - Math.sin(yaw) * 2.6, at.y - 1, at.z + Math.cos(yaw) * 2.6, Set.of(), 0, 0);
                look(player, at.add(0, 0.5, 0));
            });
            then(60, player -> {
                SiteLoot.Offer offer = shelves().get(shelf);
                int had = Tokens.balance(player);
                hub().use(player, hub().site.world(offer.goods().pos()));
                int paid = had - Tokens.balance(player);
                check(paid == (shelf == 0 ? offer.price() : 0), shop + " takes " + paid + " for " + offer.stack() + ", its price is " + offer.price());
                check(!nearest(player).says().getString().isEmpty(), "its keeper says \"" + nearest(player).says().getString() + "\"");
            });
        }
        // One after the other, as far as a run has them at once.
        for (int i = 0; i < 9; i++) {
            int who = i;
            then(30, player -> {
                List<Site.Local> locals = hub().site.locals.stream().filter(l -> !l.keeper()).toList();
                if (who >= locals.size()) return;
                Site.Local local = locals.get(who);
                Vec3 at = hub().site.world(Vec3.atBottomCenterOf(local.pos()));
                double yaw = Math.toRadians(local.yaw());
                player.teleportTo(player.serverLevel(), at.x - Math.sin(yaw) * 3, at.y + 0.2, at.z + Math.cos(yaw) * 3, Set.of(), 0, 0);
                look(player, at.add(0, 0.8, 0));
            });
            then(90, player -> {
                if (who >= hub().site.locals.size() - 1) return;
                LocalEntity local = nearest(player);
                check(local != null && local.distanceTo(player) < 16, "somebody stands there: " + (local == null ? "nobody" : local.who() + ", " + local.act() + " at " + local.position()));
                if (local == null) return;
                if (local.distanceTo(player) < 5) player.interactOn(local, InteractionHand.MAIN_HAND);
            });
        }
        then(40, player -> hub().loot().locals().all().forEach(LocalEntity::rejoice));
        then(40, player -> {
            var level = player.serverLevel();
            RunManager.quit();
            then(80, p -> {});
            then(5, p -> check(level.getEntities(Locals.LOCAL.get(), e -> true).isEmpty(), "nobody is left behind"));
        });
        then(200, player -> {});
    }

    private static LiveSite hub() {
        return RunManager.current().hub();
    }

    private static List<SiteLoot.Offer> shelves() {
        return hub().loot().offers().values().stream().filter(o -> o.goods().shelf() != null).toList();
    }

    private static List<? extends LocalEntity> on(ServerPlayer player) {
        return player.serverLevel().getEntities(Locals.LOCAL.get(), LocalEntity::isAlive);
    }

    private static LocalEntity nearest(ServerPlayer player) {
        return on(player).stream().min(java.util.Comparator.comparingDouble(l -> l.distanceToSqr(player))).orElse(null);
    }

    private static void check(boolean ok, String what) {
        KillClaude.LOGGER.info("[selftest] {} locals: {}", ok ? "ok" : "FAIL", what);
    }
}
