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
import com.killclaude.combat.spell.SpellItems;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.combat.spell.Spells;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.KcEnemyProjectile;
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

    /** Spark hits a Token; Interrupt, which the Stop Button casts, deletes enemy shots. */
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
        cast(helper, s, 5, SpellModule.HEAVY_LOAD.get(), false, aim);
        helper.runAtTickTime(35, () -> s.near(hp[0] - target.getHealth(), SpellTuning.ROCK_DAMAGE, "a rock"));
        cast(helper, s, 40, SpellModule.HEAVY_LOAD.get(), true, aim);
        helper.runAtTickTime(40 + SpellTuning.LOAD_LIFT + SpellTuning.LOAD_FLY + 6, () -> {
            s.check(hp[0] - target.getHealth() > SpellTuning.LOAD_DAMAGE * 0.6, "the ground did " + (hp[0] - target.getHealth()));
            s.check(beside.getHealth() < hp[1], "the ground missed the one beside");
        });
        cast(helper, s, 80, SpellModule.DARK_MODE.get(), false, aim);
        helper.runAtTickTime(110, () -> s.near(hp[0] - target.getHealth(), SpellTuning.NIGHT_SPLINTERS * SpellTuning.NIGHT_DAMAGE, "the splinters"));
        cast(helper, s, 115, SpellModule.DARK_MODE.get(), true, aim);
        helper.runAtTickTime(140, () -> {
            s.check(hp[0] - target.getHealth() >= SpellTuning.MOON_BURST_DAMAGE && beside.getHealth() < hp[1], "the moon did only " + (hp[0] - target.getHealth()));
            s.check(target.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "the moon did not slow");
        });
        helper.runAtTickTime(115 + SpellTuning.MOON_LIFE + 10, () -> {
            s.check(s.level.getEntitiesOfClass(com.killclaude.combat.spell.SpellBoltEntity.class, s.player.getBoundingBox().inflate(60)).isEmpty(), "the moon is still there");
            target.discard();
            beside.discard();
            s.done();
        });
    }

    /** The Prompt Wand's bolt and its lance through two in a row; Stack Overflow sends one spark more each cast, and its lightning finds everyone near. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "spells_newer", timeoutTicks = 200)
    public static void promptAndStackWork(GameTestHelper helper) {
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
        cast(helper, s, 5, SpellModule.PROMPT_WAND.get(), false, aim);
        helper.runAtTickTime(20, () -> s.near(hp[0] - target.getHealth(), SpellTuning.PROMPT_DAMAGE, "a prompt"));
        cast(helper, s, 25, SpellModule.PROMPT_WAND.get(), true, aim);
        helper.runAtTickTime(25 + SpellTuning.LANCE_DELAY + 4, () -> {
            s.near(hp[0] - target.getHealth(), SpellTuning.LANCE_DAMAGE, "the lance, on the first");
            s.near(hp[1] - behind.getHealth(), SpellTuning.LANCE_DAMAGE, "the lance, on the one behind");
        });
        // Three casts in a row: one spark, two, three.
        cast(helper, s, 50, SpellModule.STACK_OVERFLOW.get(), false, aim);
        for (int i = 1; i < 3; i++) cast(helper, s, 50 + i * SpellTuning.STACK_COOLDOWN, SpellModule.STACK_OVERFLOW.get(), false, () -> {});
        helper.runAtTickTime(100, () -> s.near(hp[0] + hp[1] - target.getHealth() - behind.getHealth(), 6 * SpellTuning.STACK_DAMAGE, "six sparks"));
        // After a pause the row starts over.
        cast(helper, s, 100 + SpellTuning.STACK_GAP + 5, SpellModule.STACK_OVERFLOW.get(), false, aim);
        helper.runAtTickTime(160, () -> s.near(hp[0] + hp[1] - target.getHealth() - behind.getHealth(), SpellTuning.STACK_DAMAGE, "one spark after a pause"));
        cast(helper, s, 165, SpellModule.STACK_OVERFLOW.get(), true, aim);
        helper.runAtTickTime(165 + SpellTuning.OVERFLOW_DELAY + 4, () -> {
            s.near(hp[0] - target.getHealth(), SpellTuning.OVERFLOW_DAMAGE, "the lightning, on the first");
            s.near(hp[1] - behind.getHealth(), SpellTuning.OVERFLOW_DAMAGE, "the lightning, on the one behind");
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
        cast(helper, s, 5, SpellModule.FLOATING_POINT.get(), false, aim);
        helper.runAtTickTime(25, () -> s.near(hp[0] - target.getHealth(), SpellTuning.FLOAT_DAMAGE, "a ball of weight"));
        cast(helper, s, 30, SpellModule.FLOATING_POINT.get(), true, () -> {
            aim.run();
            light.teleportTo(target.getX() - 2.5, target.getY(), target.getZ());
            hp[2] = light.getY();
        });
        helper.runAtTickTime(30 + SpellTuning.ROUND_HOLD - 4, () -> s.check(!light.isAlive() || light.getY() > hp[2] + 1, "the light one did not float: " + (light.getY() - hp[2])));
        helper.runAtTickTime(30 + SpellTuning.ROUND_HOLD + 4, () -> {
            s.near(hp[0] - target.getHealth(), SpellTuning.ROUND_DAMAGE, "thrown at the floor");
            s.near(hp[1] - beside.getHealth(), SpellTuning.ROUND_DAMAGE, "thrown at the floor, the one beside");
            s.check(!light.isAlive() || light.getHealth() <= light.getMaxHealth() - SpellTuning.ROUND_DAMAGE, "the light one was not thrown down: " + light.getHealth());
            light.discard();
        });
        cast(helper, s, 70, SpellModule.OVERCLOCK.get(), false, aim);
        helper.runAtTickTime(73, () -> s.check(hp[0] - target.getHealth() >= SpellTuning.BREATH_DAMAGE, "the stream of fire did " + (hp[0] - target.getHealth())));
        cast(helper, s, 80, SpellModule.OVERCLOCK.get(), true, aim);
        helper.runAtTickTime(80 + SpellTuning.RUNAWAY_WINDUP + SpellTuning.RUNAWAY_RINGS * SpellTuning.RUNAWAY_EVERY + 3, () -> {
            s.check(hp[0] - target.getHealth() >= SpellTuning.RUNAWAY_DAMAGE && hp[0] - target.getHealth() < 2 * SpellTuning.RUNAWAY_DAMAGE, "the rings did " + (hp[0] - target.getHealth()) + ", not once");
            s.check(hp[1] - beside.getHealth() >= SpellTuning.RUNAWAY_DAMAGE, "the rings missed the one beside");
            target.clearFire();
            beside.clearFire();
        });
        cast(helper, s, 165, SpellModule.CUTTING_EDGE.get(), false, aim);
        helper.runAtTickTime(180, () -> s.near(hp[0] - target.getHealth(), SpellTuning.CRESCENT_DAMAGE, "a crescent"));
        cast(helper, s, 185, SpellModule.CUTTING_EDGE.get(), true, aim);
        helper.runAtTickTime(185 + SpellTuning.SWORD_WINDUP + SpellTuning.SWORD_SWING + 3, () -> {
            s.near(hp[0] - target.getHealth(), SpellTuning.SWORD_DAMAGE, "the sword");
            s.near(hp[1] - beside.getHealth(), SpellTuning.SWORD_DAMAGE, "the sword, on the one beside");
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
        cast(helper, s, 5, SpellModule.CALLBACK.get(), false, aim);
        helper.runAtTickTime(5 + 2 * SpellTuning.DISC_OUT + 8, () -> {
            s.near(hp[0] - target.getHealth(), 2 * SpellTuning.DISC_DAMAGE, "the ring, out and back");
            s.near(hp[1] - behind.getHealth(), 2 * SpellTuning.DISC_DAMAGE, "the ring, on the one behind");
        });
        cast(helper, s, 40, SpellModule.CALLBACK.get(), true, aim);
        helper.runAtTickTime(75, () -> s.check(hp[1] - behind.getHealth() >= 2 * SpellTuning.PROMISE_DAMAGE, "the big rings did " + (hp[1] - behind.getHealth())));
        helper.runAtTickTime(78, () -> s.check(s.level.getEntitiesOfClass(com.killclaude.combat.spell.SpellBoltEntity.class, s.player.getBoundingBox().inflate(60)).isEmpty(), "a ring never came home"));
        cast(helper, s, 80, SpellModule.BUBBLE_SORT.get(), false, aim);
        helper.runAtTickTime(102, () -> {
            s.near(hp[0] - target.getHealth(), SpellTuning.BUBBLE_DAMAGE, "a bubble");
            s.near(hp[1] - behind.getHealth(), 0, "a bubble, on the one too far behind");
        });
        cast(helper, s, 105, SpellModule.BUBBLE_SORT.get(), true, aim);
        helper.runAtTickTime(135, () -> {
            s.near(hp[0] - target.getHealth(), SpellTuning.BIGO_DAMAGE, "the big bubble");
            s.near(hp[1] - behind.getHealth(), SpellTuning.BIGO_DAMAGE, "the big bubble, on the one behind");
        });
        helper.runAtTickTime(140, () -> {
            aim.run();
            SpellItems.WandItem wand = SpellModule.EXTENDED_THINKING.get();
            s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(wand));
            s.player.getCooldowns().removeCooldown(wand);
            wand.release(s.player, s.player.getMainHandItem(), false, SpellTuning.THINK_FULL);
        });
        helper.runAtTickTime(152, () -> {
            s.near(hp[0] - target.getHealth(), SpellTuning.THINK_DAMAGE, "a whole arrow");
            s.near(hp[1] - behind.getHealth(), SpellTuning.THINK_DAMAGE, "a whole arrow, through to the one behind");
        });
        cast(helper, s, 155, SpellModule.EXTENDED_THINKING.get(), true, aim);
        helper.runAtTickTime(167, () -> {
            s.check(hp[0] - target.getHealth() >= SpellTuning.CONCLUSION_DAMAGE, "three arrows did " + (hp[0] - target.getHealth()));
            s.near(hp[1] - behind.getHealth(), SpellTuning.CONCLUSION_DAMAGE, "three arrows, on the one behind");
        });
        cast(helper, s, 170, SpellModule.SPIN_LOCK.get(), false, aim);
        helper.runAtTickTime(182, () -> {
            s.near(hp[0] - target.getHealth(), SpellTuning.GUST_DAMAGE, "the wind");
            s.near(hp[1] - behind.getHealth(), 0, "the wind, past its reach");
        });
        LivingEntity[] light = new LivingEntity[1];
        cast(helper, s, 185, SpellModule.SPIN_LOCK.get(), true, () -> {
            aim.run();
            light[0] = s.enemy(KcIds.id("cursor"), new Vec3(-2, 1, 5));
            ((Mob) light[0]).setNoAi(false);
            hp[2] = light[0].getY();
        });
        helper.runAtTickTime(205, () -> s.check(!light[0].isAlive() || light[0].getY() > hp[2] + 0.8, "the whirlwind did not lift the light one: " + (light[0].getY() - hp[2])));
        helper.runAtTickTime(185 + SpellTuning.CYCLONE_TICKS + 6, () -> {
            s.near(hp[0] - target.getHealth(), SpellTuning.CYCLONE_DAMAGE * (SpellTuning.CYCLONE_TICKS / SpellTuning.CYCLONE_EVERY), "the whirlwind");
            light[0].discard();
            target.discard();
            behind.discard();
            s.done();
        });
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

    private static void cast(GameTestHelper helper, Stage s, int tick, SpellItems.WandItem wand, boolean big, Runnable aim) {
        helper.runAtTickTime(tick, () -> {
            aim.run();
            s.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(wand));
            s.player.getCooldowns().removeCooldown(wand);
            wand.press(s.player, s.player.getMainHandItem(), big);
        });
    }
}
