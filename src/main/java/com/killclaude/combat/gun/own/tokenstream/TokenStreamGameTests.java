package com.killclaude.combat.gun.own.tokenstream;

import static com.killclaude.combat.gun.own.GunTests.hold;
import static com.killclaude.combat.gun.own.tokenstream.TokenStreamTuning.*;
import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.own.GunTests;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.dev.GunRange;
import com.killclaude.items.Tier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Token Stream does. That its damage stays what it was is {@code gun_balance_token_stream}'s to say, and that all its files are there {@code own_gun_token_stream}'s. */
@GameTestHolder(KillClaude.MODID)
public final class TokenStreamGameTests {
    private TokenStreamGameTests() {}

    /** Every gun's tests run by themselves, so no other gun's shots are about. */
    private static final String BATCH = "gun_token_stream";

    /** Token Stream: hits in a row climb. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void streamingClimbs(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 70, -10), 3);
        hold(range, TokenStream.GUN);
        float[] dealt = new float[2];
        for (int i = 0; i < 12; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 3, () -> {
                range.reset();
                check(helper, range.fire(), "shot " + shot);
            });
            if (i == 0 || i == 11) helper.runAtTickTime(7 + i * 3, () -> dealt[shot == 0 ? 0 : 1] = range.dealt());
        }
        helper.runAtTickTime(45, () -> {
            KillClaude.LOGGER.info("[weapons] token_stream: first hit {}, twelfth {}", dealt[0], dealt[1]);
            check(helper, dealt[0] > 0 && dealt[1] > dealt[0] * (1 + STREAM_PER_HIT * 8), "hits " + dealt[0] + " then " + dealt[1]);
            range.done(helper);
        });
    }

    /** The plain Token Stream: magazine, tier, and the bullets it drops with. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void tokenStreamBasics(GameTestHelper helper) {
        ItemStack gun = GunBuilds.create(TokenStream.GUN.id());
        check(helper, GunKit.magazineCapacity(gun) == TOKEN_STREAM_MAGAZINE, "magazine " + GunKit.magazineCapacity(gun));
        check(helper, TokenStream.GUN.tier() == Tier.COMMON, "tier");
        check(helper, WeaponLoot.ammoFor(gun).stream().mapToInt(ItemStack::getCount).sum() == 90, "ammo " + WeaponLoot.ammoFor(gun));
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void tokenStreamSays(GameTestHelper helper) {
        GunTests.says(helper, TokenStream.GUN, STREAM_PER_HIT * STREAM_MAX_HITS * 100);
    }
}
