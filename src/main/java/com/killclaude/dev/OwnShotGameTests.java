package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunBuilds;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What our own guns' shots have in common (docs/m1b/arsenal.md §2c). What each does by itself is tested in its own folder, {@code combat/gun/own}. */
@GameTestHolder(KillClaude.MODID)
public final class OwnShotGameTests {
    private OwnShotGameTests() {}

    /** Our own shots know a boss's coupling too. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "bosses", timeoutTicks = 1600)
    public static void ownShotsUncoupleTheStationmaster(GameTestHelper helper) {
        BossGameTests.shootTheCoupling(helper, new BlockPos(-52, 110, -10), java.util.stream.Stream.of("duck_launcher", "popup_blocker", "not_found")
                .map(gun -> BossGameTests.gun(GunBuilds.create(gun))).toList());
    }
}
