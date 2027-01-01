package com.killclaude.combat.gun.own.garbagecollector;

import static com.killclaude.combat.gun.own.garbagecollector.GarbageCollectorTuning.*;
import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Garbage Collector does. That its damage stays what it was is {@code gun_balance_garbage_collector}'s to say, and that all its files are there {@code own_gun_garbage_collector}'s. */
@GameTestHolder(KillClaude.MODID)
public final class GarbageCollectorGameTests {
    private GarbageCollectorGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_garbage_collector";

    /** It fires, hits the one in front of it, and has fewer rounds after. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void garbageCollectorHits(GameTestHelper helper) {
        GunTests.hits(helper, GarbageCollector.GUN);
    }

    /** The third is a bale and does more; the press hurts who stands beside, a little. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 160)
    public static void everyThirdIsABale(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 100, -10), 5);
        IronGolem beside = GunRange.golem(range, 2, 5);
        GunTests.hold(range, GarbageCollector.GUN);
        float[] dealt = new float[BALE_EVERY], pressed = new float[BALE_EVERY];
        for (int i = 0; i < BALE_EVERY; i++) {
            int shot = i;
            helper.runAtTickTime(8 + i * 40, () -> {
                range.reset();
                beside.setHealth(beside.getMaxHealth());
                ItemStack held = range.player().getMainHandItem();
                range.player().setItemInHand(InteractionHand.MAIN_HAND, ArtificeBridge.loadedForTest(held, 1));
                ArtificeBridge.readyForTest(range.player());
                check(helper, range.fire(), "shot " + shot + " did not fire");
            });
            helper.runAtTickTime(40 + i * 40, () -> {
                dealt[shot] = range.dealt();
                pressed[shot] = GunTests.hurt(beside);
            });
        }
        helper.runAtTickTime(8 + BALE_EVERY * 40, () -> {
            check(helper, GunRange.near(dealt[1], dealt[0], 1) && GunRange.near(dealt[2], dealt[0], BALE_DAMAGE), "they did " + java.util.Arrays.toString(dealt));
            check(helper, GunRange.near(pressed[0], dealt[0], CRUNCH) && GunRange.near(pressed[2], dealt[2], CRUNCH), "the press did " + java.util.Arrays.toString(pressed));
            beside.discard();
            range.done(helper);
        });
    }

    /** While it reloads, who stands before it and to the side slides to the spot some steps ahead. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void reloadingBreathesIn(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(0, 100, 30), 3);
        range.target().discard();
        Zombie light = EntityType.ZOMBIE.create(range.level());
        // It stands on its own feet but goes nowhere by itself.
        light.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        light.setPos(range.player().position().add(2, 0, BREATH_SPOT - 1));
        range.level().addFreshEntity(light);
        Vec3 spot = range.player().position().add(0, 0, BREATH_SPOT);
        range.player().setItemInHand(InteractionHand.MAIN_HAND, ArtificeBridge.loadedForTest(GunTests.hold(range, GarbageCollector.GUN), 0));
        // Nobody plays this player, so it would fall.
        Vec3 stand = range.player().position();
        helper.onEachTick(() -> {
            range.player().setPos(stand);
            range.player().setDeltaMovement(Vec3.ZERO);
            range.player().doTick();
        });
        helper.runAtTickTime(6, () -> {
            GunKit.bullets(8).forEach(range.player().getInventory()::add);
            ArtificeBridge.reloadForTest(range.player());
        });
        helper.runAtTickTime(56, () -> {
            check(helper, light.position().distanceTo(spot) < 0.9, "it stands at " + light.position() + ", the spot is " + spot + ", the player at " + range.player().position());
            light.discard();
            range.done(helper);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void garbageCollectorSays(GameTestHelper helper) {
        GunTests.says(helper, GarbageCollector.GUN, BALE_EVERY, BALE_DAMAGE * 100);
    }
}
