package com.killclaude.dev;

import static com.killclaude.dev.ArsenalGameTests.fakePlayer;
import static com.killclaude.dev.ArsenalGameTests.floor;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.PracticeDummy;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The hub's own things (docs/HUB.md). The walk through it is {@code client/dev/HubSelfTest}. */
@GameTestHolder(KillClaude.MODID)
public final class HubGameTests {
    private HubGameTests() {}

    /** A practice dummy takes the damage and stays where it stands, however it is hit. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void dummiesStayPut(GameTestHelper helper) {
        ServerLevel level = ArsenalGameTests.arena(helper);
        BlockPos base = floor(helper, new BlockPos(40, 78, -10));
        Vec3 post = base.getCenter().add(0, 0.5, 0);
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, post.x - 2, post.y, post.z, java.util.Set.of(), -90, 0);
        PracticeDummy dummy = Hub.DUMMY.get().create(level);
        dummy.moveTo(post);
        level.addFreshEntity(dummy);
        helper.runAtTickTime(10, () -> {
            Combat.api().damage(DamageEvent.of(player, dummy, KcIds.BLADE, DamageEvent.Kind.MELEE, 10).knockback(new Vec3(2, 0.8, 1)));
            dummy.knockback(2, -1, 0);
            dummy.push(1, 1, 1);
        });
        helper.runAtTickTime(30, () -> {
            float health = dummy.getHealth();
            double moved = dummy.position().distanceTo(post);
            dummy.discard();
            ArsenalGameTests.leave(player);
            if (health >= PracticeDummy.HEALTH) helper.fail("the dummy took no damage");
            if (moved > 0.05) helper.fail("the dummy moved " + moved);
            helper.succeed();
        });
    }
}
