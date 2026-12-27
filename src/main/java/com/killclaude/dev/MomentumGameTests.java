package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.Momentum;
import com.killclaude.items.tool.HookMotion;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The double jump's speed rules (combat/Momentum). How far it really goes is measured by the playground's robot, KC_SELFTEST_ONLY=jumps. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class MomentumGameTests {
    private MomentumGameTests() {}

    private static final Vec3 SOUTH = new Vec3(0, 0, 1), EAST = new Vec3(1, 0, 0);

    private static void near(GameTestHelper helper, String what, double got, double want) {
        helper.assertTrue(Math.abs(got - want) < 1.0e-6, what + ": " + got + ", wanted " + want);
    }

    @GameTest(template = "empty")
    public static void doubleJumpTurnsAndAddsSpeed(GameTestHelper helper) {
        near(helper, "from a stand", Momentum.airJump(Vec3.ZERO, SOUTH).z, Momentum.PUSH);
        near(helper, "no keys, no push", Momentum.airJump(SOUTH.scale(0.3), Vec3.ZERO).z, 0.3);
        Vec3 turned = Momentum.airJump(SOUTH.scale(0.3), EAST);
        near(helper, "a right-angle turn keeps the speed", turned.x, 0.3 + Momentum.PUSH);
        near(helper, "and none of the old way", turned.z, 0);
        near(helper, "straight back loses some", Momentum.airJump(SOUTH.scale(0.6), SOUTH.scale(-1)).z, -(0.6 * Momentum.REVERSE_KEEP + Momentum.PUSH));
        near(helper, "stops at the cap", Momentum.airJump(SOUTH.scale(0.6), SOUTH).z, Momentum.CAP);
        near(helper, "off a rope it is kept, not raised", Momentum.airJump(SOUTH.scale(HookMotion.RELEASE_MAX_SIDE), SOUTH).z, HookMotion.RELEASE_MAX_SIDE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void speedCarriesAndHops(GameTestHelper helper) {
        Vec3 v = SOUTH.scale(0.5);
        Vec3 bent = Momentum.carry(v, EAST);
        near(helper, "steering costs no speed", bent.length(), 0.5);
        helper.assertTrue(bent.x > 0 && bent.z > 0, "steers toward the keys: " + bent);
        near(helper, "holding back brakes", Momentum.carry(v, SOUTH.scale(-1)).z, 0.5 * HookMotion.BRAKE);
        for (int i = 0; i < 200; i++) v = Momentum.carry(v, SOUTH);
        helper.assertTrue(v.length() <= Momentum.CAP, "carrying never passes the cap: " + v.length());
        near(helper, "a hop in time keeps the landing speed", Momentum.hop(0.6, 1, SOUTH, SOUTH), 0.6);
        near(helper, "up to a limit", Momentum.hop(1.3, 1, SOUTH, SOUTH), Momentum.HOP_KEEP);
        near(helper, "too late", Momentum.hop(0.6, Momentum.HOP_WINDOW + 1, SOUTH, SOUTH), 0);
        near(helper, "a plain sprint jump is as it was", Momentum.hop(0.28, 1, SOUTH, SOUTH), 0);
        helper.succeed();
    }
}
