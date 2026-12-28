package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KcIds;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.Yards;
import com.killclaude.playground.lab.EnemyLab;
import com.killclaude.playground.lab.TargetRange;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;

/** The weapon range, the enemy lab, and the small enemies posed and fighting, for {@link PlaygroundSelfTest}. */
final class LabScripts {
    private LabScripts() {}

    /** Shoots at each arrangement of targets, and checks that they measure and survive it. */
    static void range(Map<String, PlacedButton> buttons) {
        // A button only works where the world is awake, and not again while it is still in.
        view(40, Yards.LINE_X - 1.0, Playground.STAND_Y, Yards.LANE_Z, -90, 0, false);
        press(buttons, "player/clear_inv", 5);
        press(buttons, "guns/token_stream", 5);
        press(buttons, "targets/kind", 5);
        for (String setup : new String[] {"moving", "crowd", "row"}) {
            press(buttons, "targets/" + setup, 5);
            then(50, ArtificeBridge::reloadForTest);
            view(25, Yards.LINE_X - 1.0, Playground.STAND_Y, Yards.LANE_Z, -90, 0, false);
            for (int i = 0; i < 15; i++) {
                then(2, player -> {
                    player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, player.getBoundingBox().inflate(60), TargetRange::isTarget).stream()
                            .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player))).ifPresent(e -> look(player, e.getBoundingBox().getCenter()));
                    ArtificeBridge.fireForTest(player, player.getLookAngle());
                });
            }
            then(80, player -> {
                var targets = player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, player.getBoundingBox().inflate(60), TargetRange::isTarget);
                long hit = targets.stream().filter(net.minecraft.world.entity.LivingEntity::hasCustomName).count();
                boolean whole = targets.stream().allMatch(e -> e.isAlive() && e.getHealth() == e.getMaxHealth());
                check("range " + setup, hit > 0 && whole, hit + " of " + targets.size() + " targets show damage, all whole: " + whole);
            });
        }
        press(buttons, "targets/kind", 20);
        press(buttons, "fight/clear", 5);
        then(1, player -> check("range: clearing enemies leaves the targets", player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                player.getBoundingBox().inflate(60), TargetRange::isTarget).size() == Yards.distances().length, ""));
        press(buttons, "targets/remove", 5);
    }

    /** The switches of the enemy lab: a crowd, frozen and elite, and a fight that ends with a report. */
    static void lab(Map<String, PlacedButton> buttons) {
        java.util.function.ToLongFunction<ServerPlayer> enemies = player -> java.util.stream.StreamSupport.stream(player.serverLevel().getAllEntities().spliterator(), false)
                .filter(e -> e instanceof KcEnemy && !com.killclaude.playground.PlaygroundEntities.isFixture(e) && ((net.minecraft.world.entity.LivingEntity) e).isAlive()).count();
        press(buttons, "fight/clear", 5);
        press(buttons, "fight/safe", 5);
        for (int i = 0; i < 3; i++) press(buttons, "fight/group", 30);
        press(buttons, "fight/elite", 5);
        press(buttons, "fight/freeze", 5);
        view(20, 0.5, Playground.STAND_Y, -22.5, 0, 0, false);
        press(buttons, "enemies/cursor", 40);
        then(20, player -> check("lab: 3 + 10 Tokens", enemies.applyAsLong(player) == 13, enemies.applyAsLong(player) + " enemies, " + EnemyLab.groupLabel()));
        press(buttons, "fight/freeze", 60);
        then(80, player -> com.google.common.collect.Lists.newArrayList(player.serverLevel().getAllEntities()).forEach(e -> {
            if (e instanceof KcEnemy && !com.killclaude.playground.PlaygroundEntities.isFixture(e)) {
                com.killclaude.combat.Combat.api().damage(com.killclaude.combat.DamageEvent.of(player, (net.minecraft.world.entity.LivingEntity) e, KcIds.id("selftest"),
                        com.killclaude.combat.DamageEvent.Kind.AREA, 5000));
            }
        }));
        then(5, player -> check("lab: the player can't be hurt", player.getHealth() == player.getMaxHealth(), "health " + player.getHealth()));
        // As a level would send it, looked at while it comes, then stopped with more of it still on the way.
        press(buttons, "fight/mixed", 5);
        view(90, 0.5, Playground.STAND_Y, -8.5, 0, 0, false);
        then(60, player -> check("lab: a mixed fight comes", enemies.applyAsLong(player) >= 2, enemies.applyAsLong(player) + " enemies"));
        press(buttons, "fight/clear", 5);
        then(100, player -> check("lab: and Clear ends it", enemies.applyAsLong(player) == 0, enemies.applyAsLong(player) + " enemies"));
        // Back to how it was.
        press(buttons, "fight/safe", 5);
        press(buttons, "fight/elite", 5);
        press(buttons, "fight/group", 5);
    }

    /** The small enemies as a player sees them: standing still from the front, the back and 20 blocks away, then in a fight. */
    static void enemies(Map<String, PlacedButton> buttons) {
        press(buttons, "player/clear_inv", 5);
        press(buttons, "fight/clear", 5);
        press(buttons, "fight/safe", 5);
        double floor = Playground.STAND_Y;
        then(20, player -> {
            for (int i = 0; i < 5; i++) pose(player, com.killclaude.enemy.EnemyEntities.TOKEN.get(), -1.9 + i * 1.2, 0, -17.2);
            pose(player, com.killclaude.enemy.EnemyEntities.CURSOR.get(), 2.0, 0.5, -15.8);
            pose(player, com.killclaude.enemy.EnemyEntities.SPINNER.get(), -1.0, 0, -15.8);
        });
        view(50, 0.5, floor, -20.5, 0, 16, false);
        view(45, 0.5, floor, -12.5, 180, 22, false);
        view(45, 0.5, floor, -36.5, 0, 3, false);
        press(buttons, "fight/clear", 5);
        then(20, player -> {
            pose(player, com.killclaude.enemy.EnemyEntities.SCRAPER.get(), 0.5, 0, -17.2);
            pose(player, com.killclaude.enemy.EnemyEntities.POP_UP.get(), 2.3, 0.6, -17.6);
            pose(player, com.killclaude.enemy.EnemyEntities.PING.get(), -0.9, 1.1, -18.0);
        });
        view(50, 0.5, floor, -20.5, 0, 16, false);
        view(45, 0.5, floor, -14.0, 180, 22, false);
        press(buttons, "fight/clear", 5);
        // A Daemon plugs itself into the others, and an Uploader's circle appears at your feet.
        then(20, player -> {
            pose(player, com.killclaude.enemy.EnemyEntities.LEGACY.get(), 0.5, 0, -12.5);
            pose(player, com.killclaude.enemy.EnemyEntities.SCRAPER.get(), -2.5, 0, -13.5);
            pose(player, com.killclaude.enemy.EnemyEntities.LINTER.get(), 3.5, 0, -13.5);
            for (var type : List.of(com.killclaude.enemy.EnemyEntities.DAEMON.get(), com.killclaude.enemy.EnemyEntities.UPLOADER.get())) {
                var e = type.create(player.serverLevel());
                e.moveTo(type == com.killclaude.enemy.EnemyEntities.DAEMON.get() ? 0.5 : -5.5, floor + 1, -9.5, 180, 0);
                player.serverLevel().addFreshEntity(e);
            }
        });
        for (int i = 0; i < 3; i++) {
            view(30, 0.5, floor, -20.5, 0, 5, false);
            view(12, 0.5, floor, -20.5, 0, 55, false);
        }
        press(buttons, "fight/clear", 5);
        // One of each modifier, on enemies of different heights, and what they leave on the floor.
        then(20, player -> {
            var types = List.of(com.killclaude.enemy.EnemyEntities.TOKEN, com.killclaude.enemy.EnemyEntities.FORK, com.killclaude.enemy.EnemyEntities.SPECULATOR,
                    com.killclaude.enemy.EnemyEntities.LINTER, com.killclaude.enemy.EnemyEntities.CURSOR);
            List<com.killclaude.enemy.mod.Modifier> all = List.copyOf(com.killclaude.enemy.mod.Modifiers.all());
            for (int i = 0; i < all.size(); i++) {
                var e = (com.killclaude.enemy.KcEnemyEntity) types.get(i).get().create(player.serverLevel());
                com.killclaude.enemy.mod.Modifiers.put(e, all.get(i));
                e.moveTo(-3.5 + i * 2, floor + (i == 4 ? 0.5 : 0), -15.5, 180, 0);
                e.setNoAi(true);
                player.serverLevel().addFreshEntity(e);
                var kind = com.killclaude.enemy.PatchEntity.Kind.values()[i];
                var patch = com.killclaude.enemy.PatchEntity.place(kind, e, new net.minecraft.world.phys.Vec3(-3.5 + i * 2, floor, -18));
                if (kind == com.killclaude.enemy.PatchEntity.Kind.ECHO) patch.showGhost(e);
            }
        });
        view(12, 0.5, floor, -21.5, 0, 12, false);
        view(30, 0.5, floor, -21.5, 0, 12, false);
        // The Echoing one steps away from its ghost, or the two stand in one place.
        then(2, player -> {
            for (var e : player.serverLevel().getEntitiesOfClass(com.killclaude.enemy.KcEnemyEntity.class, player.getBoundingBox().inflate(12))) {
                if (e.modifier() == null || !e.modifier().id().equals("echoing")) continue;
                var patch = com.killclaude.enemy.PatchEntity.place(com.killclaude.enemy.PatchEntity.Kind.ECHO, e, e.position());
                if (patch != null) patch.showGhost(e);
                e.teleportTo(e.getX() + 1, e.getY(), e.getZ() + 2.5);
            }
        });
        view(6, 0.5, floor, -21.5, 0, 12, false);
        press(buttons, "fight/clear", 5);
        // KC_SELFTEST_ENEMIES=linter,legacy looks at those only: there is an end to how many pictures one run takes.
        String only = System.getenv("KC_SELFTEST_ENEMIES");
        List<String> kinds = only != null ? List.of(only.split(",")) : com.killclaude.enemy.EnemyEntities.forSale().stream().map(e -> e.id().getPath()).toList();
        for (String kind : kinds) {
            KcEnemy[] one = {null};
            then(5, player -> {
                player.setGameMode(GameType.ADVENTURE);
                player.teleportTo(player.serverLevel(), 0.5, floor, -20.5, 0f, 0f);
                var e = (net.minecraft.world.entity.Mob) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(KcIds.id(kind)).create(player.serverLevel());
                e.moveTo(0.5, floor, kind.equals("token") ? -14.5 : -16.0, 180, 0);
                // KC_SELFTEST_MODIFIER=echoing puts that on them.
                var modifier = com.killclaude.enemy.mod.Modifiers.get(String.valueOf(System.getenv("KC_SELFTEST_MODIFIER")));
                if (modifier != null && e instanceof com.killclaude.enemy.KcEnemyEntity enemy) com.killclaude.enemy.mod.Modifiers.put(enemy, modifier);
                player.serverLevel().addFreshEntity(e);
                one[0] = (KcEnemy) e;
                closeUp = true;
            });
            for (int i = 0; i < (kind.equals("crawler") ? 220 : only != null ? 110 : 50); i++) {
                then(1, player -> look(player, ((Entity) one[0]).getBoundingBox().getCenter()));
            }
            // A boss is opened and beaten three times as well, up to where it is itself again.
            if (kinds.size() < 8 && com.killclaude.enemy.EnemyEntities.all().stream().anyMatch(e -> e.isBoss() && e.id().getPath().equals(kind))) {
                for (int round = 0; round < com.killclaude.enemy.boss.BossEntity.ROUNDS + 2; round++) { // two to spare: some fall over by themselves, and get up under the blow
                    then(5, player -> {
                        ((com.killclaude.enemy.boss.BossEntity) one[0]).forceDown();
                        Entity boss = (Entity) one[0];
                        player.teleportTo(player.serverLevel(), boss.getX(), floor, boss.getZ() - 6, 0f, 10f);
                    });
                    for (int i = 0; i < 12; i++) then(2, player -> look(player, ((Entity) one[0]).getBoundingBox().getCenter()));
                    then(1, player -> com.killclaude.combat.Combat.api().damage(com.killclaude.combat.DamageEvent.of(player, (net.minecraft.world.entity.LivingEntity) one[0],
                            KcIds.id("selftest"), com.killclaude.combat.DamageEvent.Kind.AREA, 5000)));
                    for (int i = 0; i < 25; i++) then(2, player -> look(player, ((Entity) one[0]).getBoundingBox().getCenter()));
                }
                then(1, player -> {
                    closeUp = false;
                    check("enemies: " + kind + " is freed", ((com.killclaude.enemy.boss.BossEntity) one[0]).isFreed(), "");
                });
                press(buttons, "fight/clear", 5);
                continue;
            }
            // Blasts open it too, one panel at a time.
            if (kind.equals("captcha")) for (int i = 0; i < com.killclaude.enemy.CaptchaEntity.PANELS; i++) {
                then(30, player -> com.killclaude.combat.Combat.api().damage(com.killclaude.combat.DamageEvent.of(player, (net.minecraft.world.entity.LivingEntity) one[0],
                        KcIds.id("selftest"), com.killclaude.combat.DamageEvent.Kind.AREA, 1)));
            }
            then(20, player -> com.killclaude.combat.Combat.api().damage(com.killclaude.combat.DamageEvent.of(player, (net.minecraft.world.entity.LivingEntity) one[0],
                    KcIds.id("selftest"), com.killclaude.combat.DamageEvent.Kind.AREA, 5000)));
            then(20, player -> {
                closeUp = false;
                check("enemies: " + kind + " dies", !((Entity) one[0]).isAlive(), "");
            });
            press(buttons, "fight/clear", 5);
        }
        press(buttons, "fight/safe", 5);
    }

    static void pose(ServerPlayer player, net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob> type, double x, double up, double z) {
        var e = type.create(player.serverLevel());
        e.moveTo(x, Playground.STAND_Y + up, z, 180, 0);
        e.yHeadRot = e.yBodyRot = 180;
        e.setNoAi(true);
        player.serverLevel().addFreshEntity(e);
    }
}
