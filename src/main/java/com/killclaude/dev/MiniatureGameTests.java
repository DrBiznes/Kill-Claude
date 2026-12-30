package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.world.miniature.MiniWorld;
import com.killclaude.world.miniature.Unveiled;
import com.killclaude.world.miniature.WorldTableBlock;
import com.killclaude.world.miniature.WorldTables;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The worktables in the hub (docs/HUB.md §4a): who finds which, in whose way they are, and in what order a world is uncovered. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class MiniatureGameTests {
    private MiniatureGameTests() {}

    private static boolean solid(GameTestHelper helper, int world, ServerPlayer player) {
        BlockState table = WorldTables.BLOCK.get().defaultBlockState().setValue(WorldTableBlock.WORLD, world);
        // A bench is in everybody's way. What stands on it only in the way of whoever sees it.
        return table.getCollisionShape(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), CollisionContext.of(player)).max(net.minecraft.core.Direction.Axis.Y) > 1;
    }

    /** Two players in one hub: the second table is there for the one who has been to the first world, and not in the other's way. */
    @GameTest(template = "empty", batch = "profile")
    public static void eachPlayerHasTheirOwnTables(GameTestHelper helper) {
        ServerPlayer been = TestKit.fakePlayer(helper.getLevel()), fresh = TestKit.fakePlayer(helper.getLevel());
        MiniWorld first = MiniWorld.ALL.getFirst();
        Worlds.visit(been.getUUID(), first.id(), UUID.randomUUID());
        Worlds mine = Profiles.get(been, Worlds.PART);
        TestKit.check(helper, first.earned(mine) == MiniWorld.UNFINISHED && first.earned(Worlds.NONE) == MiniWorld.COVERED, "a visit uncovers the world for whoever made it");
        TestKit.check(helper, solid(helper, 0, been) && solid(helper, 0, fresh), "the first table stands for everybody");
        TestKit.check(helper, solid(helper, 1, been), "the next table is there after a visit");
        TestKit.check(helper, !solid(helper, 1, fresh), "somebody bumps into a world they can't see");
        TestKit.check(helper, !MiniWorld.stands(MiniWorld.ALL.size(), mine) && !MiniWorld.stands(WorldTableBlock.NO_WORLD, mine), "a table without a world");
        TestKit.check(helper, MiniWorld.ALL.stream().map(MiniWorld::place).distinct().count() == MiniWorld.ALL.size()
                && MiniWorld.ALL.stream().allMatch(world -> world.place() >= 0 && world.place() < com.killclaude.rooms.content.hub.HubWorlds.PLACES.size()), "two worlds on one place, or one on none");
        // Layer 3 is one of two worlds: both are there once somebody has been to layer 2.
        Worlds.visit(been.getUUID(), "sandbox", UUID.randomUUID());
        Worlds two = Profiles.get(been, Worlds.PART);
        for (int i = 0; i < MiniWorld.ALL.size(); i++) {
            TestKit.check(helper, MiniWorld.stands(i, two) && MiniWorld.stands(i, mine) == MiniWorld.ALL.get(i).layer() <= 2, "the table of " + MiniWorld.ALL.get(i).id());
        }
        TestKit.leave(been);
        TestKit.leave(fresh);
        helper.succeed();
    }

    /** A profile from before 0.2.2 knows The Cache, which is no world any more: it loads, keeps it, and nothing stands for it. */
    @GameTest(template = "empty", batch = "profile")
    public static void aWorldThatLeftTheGameIsKept(GameTestHelper helper) {
        ServerPlayer player = TestKit.fakePlayer(helper.getLevel());
        Worlds.visit(player.getUUID(), "cache", UUID.randomUUID());
        Worlds.beaten(player.getUUID(), "cache");
        com.killclaude.meta.Branches.finish(player.getUUID(), "finders_keepers");
        Worlds mine = Profiles.get(player, Worlds.PART);
        TestKit.check(helper, mine.hasBeaten("cache") && Profiles.get(player, com.killclaude.meta.Branches.PART).has("finders_keepers"), "the profile forgot a world this build doesn't have");
        TestKit.check(helper, com.killclaude.layout.Layers.find("cache") == null && MiniWorld.ALL.stream().noneMatch(world -> world.id().equals("cache"))
                && com.killclaude.rooms.content.hub.HubKeepers.BAYS.stream().noneMatch(bay -> bay.world().equals("cache")), "The Cache still has a place");
        for (int i = 0; i < MiniWorld.ALL.size(); i++) TestKit.check(helper, MiniWorld.stands(i, mine) == (MiniWorld.ALL.get(i).layer() <= 1), "a visit to a world that is gone opened the table of " + MiniWorld.ALL.get(i).id());
        TestKit.check(helper, com.killclaude.sound.Tracks.world("cache") != null, "nothing plays where a world is gone");
        TestKit.leave(player);
        helper.succeed();
    }

    /** Beaten on the first visit: first the sheet, then the rest, and then nothing more. */
    @GameTest(template = "empty", batch = "profile")
    public static void aWorldIsUncoveredStepByStep(GameTestHelper helper) {
        ServerPlayer player = TestKit.fakePlayer(helper.getLevel());
        MiniWorld world = MiniWorld.ALL.getFirst();
        TestKit.check(helper, WorldTables.next(world, Worlds.NONE, Unveiled.NONE) == -1, "nothing is uncovered before the first visit");
        Worlds.visit(player.getUUID(), world.id(), UUID.randomUUID());
        Worlds.beaten(player.getUUID(), world.id());
        Worlds mine = Profiles.get(player, Worlds.PART);
        Unveiled seen = Unveiled.NONE;
        for (int stage : new int[] {MiniWorld.UNFINISHED, MiniWorld.FINISHED}) {
            int next = WorldTables.next(world, mine, seen);
            TestKit.check(helper, next == stage, "next is " + next + ", expected " + stage);
            seen = seen.with(world.id(), next);
        }
        TestKit.check(helper, WorldTables.next(world, mine, seen) == -1 && seen.with(world.id(), MiniWorld.COVERED).equals(seen), "it goes on, or back");
        TestKit.leave(player);
        helper.succeed();
    }

    /** What comes from a guest's computer is put right or dropped. */
    @GameTest(template = "empty", batch = "profile")
    public static void nonsenseIsDropped(GameTestHelper helper) {
        ProfilePart<Unveiled> part = Unveiled.PART;
        Unveiled odd = new Unveiled(Map.of("terraces", 99, "Not an id!", 1, "sandbox", -4));
        TestKit.check(helper, odd.get("terraces") == MiniWorld.FINISHED && odd.get("sandbox") == MiniWorld.COVERED && odd.worlds().size() == 2, "kept " + odd + " in " + part.id());
        helper.succeed();
    }
}
