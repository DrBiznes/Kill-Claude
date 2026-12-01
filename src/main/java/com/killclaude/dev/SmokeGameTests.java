package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.ActionSlot;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.weapon.BoltEntity;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.net.ActionInputPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.physics.SableBridge;
import com.killclaude.world.ArenaSession;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Server-side end-to-end smoke test for the M1/M1b combat slice, run by {@code gradlew runGameTestServer}.
 * A fake player enters the arena, gets attacked, fights back with the Blade, sits through a mixed
 * wave, switches to the Gunslinger and shoots a Token with the starter revolver (bullet damage must
 * go through the pipeline, the starter must not use ammo), and leaves; the survival inventory must
 * come back. Covers no client code.
 */
@GameTestHolder(KillClaude.MODID)
public final class SmokeGameTests {
    private SmokeGameTests() {}

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void combatSlice(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = fakePlayer(helper.getLevel());
        UUID id = player.getUUID();
        ServerLevel home = player.serverLevel();
        player.getInventory().add(new ItemStack(Items.DIAMOND, 7));

        AtomicInteger hitsTaken = new AtomicInteger();
        AtomicInteger kills = new AtomicInteger();
        Combat.api().registerTrigger(TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (ctx.owner().getUUID().equals(id)) hitsTaken.incrementAndGet();
        });
        Combat.api().registerTrigger(TriggerType.ON_KILL, ctx -> {
            if (ctx.owner().getUUID().equals(id)) kills.incrementAndGet();
        });
        AtomicInteger rangedHits = new AtomicInteger();
        AtomicInteger shots = new AtomicInteger();
        Combat.api().registerTrigger(TriggerType.ON_HIT, ctx -> {
            if (ctx.owner().getUUID().equals(id) && ctx.damage() != null && ctx.damage().kind == DamageEvent.Kind.RANGED
                    && ctx.damage().direct != null && !(ctx.damage().direct instanceof BoltEntity)) {
                rangedHits.incrementAndGet();
            }
        });
        Combat.api().registerTrigger(TriggerType.ON_SHOT, ctx -> {
            if (ctx.owner().getUUID().equals(id)) shots.incrementAndGet();
        });

        // Lowest health seen in the arena: the idle player can die and be reset to full between checks.
        float[] lowestHealth = {Float.MAX_VALUE};
        int[] peakProjectiles = {0};
        // Real players are ticked by their connection; the fake one has none.
        helper.onEachTick(() -> {
            if (!player.hasDisconnected() && !player.isRemoved()) player.doTick();
            if (player.level().dimension() == KcIds.ARENA) peakProjectiles[0] = Math.max(peakProjectiles[0], count(player, KcEnemyProjectile.class));
            if (player.level().dimension() == KcIds.ARENA) lowestHealth[0] = Math.min(lowestHealth[0], player.getHealth());
        });

        helper.runAtTickTime(1, () -> {
            // Stand-in arena dimension has terrain: carve the arena volume out first.
            ServerLevel arena = server.getLevel(KcIds.ARENA);
            check(helper, arena != null, "arena dimension " + KcIds.ARENA.location() + " missing");
            // The test server ticks flat out, faster than chunks generate: load the area up front and
            // force it to entity-ticking, or enemies sit frozen in half-loaded chunks.
            for (int cx = -4; cx <= 3; cx++) {
                for (int cz = -4; cz <= 3; cz++) arena.getChunk(cx, cz);
            }
            for (int cx = -2; cx <= 1; cx++) {
                for (int cz = -2; cz <= 1; cz++) arena.setChunkForced(cx, cz, true);
            }
            for (BlockPos pos : BlockPos.betweenClosed(-28, 58, -28, 27, 100, 27)) {
                arena.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
            KillClaude.LOGGER.info("[smoke] enter result: {}", ArenaSession.enter(player));
            // A real client acknowledges the dimension change; until then vanilla keeps the player invulnerable.
            player.hasChangedDimension();
            // The test world persists between runs: re-stamp after carving and drop leftovers.
            command(server, player, "killclaude arena rebuild");
            command(server, player, "killclaude arena clear");
            check(helper, player.level().dimension() == KcIds.ARENA, "player not in arena after enter");
            check(helper, ArenaSession.hasStash(player), "no stash after enter");
            check(helper, !player.getInventory().contains(new ItemStack(Items.DIAMOND)), "survival items still in inventory");
            check(helper, BuiltInRegistries.ITEM.getKey(player.getInventory().getItem(0).getItem()).equals(KcIds.BLADE), "Blade not in slot 0");
            check(helper, BuiltInRegistries.ITEM.getKey(player.getInventory().getItem(1).getItem()).equals(KcIds.REPEATER), "Repeater not in slot 1");
            check(helper, Math.abs(player.getMaxHealth() - 20f) < 0.01f, "max health is " + player.getMaxHealth() + ", expected 20");
            check(helper, Math.abs(player.getHealth() - 20f) < 0.01f, "health is " + player.getHealth() + ", expected 20");
        });
        helper.runAtTickTime(20, () -> command(server, player, "killclaude arena clear"));
        helper.runAtTickTime(21, () -> command(server, player, "killclaude arena wave 1"));
        helper.runAtTickTime(22, () -> check(helper, count(player, KcEnemy.class) == 6, "wave 1 spawned " + count(player, KcEnemy.class) + " enemies, expected 6"));

        helper.runAtTickTime(220, () -> {
            KillClaude.LOGGER.info("[smoke] idle phase: hits taken {}, health {}", hitsTaken.get(), player.getHealth());
            dump(player);
            check(helper, hitsTaken.get() > 0, "Tokens never damaged an idle player in 200 ticks");
            check(helper, lowestHealth[0] < 20f, "player was hit " + hitsTaken.get() + " times but lost no health");
            command(server, player, "killclaude arena clear");
            command(server, player, "killclaude arena heal");
            check(helper, count(player, KcEnemy.class) == 0, "arena clear left enemies behind");
            command(server, player, "killclaude arena spawn token 3");
            KcNetwork.onActionInput.accept(new ActionInputPayload(ActionSlot.PRIMARY, true), player);
        });
        helper.runAtTickTime(480, () -> {
            KillClaude.LOGGER.info("[smoke] blade phase: kills {}, health {}, enemies left {}", kills.get(), player.getHealth(), count(player, KcEnemy.class));
            dump(player);
            check(helper, kills.get() > 0, "holding Blade primary killed nothing");
            for (Entity e : player.serverLevel().getAllEntities()) {
                if (e instanceof com.killclaude.enemy.KcEnemyEntity enemy && enemy.isAlive()
                        && enemy.getEnemyState() == com.killclaude.enemy.EnemyState.MOVE && enemy.distanceTo(player) < 4f && enemy.getNavigation().isDone()
                        && enemy.getDeltaMovement().horizontalDistanceSqr() < 1.0e-4) {
                    helper.fail("Token stalled " + enemy.distanceTo(player) + " blocks from the player without attacking");
                }
            }
            KcNetwork.onActionInput.accept(new ActionInputPayload(ActionSlot.PRIMARY, false), player);
            command(server, player, "killclaude arena clear");
            command(server, player, "killclaude arena heal");
            command(server, player, "killclaude arena wave 4");
        });
        helper.runAtTickTime(580, () -> {
            int projectiles = count(player, KcEnemyProjectile.class);
            KillClaude.LOGGER.info("[smoke] mixed wave +100: enemies {}, live projectiles {}, hits taken total {}, health {}",
                    count(player, KcEnemy.class), projectiles, hitsTaken.get(), player.getHealth());
            check(helper, peakProjectiles[0] > 0, "no enemy projectile ever spawned in the first 100 ticks of wave 4");
            check(helper, peakProjectiles[0] <= 40, "projectile cap exceeded: " + peakProjectiles[0]);
        });
        helper.runAtTickTime(700, () -> {
            // By now the idle player has usually died and been reset, which clears the arena.
            KillClaude.LOGGER.info("[smoke] mixed wave +220: enemies {}, live projectiles {}, hits taken total {}, health {}",
                    count(player, KcEnemy.class), count(player, KcEnemyProjectile.class), hitsTaken.get(), player.getHealth());
            command(server, player, "killclaude arena clear");
            command(server, player, "killclaude arena heal");

            // --- M1b guns: Gunslinger kit, bullet damage through the pipeline, starter ammo ---
            command(server, player, "killclaude arena gunslinger");
            ItemStack revolver = player.getInventory().getItem(0);
            check(helper, GunKit.isGun(revolver), "Gunslinger slot 0 is " + revolver + ", expected a gun");
            check(helper, GunKit.isStarter(revolver), "Gunslinger revolver is not marked as a starter");
            check(helper, ArenaSession.hasStash(player), "class switch lost the stash");
        });
        LivingEntity[] dummy = {null};
        int[] magazineBefore = {0};
        helper.runAtTickTime(702, () -> {
            dummy[0] = spawnToken(helper, player);
            float healthBefore = dummy[0].getHealth();
            int before = rangedHits.get();
            boolean vanillaLanded = ArtificeBridge.hurtAsBullet(player, dummy[0], 5f);
            float lost = healthBefore - dummy[0].getHealth();
            KillClaude.LOGGER.info("[smoke] synthetic bullet: vanilla hurt {}, token lost {}", vanillaLanded, lost);
            check(helper, !vanillaLanded, "the raw irons_artifice:bullet hit landed instead of being converted");
            check(helper, rangedHits.get() == before + 1, "bullet hit did not fire ON_HIT through the pipeline");
            check(helper, Math.abs(lost - 5f) < 0.01f || Math.abs(lost - 10f) < 0.01f,
                    "bullet for 5 took " + lost + " HP (expected 5, or 10 on a crit)");
        });
        helper.runAtTickTime(706, () -> {
            // Real shot: the held starter revolver, aimed at the Token's middle.
            LivingEntity target = dummy[0] != null && dummy[0].isAlive() ? dummy[0] : spawnToken(helper, player);
            Vec3 middle = target.position().add(0, target.getBbHeight() * 0.5, 0);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, middle);
            Vec3 aim = middle.subtract(player.getEyePosition()).normalize();
            ItemStack gun = player.getMainHandItem();
            magazineBefore[0] = ArtificeBridge.magazineCount(gun);
            boolean fired = ArtificeBridge.fireForTest(player, aim);
            KillClaude.LOGGER.info("[smoke] real shot: fired {}, magazine {} -> {}", fired, magazineBefore[0], ArtificeBridge.magazineCount(gun));
            check(helper, fired, "starter revolver did not fire");
            check(helper, shots.get() > 0, "firing did not fire ON_SHOT");
            check(helper, ArtificeBridge.magazineCount(gun) == magazineBefore[0],
                    "starter revolver used ammo: " + magazineBefore[0] + " -> " + ArtificeBridge.magazineCount(gun));
        });
        helper.runAtTickTime(730, () -> {
            KillClaude.LOGGER.info("[smoke] after real shot: ranged hits {}, shots {}", rangedHits.get(), shots.get());
            check(helper, rangedHits.get() >= 2, "the real revolver bullet never hit the Token through the pipeline");
            command(server, player, "killclaude arena clear");

            ArenaSession.leave(player);
            check(helper, player.level() == home, "player not returned to the home dimension");
            check(helper, !ArenaSession.hasStash(player), "stash still present after leave");
            check(helper, player.getInventory().countItem(Items.DIAMOND) == 7, "diamonds not restored: " + player.getInventory().countItem(Items.DIAMOND));
            check(helper, player.getInventory().countItem(BuiltInRegistries.ITEM.get(KcIds.BLADE)) == 0, "Blade leaked out of the arena");
            check(helper, player.getInventory().items.stream().noneMatch(GunKit::isGun), "a gun leaked out of the arena");
            check(helper, Math.abs(player.getMaxHealth() - 20f) < 0.01f, "max health after leave is " + player.getMaxHealth());
        });
        helper.runAtTickTime(735, () -> {
            check(helper, player.getHealth() <= 20f && player.getHealth() > 0f, "health after leave is " + player.getHealth());
            server.getPlayerList().remove(player);
            helper.succeed();
        });
    }

    /**
     * M1c spike, first question: does Sable run next to our mod at all? A block handed to the bridge
     * must leave the world, become a body, fall, and be removable again.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sableCrateFalls(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos start = helper.absolutePos(BlockPos.ZERO).above(12);
        level.setBlock(start, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        UUID body = SableBridge.assemble(level, start, start, start, "kc_smoke_crate");
        check(helper, body != null, "Sable assembled nothing");
        check(helper, level.getBlockState(start).isAir(), "the crate block is still in the world after assembly");
        Vec3 before = SableBridge.position(level, body);
        check(helper, before != null, "no position for the new body");
        KillClaude.LOGGER.info("[smoke] sable crate block {} assembled at {}", start, before);
        helper.runAtTickTime(80, () -> {
            Vec3 after = SableBridge.position(level, body);
            KillClaude.LOGGER.info("[smoke] sable crate after 80 ticks: {}", after);
            check(helper, after != null, "the body vanished while falling");
            check(helper, after.y < before.y - 3.0, "the body did not fall: y " + before.y + " -> " + after.y);
            check(helper, SableBridge.removeNamed(level, "kc_smoke_crate") == 1, "could not remove the body");
            check(helper, SableBridge.position(level, body) == null, "the body is still there after removal");
            helper.succeed();
        });
    }

    /** A Token 4 blocks in front of the arena centre, with the player put back on the centre facing it. */
    private static LivingEntity spawnToken(GameTestHelper helper, ServerPlayer player) {
        ServerLevel arena = player.serverLevel();
        player.teleportTo(arena, 0.0, 65.0, 0.0, Set.of(), 0.0f, 0.0f);
        Entity token = BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(arena);
        if (!(token instanceof LivingEntity living)) {
            helper.fail("could not create a Token");
            throw new IllegalStateException();
        }
        token.moveTo(0.0, 65.0, 4.0, 180.0f, 0.0f);
        arena.addFreshEntity(token);
        return living;
    }

    private static void dump(ServerPlayer player) {
        KillClaude.LOGGER.info("[smoke] player at {} onGround {} mode {} invulnerable {}", player.position(), player.onGround(),
                player.gameMode.getGameModeForPlayer(), player.isInvulnerable());
        for (Entity e : player.serverLevel().getAllEntities()) {
            if (e instanceof com.killclaude.enemy.KcEnemyEntity enemy) {
                KillClaude.LOGGER.info("[smoke]   {} state {} at {} age {} onGround {} navDone {} hp {}", enemy.getType().toShortString(),
                        enemy.getEnemyState(), enemy.position(), enemy.tickCount, enemy.onGround(), enemy.getNavigation().isDone(), enemy.getHealth());
            }
        }
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (!ok) helper.fail(message);
    }

    private static int count(ServerPlayer player, Class<?> type) {
        int n = 0;
        for (Entity e : player.serverLevel().getAllEntities()) {
            if (type.isInstance(e) && e.isAlive()) n++;
        }
        return n;
    }

    private static void command(MinecraftServer server, ServerPlayer player, String command) {
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2), command);
    }

    private static ServerPlayer fakePlayer(ServerLevel level) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "kc-smoke");
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        // Act like a fully negotiated NeoForge client, so mods that send payloads unchecked (irons_lib at login,
        // Iron's Arms gun animations) don't throw.
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }
}
