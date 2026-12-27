package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunModule;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.spell.SpellItems;
import com.killclaude.combat.spell.SpellItems.SpellbookItem;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.Spells;
import com.killclaude.combat.summon.CompanionWolf;
import com.killclaude.combat.summon.SummonModule;
import com.killclaude.combat.summon.SummonTuning;
import com.killclaude.combat.thrown.ChakramEntity;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.run.kits.StartingSet;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Checks for the arsenal slice (docs/m1b/arsenal.md): the gun lock, the gun builds, the Chakram, a
 * grenade, spells and the starting sets. Runs in the overworld test level, outside a combat zone:
 * item hooks are called directly, as {@code ActionServer} would after a validated input.
 */
@GameTestHolder(KillClaude.MODID)
public final class ArsenalGameTests {
    private ArsenalGameTests() {}

    private static final String BATCH = "arsenal";

    /** Every build bakes, carries its id, rarity and exact modifier list; Iron's Arms reads the slots back. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void gunBuildsBake(GameTestHelper helper) {
        List<GunBuild> builds = GunBuilds.all();
        check(helper, builds.size() == 41, "expected 41 builds, got " + builds.size());
        Set<String> names = new HashSet<>();
        for (GunBuild build : builds) {
            check(helper, names.add(build.id()), "duplicate build " + build.id());
            ItemStack gun = GunBuilds.create(build);
            check(helper, !gun.isEmpty(), "build " + build.id() + " made no stack");
            check(helper, build.id().equals(gun.get(GunModule.GUN_BUILD.get())), build.id() + ": no build component");
            check(helper, ArtificeBridge.bakedModifiers(gun).equals(build.modifiers()),
                    build.id() + ": baked " + ArtificeBridge.bakedModifiers(gun) + " != " + build.modifiers());
            check(helper, gun.getRarity() == build.tier().rarity(), build.id() + ": rarity " + gun.getRarity());
            check(helper, ArtificeBridge.magazineCount(gun) > 0, build.id() + ": empty magazine");
        }
        helper.succeed();
    }

    /** G never opens, for a plain gun or a build, in a zone or out. Goes through the mixin. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void gunModifierLock(GameTestHelper helper) {
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.setItemInHand(InteractionHand.MAIN_HAND, GunKit.gun(GunTuning.SIX_SHOOTER));
        ArtificeBridge.pressModifierKeyForTest(player);
        check(helper, !ArtificeBridge.isModifierMenuOpen(player), "plain gun outside a zone: menu opened, the lock mixin did not apply");
        player.closeContainer();

        player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("live_wire"));
        ArtificeBridge.pressModifierKeyForTest(player);
        check(helper, !ArtificeBridge.isModifierMenuOpen(player), "build: menu opened, the lock mixin did not apply");

        // In a combat zone even a plain gun is locked.
        ServerLevel arena = arena(helper);
        player.teleportTo(arena, 0.5, 108, 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        player.setItemInHand(InteractionHand.MAIN_HAND, GunKit.gun(GunTuning.SIX_SHOOTER));
        ArtificeBridge.pressModifierKeyForTest(player);
        check(helper, !ArtificeBridge.isModifierMenuOpen(player), "plain gun in a zone: menu opened");
        leave(player);
        helper.succeed();
    }

    /** Thrown at a wall past a Token: it hits, ricochets, comes back and is caught. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void chakramRicochetsAndReturns(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 86, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 8f); // facing +Z, aimed a little down
        player.hasChangedDimension();
        // A wall 10 blocks ahead, a Token 5 ahead.
        for (int x = -3; x <= 3; x++) {
            for (int y = 1; y <= 4; y++) level.setBlock(base.offset(x, y, 10), Blocks.STONE.defaultBlockState(), 3);
        }
        LivingEntity token = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, 5)));
        float startHp = token.getHealth();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ThrownModule.CHAKRAM.get()));
        ThrownModule.CHAKRAM.get().press(player, player.getMainHandItem(), false);
        check(helper, !level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(40)).isEmpty(), "no chakram in flight");

        int[] maxBounces = {0};
        helper.onEachTick(() -> {
            if (!player.isRemoved()) player.doTick();
            for (Entity e : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(40))) {
                maxBounces[0] = Math.max(maxBounces[0], ((ChakramEntity) e).bounces());
            }
        });
        helper.runAtTickTime(160, () -> {
            KillClaude.LOGGER.info("[arsenal] chakram: token hp {} -> {}, bounces {}", startHp, token.getHealth(), maxBounces[0]);
            for (ChakramEntity c : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(40))) {
                KillClaude.LOGGER.info("[arsenal] chakram left at {} vel {} returning {} age {} player at {}", c.position(),
                        c.getDeltaMovement(), c.isReturning(), c.tickCount, player.position());
            }
            check(helper, token.getHealth() < startHp || !token.isAlive(), "token not hit (hp " + token.getHealth() + ")");
            check(helper, maxBounces[0] >= 1, "chakram never bounced");
            check(helper, level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(40)).isEmpty(), "chakram never came back");
            check(helper, !player.getCooldowns().isOnCooldown(ThrownModule.CHAKRAM.get()), "still on cooldown after the catch");
            token.discard();
            leave(player);
            helper.succeed();
        });
    }

    /**
     * Playtest bug: a Chakram that hit a Sable body jumped into the body's far-away plot, stopped
     * ticking and could never be thrown again. It must bounce off the body like a wall and come back.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void chakramBouncesOffSableBody(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 70, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 2f);
        player.hasChangedDimension();
        BlockPos min = base.offset(-3, 1, 8), max = base.offset(3, 4, 8);
        for (BlockPos p : BlockPos.betweenClosed(min, max)) level.setBlock(p, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        UUID body = com.killclaude.physics.SableBridge.assemble(level, min, max, min, "kc_test_chakram_wall");
        check(helper, body != null, "Sable assembled no wall");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ThrownModule.CHAKRAM.get()));
        helper.runAtTickTime(5, () -> ThrownModule.CHAKRAM.get().press(player, player.getMainHandItem(), false));
        int[] maxBounces = {0};
        boolean[] strayed = {false};
        helper.onEachTick(() -> {
            if (!player.isRemoved()) player.doTick();
            for (ChakramEntity c : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(200))) {
                maxBounces[0] = Math.max(maxBounces[0], c.bounces());
                if (c.distanceTo(player) > 40) strayed[0] = true;
            }
        });
        helper.runAtTickTime(150, () -> {
            KillClaude.LOGGER.info("[arsenal] chakram vs sable: bounces {}, strayed {}", maxBounces[0], strayed[0]);
            com.killclaude.physics.SableBridge.removeNamed(level, "kc_test_chakram_wall");
            check(helper, !strayed[0], "the chakram flew off into the body's plot");
            check(helper, maxBounces[0] >= 1, "the chakram never bounced off the body");
            check(helper, level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(200)).isEmpty(), "the chakram never came back");
            check(helper, !player.getCooldowns().isOnCooldown(ThrownModule.CHAKRAM.get()), "still on cooldown after the catch");
            leave(player);
            helper.succeed();
        });
    }

    /** Recalled, then LMB as it enters the catch window: caught and rethrown at once, no recovery. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void chakramPerfectCatch(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 78, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        ItemStack stack = new ItemStack(ThrownModule.CHAKRAM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        ThrownModule.CHAKRAM.get().press(player, stack, false);
        Set<Integer> seen = new HashSet<>();
        boolean[] pressed = {false};
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (!player.isRemoved()) player.doTick();
            tick[0]++;
            if (tick[0] == 5) ThrownModule.CHAKRAM.get().press(player, stack, true); // recall
            for (ChakramEntity c : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(30, 3, 30))) {
                seen.add(c.getId());
                if (!pressed[0] && c.inCatchWindow()) {
                    pressed[0] = true;
                    ThrownModule.CHAKRAM.get().press(player, stack, false);
                }
            }
        });
        helper.runAtTickTime(40, () -> {
            check(helper, pressed[0], "the recalled chakram never entered the catch window");
            check(helper, seen.size() >= 2, "no rethrow after the Perfect catch (chakrams seen: " + seen.size() + ")");
            check(helper, !player.getCooldowns().isOnCooldown(ThrownModule.CHAKRAM.get()), "a Perfect catch left a cooldown");
            for (ChakramEntity c : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(30, 3, 30))) c.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** Thrown at a side wall at an angle: the bounce steers it into a Token the plain reflection would miss. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void chakramBankShotAssist(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 70, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        // yaw -30: heading +X/+Z at 30 degrees off +Z, into a wall at x+5.
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), -30f, 0f);
        player.hasChangedDimension();
        for (int z = 0; z <= 15; z++) {
            for (int y = 1; y <= 4; y++) level.setBlock(base.offset(5, y, z), Blocks.STONE.defaultBlockState(), 3);
        }
        // The plain reflection passes about 3 blocks to the side of this Token.
        LivingEntity token = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, 12)));
        float startHp = token.getHealth();
        ItemStack stack = new ItemStack(ThrownModule.CHAKRAM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        ThrownModule.CHAKRAM.get().press(player, stack, false);
        int[] maxBounces = {0};
        boolean[] hitOutbound = {false};
        helper.onEachTick(() -> {
            if (!player.isRemoved()) player.doTick();
            for (ChakramEntity c : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(30, 3, 30))) {
                if (c.isReturning()) continue;
                maxBounces[0] = Math.max(maxBounces[0], c.bounces());
                // The way back passes the Token too; only an outbound (banked) hit counts.
                if (token.getHealth() < startHp || !token.isAlive()) hitOutbound[0] = true;
            }
        });
        helper.runAtTickTime(20, () -> {
            KillClaude.LOGGER.info("[arsenal] bank shot: token hp {} -> {}, bounces {}", startHp, token.getHealth(), maxBounces[0]);
            check(helper, maxBounces[0] >= 1, "chakram never bounced off the side wall");
            check(helper, hitOutbound[0], "bank shot missed the Token (hp " + token.getHealth() + ")");
            for (ChakramEntity c : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(30, 3, 30))) c.discard();
            token.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** A Hard Reset dropped at a Token's feet explodes on its fuse and hurts it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void grenadeExplodes(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 94, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 60f); // looking down
        LivingEntity token = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, 2)));
        float startHp = token.getHealth();
        ItemStack stack = new ItemStack(ThrownModule.HARD_RESET.get(), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        ThrownModule.HARD_RESET.get().press(player, stack, true);
        check(helper, player.getMainHandItem().getCount() == 2, "grenade not used up");
        helper.runAtTickTime(70, () -> {
            check(helper, token.getHealth() < startHp || !token.isAlive(), "token not hurt by the grenade (hp " + token.getHealth() + ")");
            token.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** Spark hits a Token; a book spends and refills a charge; Interrupt deletes enemy shots. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void spellsWork(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 102, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        LivingEntity token = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, 6)));
        float startHp = token.getHealth();

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SpellModule.SPARK_WAND.get()));
        SpellModule.SPARK_WAND.get().press(player, player.getMainHandItem(), false);
        check(helper, player.getCooldowns().isOnCooldown(SpellModule.SPARK_WAND.get()), "wand has no cooldown after a cast");

        ItemStack book = new ItemStack(SpellModule.BOOK_OF_COLD_STORAGE.get());
        check(helper, SpellbookItem.charges(book) == 1, "new book should be full");
        player.setItemInHand(InteractionHand.MAIN_HAND, book);
        SpellModule.BOOK_OF_COLD_STORAGE.get().press(player, book, false);
        check(helper, SpellbookItem.charges(book) == 0, "book did not spend a charge");
        player.getInventory().add(book.copy());
        check(helper, SpellModule.refillBooks(player) >= 1, "refill found no empty book");

        for (int i = 0; i < 3; i++) {
            EnemyProjectiles.spawn(level, null, Vec3.atCenterOf(base.offset(i - 1, 2, 8)), new Vec3(0, 0, -1), 6,
                    ProjectileColor.ORANGE, 1f, KcIds.id("test"), 200);
        }
        helper.runAtTickTime(20, () -> {
            check(helper, token.getHealth() < startHp || !token.isAlive(), "spark missed the token (hp " + token.getHealth() + ")");
            int deleted = Spells.interrupt(player);
            check(helper, deleted >= 1, "interrupt deleted nothing");
            check(helper, level.getEntities((Entity) null, new AABB(base).inflate(40), e -> e instanceof KcEnemyProjectile).isEmpty(),
                    "enemy shots left after interrupt");
            token.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** The wands' big spells: Thunderstrike hurts, one press spends it, Ice Wave holds what it hits, and a black hole pulls. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 160)
    public static void bigSpellsWork(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(20, 102, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        net.minecraft.world.entity.Mob target = com.killclaude.enemy.EnemyEntities.SPINNER.get().create(level);
        target.moveTo(Vec3.atBottomCenterOf(base.offset(0, 1, 6)));
        target.setNoAi(true);
        level.addFreshEntity(target);
        float[] hp = {target.getHealth()};

        ItemStack wand = new ItemStack(SpellModule.SPARK_WAND.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);
        check(helper, SpellItems.left(wand, level.getGameTime()) == 0, "a new wand should be ready");
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        SpellModule.SPARK_WAND.get().press(player, wand, true);
        SpellItems.Recharge first = wand.get(SpellModule.RECHARGE.get());
        check(helper, first != null, "Thunderstrike did not start its recharge");
        SpellModule.SPARK_WAND.get().press(player, wand, true);
        check(helper, first.equals(wand.get(SpellModule.RECHARGE.get())), "a wand cast its big spell twice");
        SpellItems.speedUp(wand, first.total());
        check(helper, SpellItems.left(wand, level.getGameTime()) == 0, "speeding the recharge up did not finish it");

        helper.runAtTickTime(20, () -> {
            check(helper, target.getHealth() < hp[0], "Thunderstrike missed");
            hp[0] = target.getHealth();
            ItemStack frost = new ItemStack(SpellModule.FROST_WAND.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, frost);
            SpellModule.FROST_WAND.get().press(player, frost, true);
        });
        helper.runAtTickTime(45, () -> {
            check(helper, target.getHealth() < hp[0], "Ice Wave missed");
            check(helper, target.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "Ice Wave did not slow");
            target.discard();
            LivingEntity token = token(level, Vec3.atBottomCenterOf(base.offset(4, 1, 8)));
            ((Mob) token).setNoAi(false); // without AI it would not move at all, pulled or not
            ItemStack book = new ItemStack(SpellModule.BOOK_OF_GARBAGE_COLLECTION.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, book);
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atBottomCenterOf(base.offset(0, 1, 8)));
            SpellModule.BOOK_OF_GARBAGE_COLLECTION.get().press(player, book, false);
            helper.runAfterDelay(30, () -> {
                Vec3 hole = Vec3.atBottomCenterOf(base.offset(0, 1, 8));
                check(helper, !token.isAlive() || token.position().distanceTo(hole) < 2.5, "the black hole did not pull: " + token.position().distanceTo(hole));
                token.discard();
                leave(player);
                helper.succeed();
            });
        });
    }

    /** Every starting set is one weapon (plus a scroll for the Wand set) and a Scroll of Interrupt, with some bread; only the Revolver brings bullets. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void startingSets(GameTestHelper helper) {
        for (StartingSet set : StartingSet.values()) {
            List<ItemStack> items = new java.util.ArrayList<>(set.startingItems());
            int bullets = items.stream().filter(GunKit::isBullet).mapToInt(ItemStack::getCount).sum();
            check(helper, bullets == (set == StartingSet.REVOLVER ? GunTuning.STARTING_BULLETS : 0), set.id() + ": " + bullets + " bullets");
            items.removeIf(GunKit::isBullet);
            check(helper, items.removeIf(s -> s.is(net.minecraft.world.item.Items.BREAD) && s.getCount() == StartingSet.BREAD), set.id() + ": no food");
            check(helper, items.size() >= 2 && items.size() <= 3, set.id() + ": " + items.size() + " items");
            check(helper, items.get(items.size() - 1).is(SpellModule.SCROLL_OF_INTERRUPT.get()), set.id() + ": no Interrupt last");
        }
        check(helper, StartingSet.byId("gunslinger") == StartingSet.REVOLVER, "legacy id gunslinger");
        check(helper, BuiltInRegistries.ITEM.getKey(StartingSet.BLADE.startingItems().get(0).getItem()).equals(KcIds.BLADE), "blade set");
        helper.succeed();
    }

    // --- Summoner (arsenal §4b). Floors in the x-16 column.

    /** Three whistles leave two wolves (the oldest replaced); they all vanish when the owner leaves the zone. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void summonCapAndExit(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 78, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        ItemStack whistle = new ItemStack(SummonModule.WOLF_WHISTLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, whistle);
        List<CompanionWolf> made = new java.util.ArrayList<>();
        for (int i = 0; i < 3; i++) {
            player.getCooldowns().removeCooldown(whistle.getItem());
            SummonModule.WOLF_WHISTLE.get().press(player, whistle, false);
            made.add(SummonModule.live(player).peekLast());
        }
        check(helper, SummonModule.live(player).size() == SummonTuning.CAP, "live wolves " + SummonModule.live(player).size());
        check(helper, made.get(0).isRemoved(), "the oldest wolf was not replaced at the cap");
        check(helper, !made.get(1).isRemoved() && !made.get(2).isRemoved(), "a newer wolf was removed");
        check(helper, player.getCooldowns().isOnCooldown(whistle.getItem()), "no whistle cooldown");
        helper.runAtTickTime(5, () -> {
            // The owner dies: every companion must remove itself on its next tick. (Logout is covered by
            // companionsAreAllies; a fake player can't change dimension on the test server.)
            player.setHealth(0f);
        });
        helper.runAtTickTime(12, () -> {
            check(helper, level.getEntitiesOfClass(CompanionWolf.class, new AABB(base).inflate(24, 3, 24)).isEmpty(),
                    "companions outlived their owner");
            check(helper, SummonModule.live(player).isEmpty(), "live list not cleared");
            leave(player);
            helper.succeed();
        });
    }

    /** Whipping the far Token tags it: the wolf runs past the near Token and bites the tagged one, through the pipeline. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 140)
    public static void whipTagsForWolf(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 86, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        // Near Token beside the player; tagged Token 4 blocks ahead.
        LivingEntity near = token(level, Vec3.atBottomCenterOf(base.offset(-3, 1, 1)));
        LivingEntity far = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, 4)));
        float nearHp = near.getHealth(), farHp = far.getHealth();
        ItemStack whistle = new ItemStack(SummonModule.WOLF_WHISTLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, whistle);
        SummonModule.WOLF_WHISTLE.get().press(player, whistle, false);
        CompanionWolf wolf = SummonModule.live(player).peekLast();
        check(helper, wolf != null, "no wolf summoned");
        wolf.moveTo(base.getX() - 2.5, base.getY() + 1, base.getZ() + 0.5); // start next to the near Token

        ItemStack whip = new ItemStack(SummonModule.TAGGING_WHIP.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, whip);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, far.getBoundingBox().getCenter());
        SummonModule.TAGGING_WHIP.get().press(player, whip, false);
        check(helper, SummonModule.tagged(player) == far, "the whip did not tag the Token ahead");
        float afterWhip = far.getHealth();
        boolean[] nearFirst = {false};
        helper.onEachTick(() -> {
            // Once the tagged Token is dead the wolf may move on; before that, the near one must be untouched.
            if (far.isAlive() && near.getHealth() < nearHp) nearFirst[0] = true;
        });
        check(helper, afterWhip < farHp, "the whip did no damage");
        helper.runAtTickTime(80, () -> {
            KillClaude.LOGGER.info("[arsenal] whip+wolf: far {} -> {} -> {}, near {} -> {}", farHp, afterWhip, far.getHealth(),
                    nearHp, near.getHealth());
            check(helper, far.getHealth() < afterWhip || !far.isAlive(), "the wolf never bit the tagged Token");
            check(helper, !nearFirst[0], "the wolf bit the untagged Token while the tagged one was alive");
            check(helper, !wolf.isRemoved(), "the wolf vanished while its owner was in the zone");
            near.discard();
            far.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** Player attacks never hit a companion. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void companionsAreAllies(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 94, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        ItemStack whistle = new ItemStack(SummonModule.WOLF_WHISTLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, whistle);
        SummonModule.WOLF_WHISTLE.get().press(player, whistle, false);
        CompanionWolf wolf = SummonModule.live(player).peekLast();
        check(helper, !com.killclaude.combat.weapon.KitTargeting.isValidTarget(player, wolf), "a companion is a valid player target");
        leave(player);
        helper.runAtTickTime(3, () -> {
            check(helper, wolf.isRemoved(), "companion outlived its owner logging out");
            helper.succeed();
        });
    }

    // --- helpers --------------------------------------------------------------------------------

    /**
     * A 15x24 stone floor in the arena dimension (a combat zone: pipeline damage only lands there; on the
     * test server it is the Nether stand-in), clear air above it, chunks kept loaded. It must sit inside
     * the arena's bounds ({@code ArenaLayout.inBounds}) or the player is put back on the arena spawn.
     */
    static BlockPos floor(GameTestHelper helper, BlockPos base) {
        ServerLevel level = arena(helper);
        int cx = base.getX() >> 4, cz = base.getZ() >> 4;
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) level.getChunk(x, z);
        }
        // Wide enough that a returning chakram that overshoots the player stays in ticking chunks.
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) level.setChunkForced(x, z, true);
        }
        for (int x = -7; x <= 7; x++) {
            for (int z = -6; z <= 18; z++) {
                level.setBlock(base.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 3);
                for (int y = 1; y <= 6; y++) level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        return base;
    }

    static ServerLevel arena(GameTestHelper helper) {
        ServerLevel arena = helper.getLevel().getServer().getLevel(KcIds.ARENA);
        if (arena == null) throw new IllegalStateException("no arena dimension " + KcIds.ARENA.location());
        return arena;
    }

    static LivingEntity token(ServerLevel level, Vec3 at) {
        Entity e = BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
        if (!(e instanceof LivingEntity living)) throw new IllegalStateException("no Token");
        e.moveTo(at.x, at.y, at.z, 180f, 0f);
        if (e instanceof Mob mob) mob.setNoAi(true);
        level.addFreshEntity(e);
        return living;
    }

    static void check(GameTestHelper helper, boolean ok, String message) {
        if (ok) return;
        KillClaude.LOGGER.error("[arsenal] FAIL {}", message);
        helper.fail(message);
    }

    static void leave(ServerPlayer player) {
        player.getServer().getPlayerList().remove(player);
    }

    static ServerPlayer fakePlayer(ServerLevel level) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "kc-arsenal");
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }
}
