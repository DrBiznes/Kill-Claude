package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Stat;
import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.loot.TierPower;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.melee.Stasis;
import com.killclaude.combat.melee.weapons.DaisyChain;
import com.killclaude.combat.melee.weapons.TwoFactor;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.MeleeWeapons;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.items.Tier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.UUID;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.locale.Language;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What every melee weapon in a file of its own has to hold to, without a line of its own: its damage on one enemy as it is really dealt,
 * a skill that does something and leaves nothing behind, and texts that are there and tell the truth. A weapon's own rules are tested in
 * {@code dev/melee/<Name>GameTests}.
 */
@GameTestHolder(KillClaude.MODID)
public final class KitWeaponGameTests {
    private KitWeaponGameTests() {}

    /** Side by side, far enough apart that no skill reaches the next. */
    private static final int BESIDE = 4;
    private static final int APART = 64;

    @GameTestGenerator
    public static Collection<TestFunction> kitWeapons() {
        List<TestFunction> out = new ArrayList<>();
        List<MeleeWeapon> all = MeleeWeapons.all();
        for (int i = 0; i < all.size(); i++) {
            MeleeWeapon weapon = all.get(i);
            BlockPos at = new BlockPos(16 + i % BESIDE * APART, 130, -10);
            out.add(test("kit_damage_" + i / BESIDE, "kitdamage_" + weapon.id(), 900, helper -> damage(helper, weapon, at)));
            out.add(test("kit_skill_" + i / BESIDE, "kitskill_" + weapon.id(), 700, helper -> skill(helper, weapon, at)));
        }
        return out;
    }

    private static TestFunction test(String batch, String name, int ticks, java.util.function.Consumer<GameTestHelper> body) {
        return new TestFunction(batch, name, KillClaude.MODID + ":empty", ticks, 0, true, body);
    }

    private static Stage stage(GameTestHelper helper, MeleeWeapon weapon, BlockPos at) {
        Stage s = new Stage(helper, at);
        s.cannotDie();
        s.sheetNoCrit();
        s.player.getInventory().clearContent();
        s.player.getInventory().setItem(0, new ItemStack(MeleeModule.byId(weapon.id()).get()));
        s.player.getInventory().selected = 0;
        s.tick();
        return s;
    }

    private static LivingEntity enemy(Stage s, double x, double z) {
        LivingEntity e = s.enemy(BuiltInRegistries.ENTITY_TYPE.getKey(EnemyEntities.TOKEN.get()), new Vec3(x, 1, z));
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000_000);
        e.setHealth(1_000_000);
        return e;
    }

    private static void input(Stage s, boolean secondary, boolean down) {
        ActionServer.onInput(new ArsenalInputPayload(secondary, down), s.player);
    }

    /** Four times through the chain on one enemy that stays put, and what follows: within a tenth of the tier's damage a second. */
    private static void damage(GameTestHelper helper, MeleeWeapon weapon, BlockPos at) {
        Stage s = stage(helper, weapon, at);
        LivingEntity one = enemy(s, 0, 2.2);
        Vec3 stands = s.player.position(), there = one.position();
        int hits = weapon.chain().hits().size(), wanted = 4 * hits;
        double cycle = weapon.chain().hits().stream().mapToInt(h -> h.ticks).sum();
        int[] after = {0};
        helper.onEachTick(() -> {
            one.teleportTo(there.x, there.y, there.z);
            one.setDeltaMovement(Vec3.ZERO);
            s.player.teleportTo(stands.x, stands.y, stands.z);
            s.player.setYRot(0);
            s.player.setXRot(0);
            if (MeleeItem.swings(s.player) < wanted) {
                input(s, false, true);
                s.tick();
                return;
            }
            input(s, false, false);
            s.tick();
            // Blows still on their way, and whatever burns or bleeds.
            if (++after[0] < 130) return;
            double is = (one.getMaxHealth() - one.getHealth()) / (4 * cycle / 20), should = TierPower.melee(weapon.tier());
            KillClaude.LOGGER.info("[kit] {} does {} a second, its tier {}", weapon.id(), Math.round(is * 10) / 10.0, should);
            s.check(TierPower.fits(is, should), weapon.id() + " does " + Math.round(is * 10) / 10.0 + " a second on one enemy, not about " + should);
            one.discard();
            helper.succeed();
        });
    }

    private static final List<Holder<Attribute>> WATCHED = List.of(Attributes.MOVEMENT_SPEED, Attributes.ATTACK_SPEED, Attributes.GRAVITY,
            Attributes.JUMP_STRENGTH, Attributes.KNOCKBACK_RESISTANCE, Attributes.STEP_HEIGHT, Attributes.SCALE, Attributes.MAX_HEALTH, Attributes.ARMOR);

    private static Map<Holder<Attribute>, Double> attributes(Stage s) {
        return WATCHED.stream().collect(Collectors.toMap(a -> a, s.player::getAttributeValue));
    }

    /** The skill is used on a crowd and hurts somebody. Used again and put away in the middle, it leaves nothing on the player. */
    private static void skill(GameTestHelper helper, MeleeWeapon weapon, BlockPos at) {
        Stage s = stage(helper, weapon, at);
        List<LivingEntity> crowd = List.of(enemy(s, 0, 2.5), enemy(s, 0, 5), enemy(s, -2, 3.5), enemy(s, 2, 7), enemy(s, 0, 9), enemy(s, 0, -3));
        Map<Holder<Attribute>, Double> before = attributes(s);
        var item = MeleeModule.byId(weapon.id()).get();
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> input(s, true, true));
        helper.runAtTickTime(45, () -> input(s, true, false));
        // A blow of the chain sets off what a skill has left in the blade.
        for (int i = 0; i < 12; i++) {
            helper.runAtTickTime(100 + i * 12, () -> input(s, false, true));
            helper.runAtTickTime(101 + i * 12, () -> input(s, false, false));
        }
        helper.runAtTickTime(95, () -> {
            double lost = crowd.stream().mapToDouble(e -> e.getMaxHealth() - e.getHealth()).sum();
            s.check(!weapon.skillDealsDamage() || lost > 0, weapon.id() + ": the skill hurt nobody");
        });
        helper.runAtTickTime(450, () -> {
            s.player.getCooldowns().removeCooldown(item);
            input(s, true, true);
        });
        helper.runAtTickTime(462, () -> s.player.getInventory().selected = 1);
        helper.runAtTickTime(480, () -> {
            input(s, true, false);
            attributes(s).forEach((attribute, value) -> s.near(value, before.get(attribute), weapon.id() + " leaves " + attribute.getRegisteredName() + " changed"));
            s.check(!s.player.isNoGravity() && !s.player.isInvulnerable() && !s.player.isInvisible(), weapon.id() + " leaves the player changed");
            crowd.forEach(LivingEntity::discard);
            helper.succeed();
        });
    }

    /** Every way the player can be taken out of the fight with a skill in the middle of something. */
    private enum Exit {
        /** Ticks after the press: some leave while the skill is under way, some while what it left behind is. */
        SWITCH(6), DOWNED(4), LOGOUT(8), LEVEL(16), DEATH(30);

        final int after;

        Exit(int after) {
            this.after = after;
        }
    }

    private static final int EXITS_BESIDE = 8, PRESS = 5;

    /** Blows that have landed, by whoever dealt them: not what burns or bleeds on by itself. */
    private static final Map<UUID, Integer> BLOWS = new HashMap<>();
    private static boolean counting;

    private static synchronized void countBlows() {
        if (counting) return;
        counting = true;
        Combat.api().registerTrigger(CombatApi.TriggerType.ON_HIT, ctx -> {
            if (ctx.damage() != null && ctx.damage().kind != DamageEvent.Kind.STATUS && ctx.owner() instanceof ServerPlayer player) {
                BLOWS.merge(player.getUUID(), 1, Integer::sum);
            }
        });
    }

    @GameTestGenerator
    public static Collection<TestFunction> kitWeaponExits() {
        List<TestFunction> out = new ArrayList<>();
        List<MeleeWeapon> all = MeleeWeapons.all();
        int n = 0;
        for (MeleeWeapon weapon : all) {
            for (Exit exit : Exit.values()) {
                BlockPos at = new BlockPos(16 + n % EXITS_BESIDE * APART, 130, -10);
                out.add(test("kit_exit_" + n++ / EXITS_BESIDE, "kitexit_" + weapon.id() + "_" + exit.name().toLowerCase(Locale.ROOT), 400,
                        helper -> exit(helper, weapon, at, exit)));
            }
        }
        return out;
    }

    private static List<Double> sheet(ServerPlayer player) {
        var sheet = Combat.api().stats(player);
        return List.of(sheet.get(Stat.ATTACK_SPEED), sheet.get(Stat.DAMAGE), sheet.get(Stat.DAMAGE_REDUCTION));
    }

    /** The skill is used and the player is gone in the middle of it: nothing of it stays on them, and nothing of it hurts any more. */
    private static void exit(GameTestHelper helper, MeleeWeapon weapon, BlockPos at, Exit exit) {
        countBlows();
        Stage s = stage(helper, weapon, at);
        List<LivingEntity> crowd = List.of(enemy(s, 0, 2.5), enemy(s, 0, 5), enemy(s, -2, 3.5), enemy(s, 2, 7), enemy(s, 0, 9), enemy(s, 0, -3));
        Map<Holder<Attribute>, Double> before = attributes(s);
        List<Double> stats = sheet(s.player);
        UUID who = s.player.getUUID();
        int gone = PRESS + exit.after;
        int[] blows = {0};
        helper.onEachTick(s::tick);
        helper.runAtTickTime(PRESS, () -> input(s, true, true));
        if (exit.after > 14) helper.runAtTickTime(PRESS + 12, () -> input(s, true, false));
        helper.runAtTickTime(gone, () -> {
            switch (exit) {
                case SWITCH -> s.player.getInventory().selected = 1;
                case DOWNED -> s.player.setGameMode(GameType.SPECTATOR);
                case LOGOUT -> s.level.getServer().getPlayerList().remove(s.player);
                case LEVEL -> s.player.teleportTo(helper.getLevel(), 0.5, 200, 0.5, 0, 0);
                case DEATH -> s.player.setHealth(0);
            }
        });
        helper.runAtTickTime(gone + 2, () -> blows[0] = BLOWS.getOrDefault(who, 0));
        helper.runAtTickTime(gone + 180, () -> {
            String what = weapon.id() + " after " + exit.name().toLowerCase(Locale.ROOT) + ": ";
            s.check(BLOWS.getOrDefault(who, 0) == blows[0], what + "still hurts, " + (BLOWS.getOrDefault(who, 0) - blows[0]) + " more blows");
            attributes(s).forEach((attribute, value) -> {
                // Out of the fight, health is Minecraft's own again.
                if (exit == Exit.LEVEL && attribute == Attributes.MAX_HEALTH) return;
                s.near(value, before.get(attribute), what + attribute.getRegisteredName() + " changed");
            });
            // A logout drops the whole sheet of stats.
            if (exit != Exit.LOGOUT) {
                List<Double> now = sheet(s.player);
                for (int i = 0; i < now.size(); i++) s.near(now.get(i), stats.get(i), what + "stat " + i + " changed");
            }
            // A spectator is unhurtable and unseen by being one.
            if (exit != Exit.DOWNED) s.check(!s.player.isNoGravity() && !s.player.isInvulnerable() && !s.player.isInvisible(), what + "the player is changed");
            s.check(s.player.getInventory().items.stream().noneMatch(stack -> stack.has(DataComponents.CUSTOM_MODEL_DATA)), what + "a weapon keeps its other model");
            s.done();
        });
    }

    /** A wall right ahead leaves the tree of Main Branch no room: it has to grow all the same. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "kit_review_wall", timeoutTicks = 200)
    public static void mainBranchGrowsInFrontOfAWall(GameTestHelper helper) {
        Stage s = stage(helper, MeleeWeapons.get("main_branch"), new BlockPos(16, 130, -10));
        for (int x = -7; x <= 7; x++) for (int y = 1; y <= 7; y++) s.level.setBlock(s.base.offset(x, y, 2), Blocks.STONE.defaultBlockState(), 3);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> input(s, true, true));
        helper.runAtTickTime(20, s::done);
    }

    /** Semicolon does not hop to the far side of a wall. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "kit_review_hop", timeoutTicks = 200)
    public static void semicolonDoesNotHopThroughAWall(GameTestHelper helper) {
        Stage s = stage(helper, MeleeWeapons.get("semicolon"), new BlockPos(16, 130, -10));
        LivingEntity one = enemy(s, 0, 4.5);
        // A pane half a block behind them, and room to stand in past it.
        BlockPos behind = BlockPos.containing(one.getX(), one.getY(), one.getZ() + 0.5);
        for (int x = -2; x <= 2; x++) for (int y = 0; y < 3; y++) s.level.setBlock(behind.offset(x, y, 0), Blocks.GLASS_PANE.defaultBlockState(), 3);
        double z = s.player.getZ();
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> input(s, true, true));
        helper.runAtTickTime(10, () -> {
            s.check(Math.abs(s.player.getZ() - z) < 0.5, "hopped to " + s.player.getZ() + " past a wall at " + behind.getZ());
            s.check(one.getHealth() < one.getMaxHealth(), "no stab from where one stands");
            s.done();
        });
    }

    /** An eye opened while one is still open watches, and shares the swings, as the first did. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "kit_review_eye", timeoutTicks = 300)
    public static void observerOpensASecondEye(GameTestHelper helper) {
        MeleeWeapon weapon = MeleeWeapons.get("observer");
        Stage s = stage(helper, weapon, new BlockPos(16, 130, -10));
        LivingEntity near = enemy(s, 0, 3), far = enemy(s, 0, 12);
        var item = MeleeModule.byId(weapon.id()).get();
        double[] health = {0};
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> input(s, true, true));
        helper.runAtTickTime(7, () -> input(s, true, false));
        helper.runAtTickTime(60, () -> {
            s.player.getCooldowns().removeCooldown(item);
            input(s, true, true);
        });
        helper.runAtTickTime(62, () -> input(s, true, false));
        helper.runAtTickTime(100, () -> {
            health[0] = far.getHealth();
            input(s, false, true);
        });
        helper.runAtTickTime(101, () -> input(s, false, false));
        helper.runAtTickTime(108, () -> {
            s.check(far.getHealth() < health[0], "the swing did not reach the other one the eye watches");
            s.done();
        });
    }

    /** Two Factor's second wave goes where the first went, wherever its maker looks by then. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "kit_review_wave", timeoutTicks = 200)
    public static void twoFactorsSecondWaveStaysWhereItWasSent(GameTestHelper helper) {
        Stage s = stage(helper, MeleeWeapons.get("two_factor"), new BlockPos(16, 130, -10));
        LivingEntity ahead = enemy(s, 0, 4), back = enemy(s, 0, -3);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> input(s, true, true));
        helper.runAtTickTime(14, () -> s.player.setYRot(180));
        helper.runAtTickTime(30, () -> {
            double lost = ahead.getMaxHealth() - ahead.getHealth();
            s.check(back.getHealth() == back.getMaxHealth(), "the second wave went behind");
            s.check(lost >= 1.9 * TwoFactor.CLAP, "the one ahead was not hit by both waves: " + lost);
            s.done();
        });
    }

    /** Tether's third blow drags what is light, and never a boss. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "kit_review_drag", timeoutTicks = 200)
    public static void tetherDoesNotDragABoss(GameTestHelper helper) {
        Stage s = stage(helper, MeleeWeapons.get("tether"), new BlockPos(16, 130, -10));
        LivingEntity boss = enemy(s, 0, 4);
        boss.addTag(Stasis.AS_BOSS);
        double[] towards = {0};
        helper.onEachTick(() -> {
            if (MeleeItem.swings(s.player) < 3) input(s, false, true);
            else input(s, false, false);
            s.tick();
            towards[0] = Math.max(towards[0], -boss.getDeltaMovement().z);
        });
        helper.runAtTickTime(70, () -> {
            s.check(MeleeItem.swings(s.player) >= 3 && boss.getHealth() < boss.getMaxHealth(), "the third blow never came");
            s.check(towards[0] < 0.01, "the boss was dragged: " + towards[0]);
            s.done();
        });
    }

    /** A swing does not move a boss. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "kit_review_push", timeoutTicks = 100)
    public static void aSwingDoesNotPushABoss(GameTestHelper helper) {
        Stage s = stage(helper, MeleeWeapons.get("kill_switch"), new BlockPos(16, 130, -10));
        LivingEntity boss = enemy(s, 0, 2.5);
        boss.addTag(Stasis.AS_BOSS);
        double[] pushed = {0};
        helper.onEachTick(() -> {
            s.tick();
            // What it was given to move by: a test's enemy does not move itself.
            pushed[0] = Math.max(pushed[0], Math.max(boss.getDeltaMovement().horizontalDistance(), boss.getDeltaMovement().y));
        });
        helper.runAtTickTime(5, () -> input(s, false, true));
        helper.runAtTickTime(6, () -> input(s, false, false));
        helper.runAtTickTime(30, () -> {
            s.check(boss.getHealth() < boss.getMaxHealth(), "not hit");
            s.check(pushed[0] < 0.01, "pushed: " + pushed[0]);
            s.done();
        });
    }

    /** A chain thrown while one still holds shares the cuts as the first did. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "kit_review_chain", timeoutTicks = 200)
    public static void daisyChainThrownAgainStillShares(GameTestHelper helper) {
        MeleeWeapon weapon = MeleeWeapons.get("daisy_chain");
        Stage s = stage(helper, weapon, new BlockPos(16, 130, -10));
        LivingEntity near = enemy(s, 0, 3), beside = enemy(s, 4, 5);
        var item = MeleeModule.byId(weapon.id()).get();
        double[] health = {0};
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> input(s, true, true));
        helper.runAtTickTime(7, () -> input(s, true, false));
        helper.runAtTickTime(20, () -> {
            s.player.getCooldowns().removeCooldown(item);
            input(s, true, true);
        });
        helper.runAtTickTime(22, () -> input(s, true, false));
        helper.runAtTickTime(32, () -> {
            health[0] = beside.getHealth();
            input(s, false, true);
        });
        helper.runAtTickTime(33, () -> input(s, false, false));
        helper.runAtTickTime(42, () -> {
            double lost = health[0] - beside.getHealth();
            s.check(lost >= DaisyChain.CUT * DaisyChain.SHARE - 0.01, "the cut did not run down the second chain: " + lost);
            s.done();
        });
    }

    /** Every weapon's card and unlock. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_numbers")
    public static void kitWeaponsSayWhatTheyAre(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Language lang = Language.getInstance();
        for (MeleeWeapon weapon : MeleeWeapons.all()) {
            String key = "item.killclaude." + weapon.id();
            for (String text : new String[] {key, key + ".desc", key + ".more"}) if (!lang.has(text)) wrong.add("no text " + text);
            weapon.numbers().forEach((suffix, real) -> ItemTextGameTests.says(wrong, key + "." + suffix, real));
            if (weapon.fact().isBlank() || weapon.fact().length() > 220) wrong.add(weapon.id() + ": the director's sentence is missing or too long");
            if (weapon.tags().isEmpty()) wrong.add(weapon.id() + ": no tags");
            // docs/UNLOCKS.md: a new Legendary is earned, what is below it is free.
            if ((weapon.earn() != null) != (weapon.tier() == Tier.LEGENDARY)) wrong.add(weapon.id() + ": exactly the Legendaries are earned");
            if (weapon.earn() != null && !lang.has("killclaude.achievement." + weapon.id())) wrong.add(weapon.id() + ": its unlock has no name");
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
