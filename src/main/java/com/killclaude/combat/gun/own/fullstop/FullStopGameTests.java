package com.killclaude.combat.gun.own.fullstop;

import static com.killclaude.combat.gun.own.fullstop.FullStopTuning.*;
import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Full Stop does. That its damage stays what it was is {@code gun_balance_full_stop}'s to say, and that all its files are there {@code own_gun_full_stop}'s. */
@GameTestHolder(KillClaude.MODID)
public final class FullStopGameTests {
    private FullStopGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_full_stop";

    /** Full Stop: a miss starts the count again, the fourth hit in a row is triple and also hurts the bystander, and a kill with it fills the gun. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void punctuationEndsIt(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 86, -10), 5);
        IronGolem beside = GunRange.golem(range, 2, 5);
        ItemStack gun = GunBuilds.create(FullStop.GUN.id());
        range.player().setItemInHand(InteractionHand.MAIN_HAND, gun);
        // Hit, hit, a miss into the sky, then four hits. The third of those would have been the big one without the miss.
        float[] dealt = new float[7];
        for (int i = 0; i < 7; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 20, () -> {
                range.reset();
                if (shot == 4) range.player().setItemInHand(InteractionHand.MAIN_HAND, ArtificeBridge.loadedForTest(gun, 4));
                if (shot == 6) range.target().setHealth(5);
                check(helper, shot == 2 ? ArtificeBridge.fireForTest(range.player(), new Vec3(0, 1, 0)) : range.fire(), "shot " + shot + " did not fire");
            });
            helper.runAtTickTime(10 + i * 20, () -> dealt[shot] = range.dealt());
        }
        helper.runAtTickTime(102, () -> check(helper, beside.getHealth() == beside.getMaxHealth(), "a wave before the fourth hit in a row"));
        helper.runAtTickTime(135, () -> {
            KillClaude.LOGGER.info("[weapons] full_stop shots: {}", java.util.Arrays.toString(dealt));
            for (int i : new int[] {1, 3, 4, 5}) check(helper, GunRange.near(dealt[i], dealt[0], 1), "shot " + i + " dealt " + dealt[i] + ", the first " + dealt[0]);
            check(helper, dealt[2] == 0, "the miss dealt " + dealt[2]);
            check(helper, GunRange.near(beside.getMaxHealth() - beside.getHealth(), (float) PUNCTUATION_WAVE, 1), "wave dealt " + (beside.getMaxHealth() - beside.getHealth()));
            int rounds = ArtificeBridge.magazineCount(range.player().getMainHandItem());
            check(helper, !range.target().isAlive() && rounds == 4, "rounds after the kill: " + rounds);
            beside.discard();
            range.done(helper);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void fullStopSays(GameTestHelper helper) {
        GunTests.says(helper, FullStop.GUN, PUNCTUATION_ROW, PUNCTUATION_LAST * 100);
    }
}
