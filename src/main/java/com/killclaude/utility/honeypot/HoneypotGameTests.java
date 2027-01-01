package com.killclaude.utility.honeypot;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.utility.UtilityModule;
import com.killclaude.utility.logicbomb.UtilityBench;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Honeypot (docs/UTILITIES.md). */
@GameTestHolder(KillClaude.MODID)
public final class HoneypotGameTests {
    private HoneypotGameTests() {}

    private static final BlockPos AT = new BlockPos(-20, 102, -20);

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "honeypot_lure", timeoutTicks = 300)
    public static void enemiesHuntThePotUntilItBursts(GameTestHelper helper) {
        UtilityBench b = new UtilityBench(helper, AT);
        KcEnemyEntity token = (KcEnemyEntity) b.enemy(KcIds.TOKEN, b.at(5, 0, 8), true);
        double[] before = {0, 0};
        b.hold(new ItemStack(UtilityModule.HONEYPOT.get(), 2));
        helper.startSequence()
                // Out of its spawning, it goes for the player.
                .thenExecuteAfter(40, () -> {
                    b.check(token.huntedPlayer() == b.player, "it should hunt the player first: " + token.huntedPlayer());
                    b.click(b.at(-4, 0, 7), false);
                })
                .thenExecuteAfter(30, () -> {
                    b.check(b.player.getMainHandItem().getCount() == 1, "one used");
                    b.check(token.huntedPlayer() instanceof FakePlayer, "it should hunt the pot: " + token.huntedPlayer());
                    var pots = b.level.getEntities(HoneypotItem.DECOY.get(), e -> e.distanceToSqr(token) < 400);
                    b.check(pots.size() == 1 && pots.get(0).resting(), "the pot should stand: " + pots);
                    before[0] = token.getHealth();
                    before[1] = token.distanceTo(pots.get(0));
                    // Held there, so that the burst finds it.
                    token.setNoAi(true);
                    token.teleportTo(pots.get(0).getX() + 2, token.getY(), pots.get(0).getZ());
                })
                .thenExecuteAfter(HoneypotEntity.LIFE, () -> {
                    b.check(b.level.getEntities(HoneypotItem.DECOY.get(), e -> e.distanceToSqr(token) < 400).isEmpty(), "it should have burst");
                    b.check(token.getHealth() < before[0] - HoneypotEntity.DAMAGE * 0.6, "the burst should hurt: " + token.getHealth());
                    token.setNoAi(false);
                })
                .thenExecuteAfter(20, () -> {
                    b.check(token.huntedPlayer() == b.player, "back to the player: " + token.huntedPlayer());
                    b.done();
                });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "honeypot_boss", timeoutTicks = 100)
    public static void bossesDoNotFallForIt(GameTestHelper helper) {
        UtilityBench b = new UtilityBench(helper, AT);
        var boss = EnemyEntities.all().stream().filter(e -> e.isBoss() && !e.isParked()).findFirst().orElseThrow();
        KcEnemyEntity made = (KcEnemyEntity) boss.get().create(b.level);
        b.check(!made.bait(new FakePlayer(b.level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "pot")), 100), boss.id() + " fell for a decoy");
        b.done();
    }
}
