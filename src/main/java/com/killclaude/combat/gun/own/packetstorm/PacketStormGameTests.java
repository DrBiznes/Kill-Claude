package com.killclaude.combat.gun.own.packetstorm;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.dev.GunRange;
import net.minecraft.core.BlockPos;
import static com.killclaude.dev.TestKit.check;
import com.killclaude.combat.gun.own.Charge;
import net.minecraft.world.item.ItemStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Packet Storm does. That its damage stays what it was is {@code gun_balance_packet_storm}'s to say, and that all its files are there {@code own_gun_packet_storm}'s. */
@GameTestHolder(KillClaude.MODID)
public final class PacketStormGameTests {
    private PacketStormGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_packet_storm";

    /** It fires, hits the one in front of it, and has fewer rounds after. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void packetStormHits(GameTestHelper helper) {
        GunTests.hits(helper, PacketStorm.GUN);
    }

    /** There is something to see on the bullet's way, and it is gone when the bullet has arrived. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void packetStormIsSeen(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 100, -10), 5);
        GunTests.hold(range, PacketStorm.GUN);
        helper.runAtTickTime(8, () -> {
            range.reset();
            check(helper, range.fire(), "did not fire");
            check(helper, !GunTests.flying(range, LetterShot.class).isEmpty(), "nothing to see");
        });
        helper.runAtTickTime(30, () -> {
            check(helper, GunTests.flying(range, LetterShot.class).isEmpty(), "it is still there");
            range.done(helper);
        });
    }

    /** The shot that fills the meter is the big one, and the count starts again. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void packetStormPaysOff(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(64, 100, -10), 5);
        ItemStack gun = GunTests.hold(range, PacketStorm.GUN);
        helper.runAtTickTime(8, () -> {
            Charge.set(gun, PacketStormTuning.EXPRESS_EVERY - 1);
            range.reset();
            check(helper, range.fire(), "did not fire");
            var seen = GunTests.flying(range, LetterShot.class);
            check(helper, !seen.isEmpty() && seen.stream().allMatch(LetterShot::big), "not the big one");
            check(helper, Charge.get(range.player().getMainHandItem()) == 0, "the count stayed");
        });
        helper.runAtTickTime(30, () -> range.done(helper));
    }
}
