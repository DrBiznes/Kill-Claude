package com.killclaude.combat.gun.own.flamewar;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.GunTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Flame War does. That its damage stays what it was is {@code gun_balance_flame_war}'s to say, and that all its files are there {@code own_gun_flame_war}'s. */
@GameTestHolder(KillClaude.MODID)
public final class FlameWarGameTests {
    private FlameWarGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_flame_war";

    /** It fires, hits the one in front of it, and has fewer rounds after. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void flameWarHits(GameTestHelper helper) {
        GunTests.hits(helper, FlameWar.GUN);
    }
}
