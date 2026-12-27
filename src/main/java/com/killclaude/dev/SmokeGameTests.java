package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.ActionSlot;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.net.ActionInputPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.PhysicsTuning;
import com.killclaude.physics.GrabController;
import com.killclaude.world.ArenaSession;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.BeforeBatch;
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
 * go through the pipeline, the starter must use one round), and leaves; the inventory from before must
 * come back. Covers no client code.
 */
@GameTestHolder(KillClaude.MODID)
public final class SmokeGameTests {
    private SmokeGameTests() {}

    /** The Sable tests run as one batch, after {@link #clearOldBodies}. */
    private static final String SABLE = "sable";

    /**
     * Where the Sable tests build, high above the origin. Not at the test's own position: the test
     * server puts its structures millions of blocks out, and Sable simulates in 32-bit floats, which
     * that far out cannot move a body by less than a whole block.
     */
    private static final BlockPos SABLE_MASS = new BlockPos(8, 100, 8);
    private static final BlockPos SABLE_PLATFORM = new BlockPos(8, 100, 72);
    private static final BlockPos SABLE_TURNTABLE = new BlockPos(8, 100, 136);
    private static final BlockPos SABLE_TANK = new BlockPos(72, 100, 8);
    /** In the arena dimension (a combat zone), inside the arena's bounds so the player is not sent back to its spawn. */
    private static final BlockPos SABLE_WALKWAY = new BlockPos(-6, 90, -1);
    /** In the arena dimension, clear of the arena and of the walkway. */
    private static final BlockPos SABLE_TOOLS = new BlockPos(40, 110, 40);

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
                    && ctx.damage().direct != null) {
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
        });
        // Each part starts two ticks after the last one is cleared. A player who dies on the tick of the clearing is reset
        // at the end of that tick, which removes every enemy, so new ones must not be there yet.
        helper.runAtTickTime(222, () -> {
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
        });
        helper.runAtTickTime(482, () -> command(server, player, "killclaude arena wave 4"));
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
            check(helper, ArtificeBridge.magazineCount(gun) == magazineBefore[0] - 1,
                    "starter revolver did not use one round: " + magazineBefore[0] + " -> " + ArtificeBridge.magazineCount(gun));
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
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 200)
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


    // ---------------------------------------------------------------- M1c: what the room kit needs to know about Sable

    /** Bodies saved by an earlier, failed run would collide with this one's. */
    @BeforeBatch(batch = SABLE)
    public static void clearOldBodies(ServerLevel level) {
        int removed = SableBridge.removeAll(level);
        if (removed > 0) KillClaude.LOGGER.info("[smoke] removed {} bodies left by an earlier run", removed);
    }

    /**
     * Room kit question: can we set a body's mass, so every skin of a prop weighs the same? A plank
     * block and an iron block are both set to mass 5; the same push must then move them equally, and
     * ten times less than an untouched plank block (mass 0.5).
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 100)
    public static void sableMassOverride(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/mass";
        PhysicsRegistry.remove(level, owner);
        BlockPos at = SABLE_MASS;
        keepLoaded(level, at, true);
        UUID plain = block(level, at, Blocks.OAK_PLANKS, owner);
        UUID wood = block(level, at.offset(6, 0, 0), Blocks.OAK_PLANKS, owner);
        UUID iron = block(level, at.offset(12, 0, 0), Blocks.IRON_BLOCK, owner);
        double plainMass = SableBridge.mass(level, plain);
        double ironMass = SableBridge.mass(level, iron);
        check(helper, SableBridge.setMass(level, wood, 5.0), "setMass refused the plank body");
        check(helper, SableBridge.setMass(level, iron, 5.0), "setMass refused the iron body");
        KillClaude.LOGGER.info("[smoke] sable mass: plank {} iron {} -> both set to {} / {}", plainMass, ironMass,
                SableBridge.mass(level, wood), SableBridge.mass(level, iron));
        check(helper, Math.abs(SableBridge.mass(level, wood) - 5.0) < 1.0e-6, "plank body mass reads " + SableBridge.mass(level, wood));
        check(helper, Math.abs(SableBridge.mass(level, iron) - 5.0) < 1.0e-6, "iron body mass reads " + SableBridge.mass(level, iron));
        helper.runAtTickTime(2, () -> {
            for (UUID body : new UUID[] {plain, wood, iron}) SableBridge.applyImpulse(level, body, new Vec3(1.0, 0.0, 0.0));
        });
        helper.runAtTickTime(4, () -> {
            double vPlain = SableBridge.velocity(level, plain).x;
            double vWood = SableBridge.velocity(level, wood).x;
            double vIron = SableBridge.velocity(level, iron).x;
            KillClaude.LOGGER.info("[smoke] sable mass: same impulse -> speed plain {} wood(5) {} iron(5) {}", vPlain, vWood, vIron);
            check(helper, vWood > 0.05, "the impulse did not move the mass-5 plank body");
            check(helper, Math.abs(vWood - vIron) < 0.15 * vWood, "two bodies set to the same mass moved differently: " + vWood + " vs " + vIron);
            double expected = 5.0 / plainMass;
            check(helper, Math.abs(vPlain / vWood - expected) < 0.2 * expected,
                    "mass override is not what the solver uses: speed ratio " + (vPlain / vWood) + ", expected " + expected);
            PhysicsRegistry.remove(level, owner);
            keepLoaded(level, at, false);
            helper.succeed();
        });
    }

    /**
     * A driven platform must follow its path, stay level, and carry what stands on it: a loose crate
     * and an idle Token. Answers "do our enemies stand on moving bodies" for the server side.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 200)
    public static void sablePlatformCarries(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/platform";
        PhysicsRegistry.remove(level, owner);
        BlockPos min = SABLE_PLATFORM;
        keepLoaded(level, min, true);
        BlockPos max = min.offset(4, 0, 4);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        UUID deck = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, min, max, min, "kc_smoke_deck"));
        check(helper, deck != null, "Sable assembled no deck");
        SableBridge.setMass(level, deck, 100.0);
        Vec3 home = SableBridge.position(level, deck);
        // 1 s wait, 2 s to cross 8 blocks, 1 s wait: at tick 70 it rests at the far end.
        Vec3 travel = new Vec3(8.0, 0.0, 0.0);
        check(helper, KinematicMover.start(level, deck, KinematicMover.shuttle(Vec3.ZERO, travel, 4.0, 1.0)), "could not start the path");
        UUID crate = block(level, min.offset(1, 2, 1), Blocks.OAK_PLANKS, owner);
        Entity[] token = {null};
        helper.runAtTickTime(2, () -> {
            token[0] = BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
            token[0].moveTo(home.x + 1.0, home.y + 0.6, home.z + 1.0, 0f, 0f);
            level.addFreshEntity(token[0]);
        });
        helper.runAtTickTime(18, () -> {
            KillClaude.LOGGER.info("[smoke] sable platform before the run: deck {} crate {} token {} onGround {} riding {}", SableBridge.position(level, deck),
                    SableBridge.position(level, crate), token[0].position(), token[0].onGround(), deck.equals(SableBridge.bodyUnder(token[0])));
            check(helper, home.distanceTo(SableBridge.position(level, deck)) < 0.1, "the deck did not hold still while waiting, with a crate and a Token landing on it");
        });
        helper.runAtTickTime(40, () -> KillClaude.LOGGER.info("[smoke] sable platform mid run: deck {} speed {} token {}",
                SableBridge.position(level, deck), SableBridge.velocity(level, deck), token[0].position()));
        helper.runAtTickTime(72, () -> {
            Vec3 at = SableBridge.position(level, deck);
            Vec3 crateAt = SableBridge.position(level, crate);
            Vec3 tokenAt = token[0].position();
            KillClaude.LOGGER.info("[smoke] sable platform after the run: deck {} tilt {} crate {} token {} onGround {} riding {}", at,
                    SableBridge.tilt(level, deck), crateAt, tokenAt, token[0].onGround(), deck.equals(SableBridge.bodyUnder(token[0])));
            check(helper, at != null && at.distanceTo(home.add(travel)) < 0.15, "the deck is not at the end of its path: " + at + ", expected " + home.add(travel));
            check(helper, SableBridge.tilt(level, deck) < 0.03, "the deck tilted: " + SableBridge.tilt(level, deck) + " rad");
            check(helper, crateAt != null && Math.abs(crateAt.x - at.x) < 2.5 && Math.abs(crateAt.z - at.z) < 2.5 && crateAt.y > at.y,
                    "the crate did not ride the deck: crate " + crateAt + ", deck " + at);
            check(helper, token[0].isAlive() && Math.abs(tokenAt.x - at.x) < 2.6 && Math.abs(tokenAt.z - at.z) < 2.6 && Math.abs(tokenAt.y - (at.y + 0.5)) < 0.3,
                    "the Token did not ride the deck: Token " + tokenAt + ", deck " + at);
            token[0].discard();
            PhysicsRegistry.remove(level, owner);
            check(helper, !SableBridge.exists(level, deck) && !SableBridge.exists(level, crate), "PhysicsRegistry.remove left a body behind");
            check(helper, !KinematicMover.isPlatform(level, deck), "the mover still drives a removed deck");
            keepLoaded(level, min, false);
            helper.succeed();
        });
    }

    /** A turntable must turn at the rate its path says, on the spot and level. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 150)
    public static void sableTurntableTurns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/turntable";
        PhysicsRegistry.remove(level, owner);
        BlockPos min = SABLE_TURNTABLE;
        keepLoaded(level, min, true);
        BlockPos max = min.offset(4, 0, 4);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        UUID deck = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, min, max, min, "kc_smoke_turntable"));
        check(helper, deck != null, "Sable assembled no deck");
        Vec3 home = SableBridge.position(level, deck);
        KinematicMover.start(level, deck, KinematicMover.turntable(Vec3.ZERO, 1.0));
        // A push sideways mid-turn: the mover has to bring a turned body back in world space.
        helper.runAtTickTime(30, () -> SableBridge.addVelocity(level, deck, new Vec3(3.0, 0.0, 0.0)));
        helper.runAtTickTime(60, () -> {
            // 60 ticks at 1 rad/s is 3 rad; the test's tick count and the physics clock can be a tick or two apart.
            double yaw = SableBridge.yaw(level, deck);
            Vec3 at = SableBridge.position(level, deck);
            KillClaude.LOGGER.info("[smoke] sable turntable after 60 ticks: yaw {} tilt {} drift {}", yaw, SableBridge.tilt(level, deck), at.distanceTo(home));
            check(helper, Math.abs(yaw - 3.0) < 0.15, "turntable yaw is " + yaw + ", expected about 3.0");
            check(helper, at.distanceTo(home) < 0.1, "turntable drifted " + at.distanceTo(home) + " blocks");
            check(helper, SableBridge.tilt(level, deck) < 0.03, "turntable tilted " + SableBridge.tilt(level, deck) + " rad");
            PhysicsRegistry.remove(level, owner);
            keepLoaded(level, min, false);
            helper.succeed();
        });
    }

    /**
     * Room kit question: do our walking enemies path on a body? A Token and a (fake, motionless)
     * player stand 9 blocks apart on a held deck in the arena dimension, which is a combat
     * zone. The Token must cross the deck to the player. Further than its 4-block direct-steer
     * range, so the path navigator has to find the way.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 400)
    public static void sableWalkerOnBody(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel level = server.getLevel(KcIds.ARENA);
        check(helper, level != null, "arena dimension missing");
        String owner = "test/walker";
        PhysicsRegistry.remove(level, owner);
        BlockPos min = SABLE_WALKWAY;
        keepLoaded(level, min, true);
        BlockPos max = min.offset(12, 0, 2);
        // The stand-in arena dimension may have terrain up here.
        for (BlockPos pos : BlockPos.betweenClosed(min.offset(-2, -2, -2), max.offset(2, 4, 2))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        UUID deck = PhysicsRegistry.track(level, owner, SableBridge.assemble(level, min, max, min, "kc_smoke_walkway"));
        check(helper, deck != null, "Sable assembled no deck");
        SableBridge.setMass(level, deck, 100.0);
        KinematicMover.start(level, deck, KinematicMover.hold());
        Vec3 home = SableBridge.position(level, deck);
        double top = home.y + 0.5;

        ServerPlayer player = fakePlayer(helper.getLevel());
        Vec3 stand = new Vec3(home.x + 4.5, top, home.z);
        player.teleportTo(level, stand.x, stand.y, stand.z, Set.of(), 90f, 0f);
        player.hasChangedDimension();
        helper.onEachTick(() -> {
            if (player.hasDisconnected() || player.isRemoved()) return;
            player.doTick();
            // No client moves this player, and without one it sinks through the deck: pin it in place.
            player.setPos(stand);
            player.setDeltaMovement(Vec3.ZERO);
        });
        Entity[] token = {null};
        double[] startGap = {0};
        helper.runAtTickTime(5, () -> {
            token[0] = BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
            token[0].moveTo(home.x - 4.5, top + 0.1, home.z, -90f, 0f);
            level.addFreshEntity(token[0]);
            startGap[0] = token[0].distanceTo(player);
        });
        for (int tick = 40; tick <= 200; tick += 40) {
            helper.runAtTickTime(tick, () -> {
                if (token[0] instanceof com.killclaude.enemy.KcEnemyEntity enemy) {
                    KillClaude.LOGGER.info("[smoke] sable walker: token {} state {} onGround {} navDone {} riding {} gap {}", enemy.position(),
                            enemy.getEnemyState(), enemy.onGround(), enemy.getNavigation().isDone(), deck.equals(SableBridge.bodyUnder(enemy)),
                            enemy.distanceTo(player));
                }
            });
        }
        helper.runAtTickTime(200, () -> {
            double gap = token[0].distanceTo(player);
            boolean onDeck = Math.abs(token[0].getY() - top) < 0.3;
            KillClaude.LOGGER.info("[smoke] sable walker result: gap {} -> {}, on deck {}, deck drift {}", startGap[0], gap, onDeck,
                    SableBridge.position(level, deck).distanceTo(home));
            token[0].discard();
            PhysicsRegistry.remove(level, owner);
            server.getPlayerList().remove(player);
            keepLoaded(level, min, false);
            check(helper, onDeck, "the Token left the deck: y " + token[0].getY() + ", deck top " + top);
            check(helper, gap < 3.0, "the Token did not walk across the body to the player: gap " + startGap[0] + " -> " + gap);
            helper.succeed();
        });
    }

    /**
     * Room kit question: does buoyancy work? A wooden crate and an iron block are dropped into a
     * glass tank of water four deep. The crate must end up floating at the surface.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 400)
    public static void sableBuoyancy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String owner = "test/buoyancy";
        PhysicsRegistry.remove(level, owner);
        BlockPos floor = SABLE_TANK;
        keepLoaded(level, floor, true);
        BlockPos outer = floor.offset(6, 4, 6);
        for (BlockPos pos : BlockPos.betweenClosed(floor, outer)) level.setBlock(pos, Blocks.GLASS.defaultBlockState(), 3);
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(1, 1, 1), outer.offset(-1, 0, -1))) level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
        double bottom = floor.getY() + 1.0;
        double surface = floor.getY() + 5.0;
        UUID crate = block(level, floor.offset(2, 8, 2), Blocks.OAK_PLANKS, owner);
        UUID iron = block(level, floor.offset(4, 8, 4), Blocks.IRON_BLOCK, owner);
        for (int tick = 60; tick <= 300; tick += 60) {
            helper.runAtTickTime(tick, () -> KillClaude.LOGGER.info("[smoke] sable buoyancy: surface y {} bottom y {} | crate {} | iron {}", surface, bottom,
                    SableBridge.position(level, crate), SableBridge.position(level, iron)));
        }
        helper.runAtTickTime(300, () -> {
            Vec3 crateAt = SableBridge.position(level, crate);
            Vec3 ironAt = SableBridge.position(level, iron);
            PhysicsRegistry.remove(level, owner);
            for (BlockPos pos : BlockPos.betweenClosed(floor, outer)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            keepLoaded(level, floor, false);
            check(helper, crateAt != null && ironAt != null, "a body vanished in the tank");
            // Resting on the tank floor a block's centre is at bottom + 0.5.
            check(helper, crateAt.y > surface - 1.2, "the wooden crate did not float: y " + crateAt.y + ", surface " + surface);
            helper.succeed();
        });
    }

    /** One block turned into a loose body. */
    /**
     * M1c slices 1 and 2 (COMBAT §2.7a), in the arena dimension because damage only counts in a
     * combat zone. A fake player grabs a crate with Tool Use and it must come to the hold point; the
     * throw must hurt a Token through the pipeline, as a capped {@code PHYSICS} hit credited to the
     * thrower; an iron block is too heavy to grab; and walking into a crate must slide it.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = SABLE, timeoutTicks = 300)
    public static void sableToolUse(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel level = server.getLevel(KcIds.ARENA);
        check(helper, level != null, "arena dimension missing");
        String owner = "test/tool_use";
        PhysicsRegistry.remove(level, owner);
        BlockPos min = SABLE_TOOLS;
        keepLoaded(level, min, true);
        for (BlockPos pos : BlockPos.betweenClosed(min.offset(-3, -2, -3), min.offset(18, 6, 7))) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        for (BlockPos pos : BlockPos.betweenClosed(min.offset(-1, -1, 0), min.offset(15, -1, 4))) level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);

        ServerPlayer player = fakePlayer(helper.getLevel());
        UUID id = player.getUUID();
        Vec3[] stand = {new Vec3(min.getX() + 1.5, min.getY(), min.getZ() + 2.5)};
        // Where the player looks. Set every tick: a player with no client behind it does not keep its rotation.
        Vec3[] aim = {stand[0].add(8.0, 1.62, 0.0)};
        player.teleportTo(level, stand[0].x, stand[0].y, stand[0].z, Set.of(), -90f, 0f);
        player.hasChangedDimension();
        helper.onEachTick(() -> {
            if (player.hasDisconnected() || player.isRemoved()) return;
            player.doTick();
            player.setPos(stand[0]);
            player.setDeltaMovement(Vec3.ZERO);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, aim[0]);
        });
        AtomicInteger physicsHits = new AtomicInteger();
        double[] physicsDamage = {0};
        Combat.api().registerTrigger(TriggerType.ON_HIT, ctx -> {
            if (ctx.owner().getUUID().equals(id) && ctx.damage() != null && ctx.damage().kind == DamageEvent.Kind.PHYSICS) {
                physicsHits.incrementAndGet();
                physicsDamage[0] = ctx.damage().amount;
            }
        });

        UUID crate = block(level, min.offset(6, 0, 2), Blocks.OAK_PLANKS, owner);
        check(helper, crate != null, "Sable assembled no crate");
        helper.runAtTickTime(5, () -> {
            aim[0] = SableBridge.position(level, crate);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, aim[0]);
            check(helper, GrabController.grab(player), "Tool Use did not grab a crate 5 blocks away, mass " + SableBridge.mass(level, crate));
            check(helper, crate.equals(GrabController.held(player)), "the player does not hold the crate after a grab");
        });
        helper.runAtTickTime(10, () -> aim[0] = player.getEyePosition().add(8.0, 0.0, 0.0));
        helper.runAtTickTime(45, () -> {
            Vec3 point = player.getEyePosition().add(player.getLookAngle().scale(PhysicsTuning.HOLD_DISTANCE));
            Vec3 at = SableBridge.position(level, crate);
            KillClaude.LOGGER.info("[smoke] tool use: held crate at {}, hold point {}, gap {}", at, point, at.distanceTo(point));
            check(helper, at.distanceTo(point) < 0.6, "the held crate is " + at.distanceTo(point) + " from its hold point");
        });
        LivingEntity[] token = {null};
        float[] healthBefore = {0};
        helper.runAtTickTime(58, () -> {
            Entity made = BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
            check(helper, made instanceof LivingEntity, "could not create a Token");
            // Far enough that it cannot walk into the held crate before the throw.
            made.moveTo(min.getX() + 12.5, min.getY(), min.getZ() + 2.5, 90f, 0f);
            level.addFreshEntity(made);
            token[0] = (LivingEntity) made;
        });
        helper.runAtTickTime(59, () -> {
            aim[0] = token[0].getBoundingBox().getCenter();
            healthBefore[0] = token[0].getHealth();
        });
        helper.runAtTickTime(62, () -> {
            // Over its head: the crate drops on the way, and one aimed at a small enemy's middle skids along the floor first.
            aim[0] = token[0].position().add(0.0, 1.5, 0.0);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, aim[0]);
            check(helper, GrabController.launch(player), "launch found nothing held");
            check(helper, GrabController.held(player) == null, "the crate is still held after the launch");
        });
        helper.runAtTickTime(63, () -> KillClaude.LOGGER.info("[smoke] tool use: thrown crate speed {}", SableBridge.velocity(level, crate)));
        helper.runAtTickTime(90, () -> {
            float lost = healthBefore[0] - token[0].getHealth();
            KillClaude.LOGGER.info("[smoke] tool use: token lost {} HP to the crate, {} PHYSICS hits credited to the thrower, last amount {}",
                    lost, physicsHits.get(), physicsDamage[0]);
            check(helper, lost > 0.5f, "the thrown crate did not hurt the Token (lost " + lost + ")");
            check(helper, lost <= PhysicsTuning.DAMAGE_CAP_ENEMY + 0.01, "the crate took " + lost + " HP, over the cap");
            check(helper, physicsHits.get() >= 1, "the hit was not credited to the thrower as a PHYSICS hit");
            token[0].discard();
            PhysicsRegistry.remove(level, owner);
        });

        UUID[] iron = {null}, pushed = {null};
        helper.runAtTickTime(95, () -> iron[0] = block(level, min.offset(5, 0, 2), Blocks.IRON_BLOCK, owner));
        helper.runAtTickTime(105, () -> {
            aim[0] = SableBridge.position(level, iron[0]);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, aim[0]);
            double mass = SableBridge.mass(level, iron[0]);
            boolean grabbed = GrabController.grab(player);
            KillClaude.LOGGER.info("[smoke] tool use: iron block mass {}, grabbed {}", mass, grabbed);
            check(helper, mass > PhysicsTuning.DRAG_MASS, "an iron block weighs " + mass + ", not over the drag limit: pick a heavier test block");
            check(helper, !grabbed, "Tool Use grabbed an iron block alone");
            PhysicsRegistry.remove(level, owner);
        });

        double[] startX = {0};
        helper.runAtTickTime(110, () -> pushed[0] = block(level, min.offset(4, 0, 2), com.killclaude.rooms.block.RoomBlocks.PUSH_CRATE.get(), owner));
        helper.runAtTickTime(125, () -> startX[0] = SableBridge.position(level, pushed[0]).x);
        // Walk at the crate: 0.12 blocks a tick, a slow walk, until the player's front is where the crate's face was.
        for (int tick = 126; tick <= 146; tick++) helper.runAtTickTime(tick, () -> stand[0] = stand[0].add(0.12, 0.0, 0.0));
        double[] let = {0, 0};
        helper.runAtTickTime(147, () -> {
            let[0] = SableBridge.position(level, pushed[0]).x;
            let[1] = SableBridge.velocity(level, pushed[0]).x;
        });
        helper.runAtTickTime(175, () -> {
            double moved = SableBridge.position(level, pushed[0]).x - startX[0], slid = SableBridge.position(level, pushed[0]).x - let[0];
            KillClaude.LOGGER.info("[smoke] player push: the crate went {} blocks, {} of them after the player stopped (then {} blocks/s), mass {}, player at x {}",
                    moved, slid, let[1], SableBridge.mass(level, pushed[0]), stand[0].x - min.getX());
            check(helper, moved > 0.3, "walking into a crate moved it only " + moved);
            check(helper, slid < 1.0, "the crate slid on for " + slid + " blocks after the player stopped");
            PhysicsRegistry.remove(level, owner);
            server.getPlayerList().remove(player);
            keepLoaded(level, min, false);
            helper.succeed();
        });
    }

    private static UUID block(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.Block block, String owner) {
        level.setBlock(pos, block.defaultBlockState(), 3);
        return PhysicsRegistry.track(level, owner, SableBridge.assemble(level, pos, pos, pos, null));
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
        if (ok) return;
        // The test server's summary names the failed test but not why.
        KillClaude.LOGGER.error("[smoke] FAIL {}", message);
        helper.fail(message);
    }

    /**
     * Keeps the chunks around a spot loaded. Sable puts a body into storage as soon as its chunk
     * unloads, and the test server only loads the chunks its structures stand in.
     */
    private static void keepLoaded(ServerLevel level, BlockPos centre, boolean loaded) {
        int cx = centre.getX() >> 4, cz = centre.getZ() >> 4;
        // The test server ticks flat out, faster than chunks generate: load a wider ring first, so the
        // forced chunks are entity-ticking at once (as combatSlice does for the arena).
        for (int x = cx - 3; x <= cx + 3; x++) {
            for (int z = cz - 3; z <= cz + 3; z++) {
                if (loaded) level.getChunk(x, z);
            }
        }
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) level.setChunkForced(x, z, loaded);
        }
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
