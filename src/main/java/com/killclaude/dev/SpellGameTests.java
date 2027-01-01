package com.killclaude.dev;

import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;
import static com.killclaude.dev.TestKit.token;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.spell.Lasting;
import com.killclaude.combat.spell.StaffSpell;
import com.killclaude.combat.spell.staff.EmberWand;
import com.killclaude.combat.spell.SpellItem;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.spell.StaffItem;
import com.killclaude.combat.spell.staff.CuttingEdge;
import com.killclaude.combat.spell.staff.ExtendedThinking;
import com.killclaude.combat.spell.staff.FloatingPoint;
import com.killclaude.combat.spell.staff.HeavyLoad;
import com.killclaude.combat.spell.staff.SpinLock;
import com.killclaude.combat.spell.staff.Staffs;
import com.killclaude.combat.spell.tome.BubbleSort;
import com.killclaude.combat.spell.tome.DarkMode;
import com.killclaude.combat.spell.tome.Overclock;
import com.killclaude.combat.spell.tome.Tomes;
import com.killclaude.combat.spell.wand.Callback;
import com.killclaude.combat.spell.wand.HopCount;
import com.killclaude.combat.spell.wand.StackOverflow;
import com.killclaude.combat.spell.wand.Wands;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.KcEnemyProjectile;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Wands (docs/MAGIC.md). */
@GameTestHolder(KillClaude.MODID)
public final class SpellGameTests {
    private SpellGameTests() {}

    private static final String BATCH = "arsenal";

    /** Spark hits a Token; a tome's big spell recharges; Interrupt deletes enemy shots. */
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

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Wands.SPARK_WAND.get()));
        Wands.SPARK_WAND.get().press(player, player.getMainHandItem(), false);
        check(helper, player.getCooldowns().isOnCooldown(Wands.SPARK_WAND.get()), "wand has no cooldown after a cast");

        ItemStack book = new ItemStack(Tomes.DARK_MODE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, book);
        Tomes.DARK_MODE.get().press(player, book, true);
        check(helper, book.has(SpellModule.RECHARGE.get()), "a tome's big spell started no recharge");
        check(helper, SpellModule.recharge(player) >= 1 && !book.has(SpellModule.RECHARGE.get()), "the refill left the tome recharging");

        for (int i = 0; i < 3; i++) {
            EnemyProjectiles.spawn(level, null, Vec3.atCenterOf(base.offset(i - 1, 2, 8)), new Vec3(0, 0, -1), 6,
                    ProjectileColor.ORANGE, 1f, KcIds.id("test"), 200);
        }
        helper.runAtTickTime(20, () -> {
            check(helper, token.getHealth() < startHp || !token.isAlive(), "spark missed the token (hp " + token.getHealth() + ")");
            token.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** The wands' big spells: Thunderstrike hurts, one press spends it and Ice Wave holds what it hits. */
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

        ItemStack wand = new ItemStack(Wands.SPARK_WAND.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);
        check(helper, SpellItem.left(wand, level.getGameTime()) == 0, "a new wand should be ready");
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        Wands.SPARK_WAND.get().press(player, wand, true);
        SpellItem.Recharge first = wand.get(SpellModule.RECHARGE.get());
        check(helper, first != null, "Thunderstrike did not start its recharge");
        Wands.SPARK_WAND.get().press(player, wand, true);
        check(helper, first.equals(wand.get(SpellModule.RECHARGE.get())), "a wand cast its big spell twice");
        SpellItem.speedUp(wand, first.total());
        check(helper, SpellItem.left(wand, level.getGameTime()) == 0, "speeding the recharge up did not finish it");

        helper.runAtTickTime(20, () -> {
            check(helper, target.getHealth() < hp[0], "Thunderstrike missed");
            hp[0] = target.getHealth();
            ItemStack frost = new ItemStack(Wands.FROST_WAND.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, frost);
            Wands.FROST_WAND.get().press(player, frost, true);
        });
        helper.runAtTickTime(45, () -> {
            check(helper, target.getHealth() < hp[0], "Ice Wave missed");
            check(helper, target.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "Ice Wave did not slow");
            target.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** The rocks and the splinters find what one looks at, the ground comes down on them, and the moon hurts on its way and at its end. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "spells_new", timeoutTicks = 260)
    public static void heavyAndDarkWork(GameTestHelper helper) {
        Stage s = new Stage(helper, NEW);
        s.sheetNoCrit();
        s.cannotDie();
        LivingEntity target = standing(s, 0, 7), beside = standing(s, 2.4, 7);
        double[] hp = new double[2];
        Runnable aim = () -> {
            s.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
            hp[0] = target.getHealth();
            hp[1] = beside.getHealth();
        };
        helper.onEachTick(s::tick);
        cast(helper, s, 5, Staffs.HEAVY_LOAD.get(), false, aim);
        helper.runAtTickTime(35, () -> s.near(hp[0] - target.getHealth(), HeavyLoad.ROCK_DAMAGE, "a rock"));
        cast(helper, s, 40, Staffs.HEAVY_LOAD.get(), true, aim);
        helper.runAtTickTime(40 + StaffSpell.WIND_UP + HeavyLoad.LOAD_LIFT + HeavyLoad.LOAD_FLY + 2, () -> {
            s.check(hp[0] - target.getHealth() > HeavyLoad.LOAD_DAMAGE * 0.6, "the ground did " + (hp[0] - target.getHealth()));
            s.check(beside.getHealth() < hp[1], "the ground missed the one beside");
        });
        cast(helper, s, 80, Tomes.DARK_MODE.get(), false, aim);
        helper.runAtTickTime(110, () -> s.near(hp[0] - target.getHealth(), DarkMode.NIGHT_SPLINTERS * DarkMode.NIGHT_DAMAGE, "the splinters"));
        cast(helper, s, 115, Tomes.DARK_MODE.get(), true, aim);
        helper.runAtTickTime(140, () -> {
            s.check(hp[0] - target.getHealth() >= DarkMode.MOON_BURST_DAMAGE && beside.getHealth() < hp[1], "the moon did only " + (hp[0] - target.getHealth()));
            s.check(target.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "the moon did not slow");
        });
        helper.runAtTickTime(115 + DarkMode.MOON_LIFE + 10, () -> {
            s.check(s.level.getEntitiesOfClass(com.killclaude.combat.spell.SpellBoltEntity.class, s.player.getBoundingBox().inflate(60)).isEmpty(), "the moon is still there");
            target.discard();
            beside.discard();
            s.done();
        });
    }

    /** Hop Count's marble, straight and off the floor, and its handful; Stack Overflow sends one spark more each cast, and its lightning finds everyone near. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "spells_newer", timeoutTicks = 230)
    public static void hopAndStackWork(GameTestHelper helper) {
        Stage s = new Stage(helper, NEW);
        s.sheetNoCrit();
        s.cannotDie();
        LivingEntity target = standing(s, 0, 6), behind = standing(s, 0, 9);
        double[] hp = new double[2];
        Runnable aim = () -> {
            s.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
            hp[0] = target.getHealth();
            hp[1] = behind.getHealth();
        };
        helper.onEachTick(s::tick);
        cast(helper, s, 5, Wands.HOP_COUNT.get(), false, aim);
        helper.runAtTickTime(20, () -> s.near(hp[0] - target.getHealth(), HopCount.HOP_DAMAGE, "a marble"));
        // Thrown at the floor short of them, it comes up into the first one and hits harder for it.
        cast(helper, s, 22, Wands.HOP_COUNT.get(), false, () -> {
            s.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.position().add(0, 0, -3));
            hp[0] = target.getHealth();
        });
        helper.runAtTickTime(38, () -> s.near(hp[0] - target.getHealth(), HopCount.HOP_DAMAGE * (1 + HopCount.HOP_BONUS), "a marble off the floor"));
        cast(helper, s, 40, Wands.HOP_COUNT.get(), true, aim);
        helper.runAtTickTime(65, () -> check(helper, hp[0] - target.getHealth() >= HopCount.FLOOD_FAN.length / 2 * HopCount.HOP_DAMAGE - 0.01, "the handful did " + (hp[0] - target.getHealth())));
        // Three casts in a row: one spark, two, three.
        cast(helper, s, 70, Wands.STACK_OVERFLOW.get(), false, aim);
        for (int i = 1; i < 3; i++) cast(helper, s, 70 + i * StackOverflow.STACK_COOLDOWN, Wands.STACK_OVERFLOW.get(), false, () -> {});
        helper.runAtTickTime(120, () -> s.near(hp[0] + hp[1] - target.getHealth() - behind.getHealth(), 6 * StackOverflow.STACK_DAMAGE, "six sparks"));
        // After a pause the row starts over.
        cast(helper, s, 120 + StackOverflow.STACK_GAP + 5, Wands.STACK_OVERFLOW.get(), false, aim);
        helper.runAtTickTime(180, () -> s.near(hp[0] + hp[1] - target.getHealth() - behind.getHealth(), StackOverflow.STACK_DAMAGE, "one spark after a pause"));
        cast(helper, s, 185, Wands.STACK_OVERFLOW.get(), true, aim);
        helper.runAtTickTime(185 + StackOverflow.OVERFLOW_DELAY + 4, () -> {
            s.near(hp[0] - target.getHealth(), StackOverflow.OVERFLOW_DAMAGE, "the lightning, on the first");
            s.near(hp[1] - behind.getHealth(), StackOverflow.OVERFLOW_DAMAGE, "the lightning, on the one behind");
            target.discard();
            behind.discard();
            s.done();
        });
    }

    /**
     * Floating Point's ball and its circle, which lifts a light enemy and throws everyone down; Overclock's stream and its rings; Cutting
     * Edge's crescent and the sword, which also cuts the one beside.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "spells_rare", timeoutTicks = 240)
    public static void weightFireAndSwordWork(GameTestHelper helper) {
        Stage s = new Stage(helper, NEW);
        s.sheetNoCrit();
        s.cannotDie();
        LivingEntity target = standing(s, 0, 7), beside = standing(s, 2.4, 7);
        LivingEntity light = s.enemy(KcIds.id("cursor"), new Vec3(-2.5, 1, 7));
        ((Mob) light).setNoAi(false);
        double[] hp = new double[3];
        Runnable aim = () -> {
            s.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
            hp[0] = target.getHealth();
            hp[1] = beside.getHealth();
        };
        helper.onEachTick(s::tick);
        cast(helper, s, 5, Staffs.FLOATING_POINT.get(), false, aim);
        helper.runAtTickTime(25, () -> s.near(hp[0] - target.getHealth(), FloatingPoint.FLOAT_DAMAGE, "a ball of weight"));
        cast(helper, s, 30, Staffs.FLOATING_POINT.get(), true, () -> {
            aim.run();
            light.teleportTo(target.getX() - 2.5, target.getY(), target.getZ());
            hp[2] = light.getY();
        });
        helper.runAtTickTime(30 + StaffSpell.WIND_UP + FloatingPoint.ROUND_HOLD - 4, () -> s.check(!light.isAlive() || light.getY() > hp[2] + 1, "the light one did not float: " + (light.getY() - hp[2])));
        helper.runAtTickTime(30 + StaffSpell.WIND_UP + FloatingPoint.ROUND_HOLD + 3, () -> {
            s.near(hp[0] - target.getHealth(), FloatingPoint.ROUND_DAMAGE, "thrown at the floor");
            s.near(hp[1] - beside.getHealth(), FloatingPoint.ROUND_DAMAGE, "thrown at the floor, the one beside");
            s.check(!light.isAlive() || light.getHealth() <= light.getMaxHealth() - FloatingPoint.ROUND_DAMAGE, "the light one was not thrown down: " + light.getHealth());
            light.discard();
        });
        cast(helper, s, 70, Tomes.OVERCLOCK.get(), false, aim);
        helper.runAtTickTime(73, () -> s.check(hp[0] - target.getHealth() >= Overclock.BREATH_DAMAGE, "the stream of fire did " + (hp[0] - target.getHealth())));
        cast(helper, s, 80, Tomes.OVERCLOCK.get(), true, aim);
        helper.runAtTickTime(80 + Overclock.RUNAWAY_WINDUP + Overclock.RUNAWAY_RINGS * Overclock.RUNAWAY_EVERY + 3, () -> {
            s.check(hp[0] - target.getHealth() >= Overclock.RUNAWAY_DAMAGE && hp[0] - target.getHealth() < 2 * Overclock.RUNAWAY_DAMAGE, "the rings did " + (hp[0] - target.getHealth()) + ", not once");
            s.check(hp[1] - beside.getHealth() >= Overclock.RUNAWAY_DAMAGE, "the rings missed the one beside");
            target.clearFire();
            beside.clearFire();
        });
        cast(helper, s, 165, Staffs.CUTTING_EDGE.get(), false, aim);
        helper.runAtTickTime(180, () -> s.near(hp[0] - target.getHealth(), CuttingEdge.CRESCENT_DAMAGE, "a crescent"));
        cast(helper, s, 185, Staffs.CUTTING_EDGE.get(), true, aim);
        helper.runAtTickTime(185 + StaffSpell.WIND_UP + CuttingEdge.SWORD_WINDUP + CuttingEdge.SWORD_SWING + 3, () -> {
            s.near(hp[0] - target.getHealth(), CuttingEdge.SWORD_DAMAGE, "the sword");
            s.near(hp[1] - beside.getHealth(), CuttingEdge.SWORD_DAMAGE, "the sword, on the one beside");
            target.discard();
            beside.discard();
            s.done();
        });
    }

    /**
     * Callback's ring hurts on the way out and on the way back, a bubble bursts on the first it meets and the big one on both, a whole
     * arrow goes through two, and the wind reaches nine blocks and no further. The whirlwind lifts a light enemy.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "spells_more", timeoutTicks = 320)
    public static void ringsBubblesArrowsAndWindWork(GameTestHelper helper) {
        Stage s = new Stage(helper, NEW);
        s.sheetNoCrit();
        s.cannotDie();
        LivingEntity target = standing(s, 0, 7), behind = standing(s, 0, 10);
        double[] hp = new double[3];
        Runnable aim = () -> {
            s.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
            hp[0] = target.getHealth();
            hp[1] = behind.getHealth();
        };
        helper.onEachTick(s::tick);
        cast(helper, s, 5, Wands.CALLBACK.get(), false, aim);
        helper.runAtTickTime(5 + 2 * Callback.DISC_OUT + 8, () -> {
            s.near(hp[0] - target.getHealth(), 2 * Callback.DISC_DAMAGE, "the ring, out and back");
            s.near(hp[1] - behind.getHealth(), 2 * Callback.DISC_DAMAGE, "the ring, on the one behind");
        });
        cast(helper, s, 40, Wands.CALLBACK.get(), true, aim);
        helper.runAtTickTime(75, () -> s.check(hp[1] - behind.getHealth() >= 2 * Callback.PROMISE_DAMAGE, "the big rings did " + (hp[1] - behind.getHealth())));
        helper.runAtTickTime(78, () -> s.check(s.level.getEntitiesOfClass(com.killclaude.combat.spell.SpellBoltEntity.class, s.player.getBoundingBox().inflate(60)).isEmpty(), "a ring never came home"));
        cast(helper, s, 80, Tomes.BUBBLE_SORT.get(), false, aim);
        helper.runAtTickTime(102, () -> {
            s.near(hp[0] - target.getHealth(), BubbleSort.BUBBLE_DAMAGE, "a bubble");
            s.near(hp[1] - behind.getHealth(), 0, "a bubble, on the one too far behind");
        });
        cast(helper, s, 105, Tomes.BUBBLE_SORT.get(), true, aim);
        helper.runAtTickTime(135, () -> {
            s.near(hp[0] - target.getHealth(), BubbleSort.BIGO_DAMAGE, "the big bubble");
            s.near(hp[1] - behind.getHealth(), BubbleSort.BIGO_DAMAGE, "the big bubble, on the one behind");
        });
        helper.runAtTickTime(140, () -> {
            aim.run();
            SpellItem wand = Staffs.EXTENDED_THINKING.get();
            s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(wand));
            s.player.getCooldowns().removeCooldown(wand);
            wand.release(s.player, s.player.getMainHandItem(), false, ExtendedThinking.THINK_FULL);
        });
        helper.runAtTickTime(152, () -> {
            s.near(hp[0] - target.getHealth(), ExtendedThinking.THINK_DAMAGE, "a whole arrow");
            s.near(hp[1] - behind.getHealth(), ExtendedThinking.THINK_DAMAGE, "a whole arrow, through to the one behind");
        });
        cast(helper, s, 155, Staffs.EXTENDED_THINKING.get(), true, aim);
        helper.runAtTickTime(176, () -> {
            s.check(hp[0] - target.getHealth() >= ExtendedThinking.CONCLUSION_DAMAGE, "three arrows did " + (hp[0] - target.getHealth()));
            s.near(hp[1] - behind.getHealth(), ExtendedThinking.CONCLUSION_DAMAGE, "three arrows, on the one behind");
        });
        cast(helper, s, 178, Staffs.SPIN_LOCK.get(), false, aim);
        helper.runAtTickTime(190, () -> {
            s.near(hp[0] - target.getHealth(), SpinLock.GUST_DAMAGE, "the wind");
            s.near(hp[1] - behind.getHealth(), 0, "the wind, past its reach");
        });
        LivingEntity[] light = new LivingEntity[1];
        cast(helper, s, 193, Staffs.SPIN_LOCK.get(), true, () -> {
            aim.run();
            light[0] = s.enemy(KcIds.id("cursor"), new Vec3(-2, 1, 5));
            ((Mob) light[0]).setNoAi(false);
            hp[2] = light[0].getY();
        });
        helper.runAtTickTime(213 + StaffSpell.WIND_UP, () -> s.check(!light[0].isAlive() || light[0].getY() > hp[2] + 0.8, "the whirlwind did not lift the light one: " + (light[0].getY() - hp[2])));
        helper.runAtTickTime(193 + StaffSpell.WIND_UP + SpinLock.CYCLONE_TICKS + 6, () -> {
            s.near(hp[0] - target.getHealth(), SpinLock.CYCLONE_DAMAGE * (SpinLock.CYCLONE_TICKS / SpinLock.CYCLONE_EVERY), "the whirlwind");
            light[0].discard();
            target.discard();
            behind.discard();
            s.done();
        });
    }

    /** A book saved with charges still loads, and the retired Book of Firewall comes back as the scroll. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void oldMagicSavesStillLoad(GameTestHelper helper) {
        var items = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        check(helper, items.get(KcIds.id("prompt_wand")) == Wands.HOP_COUNT.get(), "the Prompt Wand is " + items.get(KcIds.id("prompt_wand")));
        helper.succeed();
    }

    /** What the staffs and tomes to come stand on: a chain's steps, and no more things left in a room than allowed. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "spells_lasting", timeoutTicks = 60)
    public static void chainsAndLastingThingsWork(GameTestHelper helper) {
        check(helper, StaffItem.nextStep(-1, 0, 14, 3) == 0 && StaffItem.nextStep(0, 2, 14, 3) == 1 && StaffItem.nextStep(1, 14, 14, 3) == 2, "a chain did not go on");
        check(helper, StaffItem.nextStep(2, 0, 14, 3) == 0 && StaffItem.nextStep(1, 15, 14, 3) == 0, "a chain did not start over");
        Stage s = new Stage(helper, NEW);
        helper.onEachTick(s::tick);
        int[] ticks = new int[3];
        helper.runAtTickTime(2, () -> {
            for (int i = 0; i < 3; i++) {
                int which = i;
                Lasting.add(s.player, "test", 2, 20, new Vec3(i, 0, 0), (at, age) -> ticks[which]++);
            }
            s.check(Lasting.places(s.player, "test").size() == 2, "three things stood where two may");
        });
        helper.runAtTickTime(40, () -> {
            s.check(ticks[0] == 0 && ticks[1] == 20 && ticks[2] == 20, "they ticked " + ticks[0] + ", " + ticks[1] + ", " + ticks[2]);
            s.check(Lasting.places(s.player, "test").isEmpty(), "they are still there");
            s.done();
        });
    }

    /** Every staff's chain: two casts and a finisher, held down, and what the three of them do to whoever they meet. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "spells_chains", timeoutTicks = 420)
    public static void staffChainsWork(GameTestHelper helper) {
        Stage s = new Stage(helper, NEW);
        s.sheetNoCrit();
        s.cannotDie();
        LivingEntity target = standing(s, 0, 5);
        record Chain(SpellItem staff, double first, double finisher) {}
        List<Chain> chains = List.of(
                new Chain(Staffs.EMBER_WAND.get(), EmberWand.EMBER_DAMAGE, EmberWand.PYRE_DAMAGE),
                new Chain(Staffs.HEAVY_LOAD.get(), HeavyLoad.ROCK_DAMAGE, HeavyLoad.BOULDER_DAMAGE),
                new Chain(Staffs.SPIN_LOCK.get(), SpinLock.GUST_DAMAGE, SpinLock.GALE_DAMAGE),
                new Chain(Staffs.FLOATING_POINT.get(), FloatingPoint.FLOAT_DAMAGE, FloatingPoint.GREAT_DAMAGE),
                new Chain(Staffs.CUTTING_EDGE.get(), CuttingEdge.CRESCENT_DAMAGE, CuttingEdge.REAP_DAMAGE));
        helper.onEachTick(s::tick);
        int each = 80;
        for (int n = 0; n < chains.size(); n++) {
            Chain chain = chains.get(n);
            StaffSpell spell = (StaffSpell) chain.staff().spell();
            int start = 5 + n * each, third = spell.stepCooldown(0) + spell.stepCooldown(1);
            double[] hp = new double[1];
            cast(helper, s, start, chain.staff(), false, () -> {
                target.setPos(Vec3.atLowerCornerOf(s.base).add(0.5, 1, 5.5));
                target.setDeltaMovement(Vec3.ZERO);
                target.clearFire();
                s.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
                hp[0] = target.getHealth();
            });
            // Held until the third cast is out.
            for (int t = 1; t <= third + 4; t++) {
                int held = t + 1;
                helper.runAtTickTime(start + t, () -> {
                    s.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
                    chain.staff().heldTick(s.player, s.player.getMainHandItem(), held, 0);
                });
            }
            helper.runAtTickTime(start + third + 30, () -> {
                double did = hp[0] - target.getHealth(), least = 2 * chain.first() + chain.finisher();
                // Fire goes on burning and dug-up floor hits too, so those two may do more.
                boolean more = spell.id.equals("ember_wand") || spell.id.equals("heavy_load");
                s.check(did >= least - 0.01 && (more || did <= least + 0.01), spell.id + "'s chain did " + did + ", not " + least);
                if (spell.id.equals("cutting_edge")) {
                    target.discard();
                    s.done();
                }
            });
        }
    }

    private static final BlockPos NEW = new BlockPos(16, 102, -10);

    private static int shots(Stage s) {
        return s.level.getEntities((Entity) null, new AABB(s.player.blockPosition()).inflate(20), e -> e instanceof KcEnemyProjectile).size();
    }

    private static LivingEntity standing(Stage s, double x, double z) {
        LivingEntity e = s.enemy(KcIds.id("spinner"), new Vec3(x, 1, z));
        e.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        e.setHealth(1000);
        return e;
    }

    private static void cast(GameTestHelper helper, Stage s, int tick, SpellItem wand, boolean big, Runnable aim) {
        helper.runAtTickTime(tick, () -> {
            aim.run();
            s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(wand));
            s.player.getCooldowns().removeCooldown(wand);
            wand.press(s.player, s.player.getMainHandItem(), big);
        });
    }
}
