package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.KeeperEntity;
import com.killclaude.follower.FollowerEntity;
import com.killclaude.follower.Sight;
import com.killclaude.follower.WalkingClaude;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.talk.Speaker;
import com.killclaude.talk.Talk;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Claude coming along into both layers from the board WALKING CLAUDE: to what is wrong there, over a gap, and up to a Keeper. For {@link PlaygroundSelfTest}. */
final class FollowerScript {
    private FollowerScript() {}

    static void along(Map<String, PlacedButton> buttons) {
        for (String button : new String[] {"along", "along_2"}) {
            then(0, player -> player.setGameMode(GameType.ADVENTURE));
            var front = buttons.get("host/" + button).buttonPos();
            PlaygroundSelfTest.view(60, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
            press(buttons, "host/" + button, 20);
            PlaygroundSelfTest.STEPS.add(new PlaygroundSelfTest.Step(20, player -> arrived(player, button, 150)));
            for (int i = 0; i < 3; i++) then(40, FollowerScript::lookAtHim);
            Sight[] sight = new Sight[1];
            then(5, player -> sight[0] = toSight(player));
            for (int i = 0; i < 6; i++) then(40, FollowerScript::lookAtHim);
            then(5, player -> check(sight[0] == null || he() != null && RunManager.current() != null && WalkingClaude.of(RunManager.current()).toString().contains(sight[0].id()), button + ": he looks at what is wrong: " + WalkingClaude.of(RunManager.current())));
            // A Keeper, as after the last fight.
            then(5, player -> {
                KeeperEntity keeper = EnemyEntities.KEEPER.get().create(player.serverLevel());
                Vec3 at = he().position();
                keeper.moveTo(at.x + 5, at.y, at.z);
                keeper.addTag(Site.RUN_TAG);
                player.serverLevel().addFreshEntity(keeper);
            });
            for (int i = 0; i < 8; i++) then(30, FollowerScript::lookAtHim);
            then(5, player -> {
                check(WalkingClaude.of(RunManager.current()).toString().contains("Keeper"), button + ": he talks with the Keeper: " + WalkingClaude.of(RunManager.current()));
                WalkingClaude.Spot spot = WalkingClaude.of(RunManager.current()).takeAway();
                check(spot != null && WalkingClaude.of(RunManager.current()) == null, button + ": taken away from " + spot);
                RunManager.leave();
            });
            then(60, player -> {});
            then(20, Playground::enter);
        }
    }

    /** The first arrival in The Terraces from the button **First time here**: Porch comes over, they talk, and she goes home. */
    static void welcome(Map<String, PlacedButton> buttons) {
        then(0, player -> player.setGameMode(GameType.ADVENTURE));
        var front = buttons.get("host/first").buttonPos();
        PlaygroundSelfTest.view(60, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, "host/first", 20);
        PlaygroundSelfTest.STEPS.add(new PlaygroundSelfTest.Step(20, player -> arrived(player, "first", 150)));
        boolean[] spoke = new boolean[1];
        com.killclaude.world.locals.LocalEntity[] porch = new com.killclaude.world.locals.LocalEntity[1];
        for (int i = 0; i < 40; i++) then(20, player -> {
            var talking = player.level().getEntitiesOfClass(com.killclaude.world.locals.LocalEntity.class, player.getBoundingBox().inflate(12), l -> l.who().endsWith(".greeter"));
            if (!talking.isEmpty()) porch[0] = talking.getFirst();
            spoke[0] |= porch[0] != null && porch[0].talking();
            if (porch[0] != null && he() != null) look(player, porch[0].position().add(he().position()).scale(0.5).add(0, 1.2, 0));
        });
        then(5, player -> {
            check(spoke[0], "first: Porch came over and spoke");
            check(!com.killclaude.world.hub.opening.Opening.running(player), "first: the talk is over");
        });
        for (int i = 0; i < 6; i++) then(40, FollowerScript::lookAtHim);
        then(5, player -> {
            check(porch[0] != null && porch[0].distanceTo(player) > 6, "first: Porch went home, " + (porch[0] == null ? "nobody" : (int) porch[0].distanceTo(player) + " blocks off"));
            RunManager.leave();
        });
        then(60, player -> {});
        then(20, Playground::enter);
    }

    /** The Sandbox bell is beyond speech range. Use the real preview button and watch from where it puts us. */
    static void keeperPreview(Map<String, PlacedButton> buttons) {
        String button = "host/keeper_sandbox_b";
        var front = buttons.get(button).buttonPos();
        PlaygroundSelfTest.view(40, front.getX() + 0.5, Playground.STAND_Y, front.getZ() - 4.5, 0, -10, false);
        press(buttons, button, 10);
        then(4, new Preview()::watch);
    }

    private static final class Preview {
        private int line = 1, tries = 900, seenAt, readBy;
        private Run run;

        void watch(ServerPlayer player) {
            if (run == null) run = RunManager.current();
            if (run != null && RunManager.current() != run) {
                check(line == 6 && run.ticks() >= readBy, "Sandbox B: watched " + (line - 1) + " of 5 lines through the win");
                return;
            }
            if (--tries == 0) {
                check(false, "Sandbox B: timed out after " + (line - 1) + " lines");
                return;
            }
            PlaygroundSelfTest.STEPS.addFirst(new PlaygroundSelfTest.Step(4, this::watch));
            if (run == null || line > 5) return;
            KeeperEntity keeper = run.guide();
            FollowerEntity claude = he();
            if (keeper == null || claude == null) return;
            boolean his = line % 2 == 1;
            Speaker speaker = his ? claude : keeper;
            String key = "killclaude.follower.keeper.sandbox.b." + line + (his ? ".claude" : ".keeper");
            Component expected = Component.translatable(key);
            if (!speaker.says().equals(expected)) return;
            if (seenAt == 0) {
                seenAt = run.ticks();
                look(player, keeper.position().add(claude.position()).scale(0.5).add(0, 1.8, 0));
            }
            if (run.ticks() - seenAt < 40) return;
            check(player.distanceTo(keeper) < 20 && player.distanceTo(claude) < 20, key + " in speech range");
            PlaygroundSelfTest.shotName = "keeper_sandbox_b_" + line;
            // Polling every five ticks can see the start up to four ticks late.
            readBy = seenAt + Talk.takes(expected) - 5;
            seenAt = 0;
            line++;
        }
    }

    private static void arrived(ServerPlayer player, String button, int tries) {
        if (he() != null) check(true, button + ": he is there");
        else if (tries == 0) check(false, button + ": he never came along");
        else PlaygroundSelfTest.STEPS.addFirst(new PlaygroundSelfTest.Step(20, p -> arrived(p, button, tries - 1)));
    }

    /** Straight to something wrong, over whatever is in between: he has to be there too. */
    private static Sight toSight(ServerPlayer player) {
        Run run = RunManager.current();
        LiveSite live = run.hub();
        List<Sight> all = Sight.in(live.site);
        check(!all.isEmpty(), live.site.id + " has " + all.size() + " things wrong with it");
        if (all.isEmpty()) return null;
        Vec3 at = live.site.world(all.getFirst().at());
        for (int turn = 0; turn < 8; turn++) {
            Vec3 spot = at.add(Math.sin(turn * Math.PI / 4) * 5, 0.05, Math.cos(turn * Math.PI / 4) * 5);
            if (!player.level().noCollision(player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(spot)) || player.level().noCollision(player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(spot).move(0, -0.6, 0))) continue;
            player.teleportTo(player.serverLevel(), spot.x, spot.y, spot.z, Set.of(), 0, 0);
            look(player, at.add(0, 1, 0));
            return all.getFirst();
        }
        check(false, "nowhere to stand at " + all.getFirst());
        return null;
    }

    private static FollowerEntity he() {
        Run run = RunManager.current();
        WalkingClaude claude = run == null ? null : WalkingClaude.of(run);
        return claude == null ? null : claude.body();
    }

    private static void lookAtHim(ServerPlayer player) {
        if (he() != null) look(player, he().position().add(0, 1.3, 0));
    }

    private static void check(boolean ok, String what) {
        PlaygroundSelfTest.check("follower", ok, what);
    }
}
