package com.killclaude.dev;

import static com.killclaude.dev.TestKit.fakePlayer;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.rooms.content.hub.HubArena;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.world.hub.arena.Arena;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The hub's PvP arena (docs/HUB.md §2b), with two players who aren't there. */
@GameTestHolder(KillClaude.MODID)
public final class ArenaGameTests {
    private ArenaGameTests() {}

    /**
     * Two walk into the ring: each holds the kit and nothing else, neither can be hit during the pause, then hits land and
     * are counted, the hub leaves a hurt fighter hurt, and a beaten one stands at the arch alive, with a round for the other.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void ringCountsRoundsAndNobodyDies(GameTestHelper helper) {
        // The test server has no hub: the same ring, in the test arena.
        ServerLevel hub = TestKit.arena(helper);
        Vec3 middle = TestKit.floor(helper, new net.minecraft.core.BlockPos(60, 78, -40)).getCenter().add(0, 0.5, 0), arch = middle.add(HubArena.ARCH.subtract(HubArena.MIDDLE));
        Arena.standIn(hub, middle);
        ServerPlayer a = fakePlayer(helper.getLevel()), b = fakePlayer(helper.getLevel());
        Runnable leave = () -> {
            TestKit.leave(a);
            TestKit.leave(b);
            Arena.standIn(null, Vec3.ZERO);
        };
        a.teleportTo(hub, middle.x - 2, middle.y, middle.z, java.util.Set.of(), -90, 0);
        b.teleportTo(hub, middle.x + 2, middle.y, middle.z, java.util.Set.of(), 90, 0);
        // On the test server everybody is in creative mode, and can't be hurt.
        a.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        b.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        // Nobody's game answers that they have arrived, and until then they can't be hurt either.
        a.hasChangedDimension();
        b.hasChangedDimension();
        // What somebody brings along from the range.
        a.getInventory().add(new ItemStack(Items.DIAMOND_SWORD));
        helper.runAtTickTime(5, () -> {
            String wrong = !Arena.fights(a) || !Arena.fights(b) ? "walking in did not put them in the ring"
                    : a.getInventory().countItem(Items.DIAMOND_SWORD) > 0 ? "what was brought along is still there"
                    : !ItemStack.isSameItem(a.getInventory().getItem(0), Loadouts.get(a).startingItems().getFirst()) ? "the kit is not in hand"
                    : KitTargeting.isValidTarget(a, b) ? "they can be hit before the pause is over" : null;
            if (wrong == null) return;
            leave.run();
            helper.fail(wrong);
        });
        helper.runAtTickTime(80, () -> {
            boolean may = KitTargeting.isValidTarget(a, b);
            Combat.api().damage(DamageEvent.of(a, b, KcIds.BLADE, DamageEvent.Kind.MELEE, 4).noCrit());
            if (may && Arena.hits(a) == 1 && b.getHealth() < b.getMaxHealth()) return;
            String wrong = "a hit did not land: allowed " + may + ", hits " + Arena.hits(a) + ", health " + b.getHealth();
            leave.run();
            helper.fail(wrong);
        });
        helper.runAtTickTime(110, () -> {
            boolean stillHurt = Arena.fights(b);
            Combat.api().damage(DamageEvent.of(a, b, KcIds.BLADE, DamageEvent.Kind.MELEE, 1000).noCrit());
            String wrong = !stillHurt ? "standing in the ring did not keep them in it"
                    : !b.isAlive() || b.getHealth() < b.getMaxHealth() ? "the beaten one is not alive and whole"
                    : Arena.fights(b) ? "the beaten one is still in the ring"
                    : b.position().distanceTo(arch) > 1 ? "the beaten one is not at the arch but at " + b.position()
                    : Arena.rounds(a) != 1 ? "the round was not counted: " + Arena.rounds(a)
                    : KitTargeting.isValidTarget(a, b) ? "somebody outside the ring can be hit" : null;
            leave.run();
            if (wrong != null) helper.fail(wrong);
            else helper.succeed();
        });
    }
}
