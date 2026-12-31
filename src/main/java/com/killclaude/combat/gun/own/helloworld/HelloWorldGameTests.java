package com.killclaude.combat.gun.own.helloworld;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.GunTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Hot Take does. That its damage stays what it was is {@code gun_balance_hello_world}'s to say, and that all its files are there {@code own_gun_hello_world}'s. */
@GameTestHolder(KillClaude.MODID)
public final class HelloWorldGameTests {
    private HelloWorldGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_hello_world";

    /** It fires, hits the one in front of it, and has fewer rounds after. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void helloWorldHits(GameTestHelper helper) {
        GunTests.hits(helper, HelloWorld.GUN);
    }
}
