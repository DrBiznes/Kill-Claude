package com.killclaude.dev.melee;

import com.killclaude.KillClaude;
import com.killclaude.combat.melee.Stasis;
import com.killclaude.combat.melee.weapons.Tether;
import com.killclaude.dev.MeleeBench;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
public final class TetherGameTests {
    private TetherGameTests() {}

    /** A light one is whirled round, hurts whoever it passes and takes the rest of it at the end, outside of any wall. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_tether_whirl", timeoutTicks = 100)
    public static void tetherWhirls(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "tether", 2);
        LivingEntity roped = bench.enemy(0, 8), bystander = bench.enemy(-Tether.WHIRL_RADIUS, 0), away = bench.enemy(7, 12);
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        helper.runAtTickTime(40, () -> {
            bench.lost(roped, Tether.FLUNG, "the one on the rope");
            bench.lost(bystander, Tether.BOWLED, "the one it passed");
            bench.lost(away, 0, "one far off");
            bench.check(helper.getLevel().getServer().getLevel(com.killclaude.KcIds.ARENA).noCollision(roped, roped.getBoundingBox()), "left in a wall");
            bench.done();
        });
    }

    /** A boss is not moved: the player flies to it and kicks on arrival. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "melee_tether_zip", timeoutTicks = 100)
    public static void tetherZipsToTheHeavy(GameTestHelper helper) {
        MeleeBench bench = new MeleeBench(helper, "tether", 3);
        LivingEntity boss = bench.enemy(0, 9);
        boss.addTag(Stasis.AS_BOSS);
        Vec3 there = boss.position();
        helper.onEachTick(bench::tick);
        helper.runAtTickTime(5, () -> bench.press(true));
        helper.runAtTickTime(7, () -> bench.release(true));
        // A test's player has no client to carry them, so it is done for them.
        helper.runAtTickTime(9, () -> bench.player().teleportTo(there.x, bench.player().getY(), there.z - 2));
        helper.runAtTickTime(30, () -> {
            bench.lost(boss, Tether.KICK, "the kick");
            bench.check(boss.position().distanceTo(there) < 0.5, "the boss was moved");
            bench.done();
        });
    }
}
