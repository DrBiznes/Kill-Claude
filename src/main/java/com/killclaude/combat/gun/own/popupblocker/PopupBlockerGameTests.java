package com.killclaude.combat.gun.own.popupblocker;

import static com.killclaude.combat.gun.own.GunTests.hold;
import static com.killclaude.combat.gun.own.popupblocker.PopupBlockerTuning.*;
import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Pop-Up Blocker does. That its damage stays what it was is {@code gun_balance_popup_blocker}'s to say, and that all its files are there {@code own_gun_popup_blocker}'s. */
@GameTestHolder(KillClaude.MODID)
public final class PopupBlockerGameTests {
    private PopupBlockerGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_popup_blocker";

    /** Four windows stick, the fifth closes them all. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void windowsPileUp(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 126, -10), 3);
        hold(range, PopupBlocker.GUN);
        for (int i = 0; i < WINDOWS; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 8, () -> {
                if (shot == 0) range.reset();
                check(helper, range.fire(), "shot " + shot);
            });
            helper.runAtTickTime(11 + i * 8, () -> {
                int open = WindowShot.on(range.target()).size(), want = shot + 1 == WINDOWS ? 0 : shot + 1;
                check(helper, open == want, "after shot " + (shot + 1) + " there are " + open);
            });
        }
        helper.runAtTickTime(50, () -> {
            float want = (float) (WINDOW_DAMAGE * (WINDOWS + WINDOW_BANG));
            check(helper, GunRange.near(range.dealt(), want, 1), "dealt " + range.dealt() + ", not " + want);
            range.done(helper);
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void popupBlockerSays(GameTestHelper helper) {
        GunTests.says(helper, PopupBlocker.GUN, WINDOWS);
    }
}
