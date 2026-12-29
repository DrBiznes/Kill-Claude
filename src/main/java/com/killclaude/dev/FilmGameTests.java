package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BossEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Who a boss's film waits for (docs/CAMERA.md §4a). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class FilmGameTests {
    private FilmGameTests() {}

    /** One of two can't skip it, both can, and whoever has left isn't asked. */
    @GameTest(template = "empty", batch = "films", timeoutTicks = 200)
    public static void aPartySkipsABossFilmTogether(GameTestHelper helper) {
        UUID first = UUID.randomUUID(), second = UUID.randomUUID();
        List<UUID> both = List.of(first, second);
        Set<UUID> left = new HashSet<>();
        BossEntity boss = comesIn(helper, 1), other = comesIn(helper, 2);
        boss.watchersAreHere(id -> true);
        other.watchersAreHere(id -> !left.contains(id));
        boss.film(60, 18, both);
        other.film(60, 18, both);
        boss.votes(first);
        other.votes(first);
        helper.runAfterDelay(10, () -> {
            if (!boss.waits() || boss.votes() != 1) helper.fail("One of two skipped the film: waits " + boss.waits() + ", votes " + boss.votes());
            boss.votes(second);
            // The second one leaves instead.
            left.add(second);
        });
        // The bosses notice on their own next tick, whenever the server gets to it.
        helper.runAfterDelay(11, () -> helper.succeedWhen(() -> {
            if (boss.waits() || !boss.watchers().isEmpty()) helper.fail("Both wanted it skipped and the boss still waits");
            if (other.waits() || !other.watchers().isEmpty()) helper.fail("The boss waits for a vote from somebody who has left");
            boss.discard();
            other.discard();
        }));
    }

    private static BossEntity comesIn(GameTestHelper helper, int x) {
        BossEntity boss = EnemyEntities.HALL_MONITOR.get().create(helper.getLevel());
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(x, 2, 2)));
        boss.moveTo(at.x, at.y, at.z, 0, 0);
        helper.getLevel().addFreshEntity(boss);
        return boss;
    }
}
