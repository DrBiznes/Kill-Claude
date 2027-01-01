package com.killclaude.world.hub.opening;

import com.killclaude.KillClaude;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class FirstTimesGameTests {
    private FirstTimesGameTests() {}

    @GameTest(template = "empty")
    public static void firstCardsWaitForPeaceAndShowOnce(GameTestHelper helper) {
        int seen = 0;
        for (FirstTimes.Card card : FirstTimes.Card.values()) {
            helper.assertTrue(!FirstTimes.canShow(seen, card, false, true), "a card opened during combat");
            helper.assertTrue(!FirstTimes.canShow(seen, card, true, false), "a card overlaid another card");
            helper.assertTrue(FirstTimes.canShow(seen, card, false, false), "an unseen card did not open");
            seen |= 1 << card.ordinal();
            helper.assertTrue(!FirstTimes.canShow(seen, card, false, false), "a card appeared again");
            helper.assertTrue(FirstTimes.canShow(0, card, false, false), "one player's card counted for a friend");
        }
        helper.succeed();
    }
}
