package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.loot.TierPower;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.MeleeWeapons;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.items.Tier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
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
