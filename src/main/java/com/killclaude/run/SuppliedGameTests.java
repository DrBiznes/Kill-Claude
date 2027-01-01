package com.killclaude.run;

import com.killclaude.KillClaude;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Who has had this layer's Stop Button goes into the save, and not on into the next layer. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SuppliedGameTests {
    private SuppliedGameTests() {}

    @GameTest(template = "empty", batch = "supply")
    public static void topUpIsOncePerLayer(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        Progress before = new Progress();
        UUID player = new UUID(5, 6);
        before.supplied.add(player);
        Progress again = new Progress(), next = new Progress();
        again.load(before.save(registries), 1, registries);
        next.load(before.carry(registries), 1, registries);
        helper.assertTrue(again.supplied.contains(player), "going on from a save would give another");
        helper.assertTrue(next.supplied.isEmpty(), "the next layer would give none");
        helper.succeed();
    }
}
