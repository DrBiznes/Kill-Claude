package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.Momentum;
import com.killclaude.combat.Move;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.combat.weapon.KitTuning;
import com.killclaude.items.tool.HookMotion;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The double jump's speed rules (combat/Momentum) and the Blade's leap. How far it really goes is measured by the playground's robot, KC_SELFTEST_ONLY=jumps. */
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
        near(helper, "from a stand", Momentum.airJump(Vec3.ZERO, SOUTH, 0).z, Momentum.PUSH);
        near(helper, "no keys, no push", Momentum.airJump(SOUTH.scale(0.3), Vec3.ZERO, 0).z, 0.3);
        Vec3 turned = Momentum.airJump(SOUTH.scale(0.3), EAST, 0);
        near(helper, "a right-angle turn keeps the speed", turned.x, 0.3 + Momentum.PUSH);
        near(helper, "and none of the old way", turned.z, 0);
        near(helper, "straight back loses some", Momentum.airJump(SOUTH.scale(0.6), SOUTH.scale(-1), 0).z, -(0.6 * Momentum.REVERSE_KEEP + Momentum.PUSH));
        near(helper, "stops at the cap", Momentum.airJump(SOUTH.scale(0.45), SOUTH, 0).z, Momentum.CAP);
        near(helper, "off a rope it is kept, not raised", Momentum.airJump(SOUTH.scale(HookMotion.RELEASE_MAX_SIDE), SOUTH, 0).z, HookMotion.RELEASE_MAX_SIDE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bladeLeapsWhereTheKeysPoint(GameTestHelper helper) {
        near(helper, "no keys: forward", KitTargeting.cleaveStep(Vec3.ZERO, SOUTH).z, KitTuning.BLADE_CLEAVE_STEP);
        Vec3 side = KitTargeting.cleaveStep(EAST.scale(0.3), SOUTH);
        near(helper, "sideways, a full step even while sneaking", side.x, KitTuning.BLADE_CLEAVE_STEP);
        near(helper, "and none of it forward", side.z, 0);
        near(helper, "backwards", KitTargeting.cleaveStep(SOUTH.scale(-1), SOUTH).z, -KitTuning.BLADE_CLEAVE_STEP);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterIsLikeGround(GameTestHelper helper) {
        helper.assertTrue(Momentum.offWater(0, false, 0, 100), "a press near the surface jumps off the water");
        helper.assertTrue(!Momentum.offWater(0, true, 0, 100), "a press deep down swims");
        helper.assertTrue(Momentum.offWater(2, false, 0.1, 100), "bobbing out of it is still the surface");
        helper.assertTrue(!Momentum.offWater(2, false, 0.4, 2), "the next press after a jump off the water is the double jump");
        helper.assertTrue(!Momentum.offWater(Momentum.SURFACE_TICKS + 1, false, -0.2, 100), "a press well above the water is the double jump");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void speedCarriesAndHops(GameTestHelper helper) {
        Vec3 v = SOUTH.scale(0.5);
        Vec3 bent = Momentum.carry(v, EAST, Momentum.CAP, Momentum.GLIDE);
        near(helper, "steering costs no speed", bent.length(), 0.5);
        helper.assertTrue(bent.x > 0 && bent.z > 0, "steers toward the keys: " + bent);
        near(helper, "holding back brakes", Momentum.carry(v, SOUTH.scale(-1), Momentum.CAP, Momentum.GLIDE).z, 0.5 * HookMotion.BRAKE);
        for (int i = 0; i < 200; i++) v = Momentum.carry(v, SOUTH, Momentum.CAP, Momentum.GLIDE);
        helper.assertTrue(v.length() <= Momentum.CAP, "carrying never passes the cap: " + v.length());
        near(helper, "a hop in time keeps the landing speed", Momentum.hop(0.6, 1, SOUTH, SOUTH, 1), 0.6);
        near(helper, "up to a limit", Momentum.hop(1.3, 1, SOUTH, SOUTH, 1), Momentum.HOP_KEEP);
        near(helper, "too late", Momentum.hop(0.6, Momentum.HOP_WINDOW + 1, SOUTH, SOUTH, 1), 0);
        near(helper, "without a Tail Call a landing is a landing", Momentum.hop(0.6, 1, SOUTH, SOUTH, 0), 0);
        near(helper, "a Tail Call pushes harder", Momentum.airJump(SOUTH.scale(0.3), SOUTH, 1).z, 0.3 + Momentum.TAIL_PUSH);
        for (int n = 1; n < 64; n++) helper.assertTrue(Momentum.cap(n + 1) >= Momentum.cap(n) && Momentum.cap(n) <= Momentum.TAIL_CAP_LIMIT, "each copy adds, up to a limit");
        near(helper, "a high Slam turns into speed", Momentum.slamDash(30, 1, SOUTH, SOUTH), Move.Tuning.SLAM_DASH_MAX);
        near(helper, "but not for long", Momentum.slamDash(30, Move.Tuning.SLAM_DASH_WINDOW + 1, SOUTH, SOUTH), 0);
        near(helper, "a plain sprint jump is as it was", Momentum.hop(0.28, 1, SOUTH, SOUTH, 1), 0);
        helper.succeed();
    }
}
