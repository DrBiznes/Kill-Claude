package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.OwnTuning;
import com.killclaude.combat.gun.Signatures;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.IronGolem;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What a gun on an Iron's Arms frame does that no other does (docs/m1b/arsenal.md §2). The guns of our own have their tests in their folders. */
@GameTestHolder(KillClaude.MODID)
public final class GunSignatureGameTests {
    private GunSignatureGameTests() {}

    private static final String BATCH = "weapons";

    /** Hot Path: a kill flares, which hurts and lights the one beside it; that one keeps burning. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void wildfireSpreads(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 78, -10), 5);
        IronGolem beside = GunRange.golem(range, 2, 5);
        range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("hot_path"));
        float[] afterFlare = {0};
        helper.runAtTickTime(5, () -> {
            range.reset();
            range.target().setHealth(3);
            check(helper, range.fire(), "did not fire");
        });
        helper.runAtTickTime(9, () -> {
            check(helper, !range.target().isAlive(), "the target survived");
            afterFlare[0] = beside.getMaxHealth() - beside.getHealth();
            check(helper, GunRange.near(afterFlare[0], (float) OwnTuning.FLARE_DAMAGE, 1), "flare dealt " + afterFlare[0]);
            check(helper, Signatures.isBurning(beside), "the neighbour isn't burning");
        });
        helper.runAtTickTime(40, () -> {
            float burned = beside.getMaxHealth() - beside.getHealth() - afterFlare[0];
            check(helper, burned >= 2 * OwnTuning.BURN_DAMAGE, "burned for " + burned);
            beside.discard();
            range.done(helper);
        });
    }
}
