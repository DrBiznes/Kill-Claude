package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.backCamera;
import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.frontCamera;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.openInventory;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.reply.ReplyModule;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemServer;
import com.killclaude.items.Passive;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Attention Head and Backprop used on real enemies, for {@link PlaygroundSelfTest}. */
final class FirstLotScript {
    private FirstLotScript() {}

    private static final List<LivingEntity> CROWD = new ArrayList<>();

    static void firstLot(Map<String, PlacedButton> buttons) {
        press(buttons, "player/clear_inv", 5);
        then(1, player -> closeUp = true);
        // The orb.
        then(4, player -> stage(player, EnemyEntities.SPINNER.get(), 1, true, new ItemStack(ReplyModule.REPLY_ALL.get()), ItemModule.item(Passive.ATTENTION_HEAD).getDefaultInstance()));
        then(50, player -> {});
        then(40, player -> backCamera = true);
        then(1, player -> hurt("Attention Head on what you look at"));
        // What was taken goes back.
        then(4, player -> stage(player, EnemyEntities.TOKEN.get(), 6, true, new ItemStack(ReplyModule.REPLY_ALL.get()), ItemModule.item(Passive.BACKPROP).getDefaultInstance()));
        then(20, player -> com.killclaude.combat.Combat.api().damage(com.killclaude.combat.DamageEvent.of(CROWD.getFirst(), player, com.killclaude.KcIds.id("test"),
                com.killclaude.combat.DamageEvent.Kind.MELEE, 5).noCrit()));
        then(3, player -> input(player, false, true));
        then(12, player -> input(player, false, false));
        then(1, player -> hurt("Backprop"));
        then(1, player -> closeUp = false);
        press(buttons, "fight/clear", 5);
        press(buttons, "player/clear_inv", 10);
    }

    /** Reply All: a crowd that shoots, swings held, then all the way round. */
    static void replyAll(Map<String, PlacedButton> buttons) {
        press(buttons, "player/clear_inv", 5);
        then(1, player -> closeUp = true);
        then(60, player -> stage(player, EnemyEntities.SPINNER.get(), 5, false, new ItemStack(ReplyModule.REPLY_ALL.get())));
        // Out of reach of the swing itself, so that what hurts them is their own shots.
        then(5, player -> player.teleportTo(player.serverLevel(), 0.5, Playground.STAND_Y, -26.5, 0f, 0f));
        then(1, player -> CROWD.forEach(e -> e.setHealth(e.getMaxHealth())));
        then(30, player -> input(player, false, true));
        then(60, player -> frontCamera = true);
        then(60, player -> frontCamera = false);
        then(5, player -> input(player, false, false));
        then(1, player -> hurt("Reply All, their own shots"));
        then(40, player -> input(player, true, true));
        then(5, player -> input(player, true, false));
        then(30, player -> openInventory = 1);
        then(5, player -> openInventory = 0);
        then(1, player -> closeUp = false);
        press(buttons, "fight/clear", 5);
        press(buttons, "player/clear_inv", 10);
    }

    /** The melee weapons with chains: each held on a crowd, then its special, from your eyes and from the front. */
    static void chains(Map<String, PlacedButton> buttons) {
        press(buttons, "player/clear_inv", 5);
        then(1, player -> closeUp = true);
        for (var weapon : com.killclaude.combat.melee.MeleeModule.ALL) {
            String name = weapon.getId().getPath();
            Vec3[] from = new Vec3[1];
            double[] high = {0};
            then(30, player -> crowd(player, new ItemStack(weapon.get())));
            then(100, player -> input(player, false, true));
            then(10, player -> input(player, false, false));
            then(20, player -> hurt(name + ", its chain"));
            then(30, player -> crowd(player, new ItemStack(weapon.get())));
            then(1, player -> {
                from[0] = player.position();
                input(player, true, true);
            });
            for (int i = 0; i < 40; i++) then(1, player -> high[0] = Math.max(high[0], player.getY() - from[0].y));
            then(1, player -> input(player, true, false));
            then(10, player -> hurt(name + ", its special"));
            then(1, player -> com.killclaude.KillClaude.LOGGER.info("[selftest] {} carried its holder {} ahead and {} up", name, String.format("%.1f", player.position().subtract(from[0]).horizontalDistance()), String.format("%.1f", high[0])));
            then(20, player -> {
                crowd(player, new ItemStack(weapon.get()));
                frontCamera = true;
            });
            then(60, player -> input(player, false, true));
            then(5, player -> input(player, false, false));
            then(1, player -> frontCamera = false);
        }
        then(1, player -> closeUp = false);
        press(buttons, "fight/clear", 5);
        press(buttons, "player/clear_inv", 10);
    }

    /** Our own guns: each fired at a crowd again and again, looked at while the shots are out, reloaded, and from the front. */
    static void ownGuns(Map<String, PlacedButton> buttons) {
        press(buttons, "player/clear_inv", 5);
        then(1, player -> closeUp = true);
        for (String gun : System.getenv("KC_GUNS") != null ? System.getenv("KC_GUNS").split(",") : com.killclaude.combat.gun.own.OwnGuns.ALL.stream().map(com.killclaude.combat.gun.own.OwnGun::id).toArray(String[]::new)) {
            then(30, player -> crowd(player, GunBuilds.create(gun)));
            then(1, player -> com.killclaude.combat.gun.GunKit.bullets(64).forEach(player.getInventory()::add));
            shots(20, 3);
            then(10, player -> hurt(gun));
            then(12, player -> com.killclaude.combat.gun.ArtificeBridge.reloadForTest(player));
            then(60, player -> {});
            // From in front and from behind, as everybody else sees it and as one plays. The enemies stand back, or they would stand in the camera.
            for (boolean front : new boolean[] {true, false}) {
                then(20, player -> {
                    crowd(player, GunBuilds.create(gun));
                    CROWD.forEach(e -> e.setPos(e.position().add(0, 0, 5)));
                    frontCamera = front;
                    backCamera = !front;
                });
                shots(6, 3);
                then(1, player -> frontCamera = backCamera = false);
            }
        }
        // What they shoot, side by side, with time standing still.
        then(20, player -> {
            stage(player, EnemyEntities.SPINNER.get(), 1, true);
            CROWD.getFirst().discard();
            player.server.tickRateManager().setFrozen(true);
        });
        then(20, player -> {
            Vec3 eye = player.getEyePosition();
            double x = 1.4;
            for (var kind : com.killclaude.combat.gun.shot.ShotModule.all()) {
                kind.shoot(player, GunBuilds.create("duck_launcher"), 1, eye.add(x, 0.1, 2.2), new Vec3(-0.8, 0.1, -0.6));
                x -= 1.4;
            }
        });
        then(5, player -> player.server.tickRateManager().setFrozen(false));
        then(1, player -> closeUp = false);
        press(buttons, "fight/clear", 5);
        press(buttons, "player/clear_inv", 10);
    }

    /** Pulls the trigger every so many ticks. The gun itself decides whether it is ready. */
    private static void shots(int times, int every) {
        for (int i = 0; i < times; i++) then(every, player -> com.killclaude.combat.gun.ArtificeBridge.fireForTest(player, CROWD.getFirst().getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize()));
    }

    /** Six that stand still and don't fall. */
    private static void crowd(ServerPlayer player, ItemStack weapon) {
        stage(player, EnemyEntities.SPINNER.get(), 6, true, weapon);
        CROWD.forEach(e -> {
            e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(2000);
            e.setHealth(2000);
        });
    }

    /** The defensive items: Tokens thrown back, the golden hearts, and all four worn. */
    static void defence(Map<String, PlacedButton> buttons) {
        ItemStack[] four = {new ItemStack(ReplyModule.REPLY_ALL.get()), ItemModule.item(Passive.CIRCUIT_BREAKER).getDefaultInstance(), ItemModule.item(Passive.FAILOVER_NECKLACE).getDefaultInstance(),
                ItemModule.item(Passive.FIREWALL_BRACELET).getDefaultInstance(), ItemModule.item(Passive.BACKOFF_ANKLET).getDefaultInstance()};
        ItemStack[] loud = {new ItemStack(ReplyModule.REPLY_ALL.get()), ItemModule.item(Passive.CASCADING_FAILURE).getDefaultInstance()};
        press(buttons, "player/clear_inv", 5);
        press(buttons, "kinds/tanky", 10);
        then(1, player -> check("the button gives them all", ItemModule.passives(com.killclaude.items.Tier.values()).stream().filter(i -> player.getInventory().contains(i)).count() >= 6, "carried"));
        // Some of them heal, which the checks below would take for a blow that never came.
        press(buttons, "player/clear_inv", 5);
        then(1, player -> closeUp = true);
        then(20, player -> stage(player, EnemyEntities.TOKEN.get(), 6, false, java.util.Arrays.stream(four).map(ItemStack::copy).toArray(ItemStack[]::new)));
        Vec3[] from = new Vec3[1];
        then(10, player -> {
            from[0] = CROWD.getFirst().position();
            blow(player, 2);
        });
        then(8, player -> check("Circuit Breaker throws them back", CROWD.stream().anyMatch(e -> e.position().distanceTo(player.position()) > 5.5), "from " + from[0] + " to " + CROWD.getFirst().position()));
        then(20, player -> {
            player.setHealth(8);
            blow(player, 4);
        });
        then(2, player -> check("Failover", player.getAbsorptionAmount() > 0 && player.getHealth() >= 8, player.getHealth() + " health, " + player.getAbsorptionAmount() + " golden, " + ItemServer.count(player, Passive.FAILOVER_NECKLACE) + " necklaces"));
        then(30, player -> frontCamera = true);
        then(20, player -> frontCamera = false);
        // One Token falls and takes the crowd with it.
        then(5, player -> stage(player, EnemyEntities.TOKEN.get(), 6, true, java.util.Arrays.stream(loud).map(ItemStack::copy).toArray(ItemStack[]::new)));
        then(10, player -> {
            CROWD.forEach(e -> e.setHealth(e.getMaxHealth() / 2));
            com.killclaude.combat.Combat.api().damage(com.killclaude.combat.DamageEvent.of(player, CROWD.getFirst(), com.killclaude.KcIds.id("test"), com.killclaude.combat.DamageEvent.Kind.MELEE, 500));
        });
        for (int i = 0; i < 8; i++) then(3, player -> {});
        then(1, player -> check("Cascading Failure clears the crowd", CROWD.stream().noneMatch(LivingEntity::isAlive), CROWD.stream().filter(LivingEntity::isAlive).count() + " left"));
        then(1, player -> closeUp = false);
        press(buttons, "fight/clear", 5);
        press(buttons, "player/clear_inv", 10);
    }

    /** The builds and pairs on the board, each on a crowd with a gun in hand. */
    static void builds(Map<String, PlacedButton> buttons) {
        press(buttons, "player/clear_inv", 5);
        then(1, player -> closeUp = true);
        for (String build : new String[] {"build_bleed", "build_crit", "build_chain", "pair_missiles", "pair_lightning", "pair_bands"}) {
            // The board stands so far from the arena that its command block sleeps, so the robot walks over as a person would. The
            // crowd comes after, or it would be gone by then.
            PlacedButton board = buttons.get("builds/" + build);
            then(10, player -> {
                player.getInventory().clearContent();
                player.teleportTo(player.serverLevel(), board.buttonPos().getX() + 0.5, board.buttonPos().getY(), board.buttonPos().getZ() + 0.5, 0f, 0f);
            });
            press(buttons, "builds/" + build, 10);
            then(10, player -> {
                java.util.List<ItemStack> kit = new java.util.ArrayList<>(java.util.List.of(GunBuilds.create("token_stream")));
                player.getInventory().items.stream().filter(stack -> stack.getItem() instanceof com.killclaude.items.PassiveItem).forEach(stack -> kit.add(stack.copy()));
                if (kit.size() == 1) com.killclaude.KillClaude.LOGGER.error("[selftest] FAIL {} gave no items", build);
                stage(player, EnemyEntities.SPINNER.get(), 6, true, kit.toArray(ItemStack[]::new));
            });
            then(1, player -> CROWD.forEach(e -> e.setHealth(e.getMaxHealth())));
            // Eight hits of a gun's size, one after another. The bands want bigger ones.
            for (int i = 0; i < 8; i++) {
                then(4, player -> CROWD.stream().filter(LivingEntity::isAlive).findFirst().ifPresent(e -> com.killclaude.combat.Combat.api().damage(
                        com.killclaude.combat.DamageEvent.of(player, e, com.killclaude.KcIds.id("test"), com.killclaude.combat.DamageEvent.Kind.RANGED, build.equals("pair_bands") ? 30 : 4))));
            }
            then(20, player -> hurt(build + ", eight hits"));
            then(20, player -> frontCamera = true);
            then(5, player -> frontCamera = false);
        }
        then(1, player -> closeUp = false);
        press(buttons, "fight/clear", 5);
        press(buttons, "player/clear_inv", 10);
    }

    private static void blow(ServerPlayer player, double damage) {
        com.killclaude.combat.Combat.api().damage(com.killclaude.combat.DamageEvent.of(CROWD.getFirst(), player, com.killclaude.KcIds.id("test"), com.killclaude.combat.DamageEvent.Kind.MELEE, damage).noCrit());
    }

    private static void input(ServerPlayer player, boolean secondary, boolean down) {
        ActionServer.onInput(new ArsenalInputPayload(secondary, down), player);
    }

    private static void hurt(String what) {
        double dealt = CROWD.stream().mapToDouble(e -> e.getMaxHealth() - Math.max(0, e.getHealth())).sum();
        check(what, dealt > 0, "dealt " + dealt + " to " + CROWD.size() + ", " + CROWD.stream().filter(e -> !e.isAlive()).count() + " beaten");
    }

    /** A fresh crowd in front, and these in the inventory, the first in hand. */
    private static void stage(ServerPlayer player, EntityType<? extends Mob> type, int count, boolean still, ItemStack... hotbar) {
        ServerLevel level = player.serverLevel();
        level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(60), e -> e instanceof KcEnemy).forEach(Entity::discard);
        CROWD.clear();
        backCamera = false;
        player.setGameMode(GameType.ADVENTURE);
        player.setHealth(player.getMaxHealth());
        player.teleportTo(level, 0.5, Playground.STAND_Y, -20.5, 0f, 0f);
        player.getInventory().clearContent();
        for (ItemStack stack : hotbar) player.getInventory().placeItemBackInInventory(stack);
        player.getInventory().selected = 0;
        player.connection.send(new ClientboundSetCarriedItemPacket(0));
        for (int i = 0; i < count; i++) {
            Mob e = type.create(level);
            double x = count == 1 ? 0.5 : -1 + i % 3 * 1.5;
            e.moveTo(x, Playground.STAND_Y, -17.5 + i / 3 * 2.2, 180, 0);
            e.setNoAi(still);
            level.addFreshEntity(e);
            CROWD.add(e);
        }
        look(player, new Vec3(0.5, Playground.STAND_Y + 0.9, -14));
    }
}
