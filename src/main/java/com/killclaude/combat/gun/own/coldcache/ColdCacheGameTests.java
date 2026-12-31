package com.killclaude.combat.gun.own.coldcache;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.GunTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Cold Cache does. That its damage stays what it was is {@code gun_balance_cold_cache}'s to say, and that all its files are there {@code own_gun_cold_cache}'s. */
@GameTestHolder(KillClaude.MODID)
public final class ColdCacheGameTests {
    private ColdCacheGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_cold_cache";

    /** It fires, hits the one in front of it, and has fewer rounds after. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void coldCacheHits(GameTestHelper helper) {
        GunTests.hits(helper, ColdCache.GUN);
    }
}
