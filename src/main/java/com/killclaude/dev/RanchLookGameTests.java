package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The ranch's site plan, and the levels that are painted on it (docs/RANCH.md §7, §8). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class RanchLookGameTests {
    private RanchLookGameTests() {}

    private static List<RanchSites.Spot> spots() {
        List<RanchSites.Spot> out = new ArrayList<>(List.of(RanchSites.FLOWER_BED));
        for (Building one : Building.values()) out.add(RanchSites.of(one));
        return out;
    }

    /** No two may change the same block, and each finds level ground with nothing on it. */
    @GameTest(template = "empty")
    public static void ranchSitesAreFree(GameTestHelper helper) {
        List<RanchSites.Spot> all = spots();
        for (int i = 0; i < all.size(); i++) for (int k = 0; k < i; k++) {
            RanchSites.Spot one = all.get(i), other = all.get(k);
            each(one, (x, y, z) -> check(helper, !other.has(x, y, z), one.id() + " and " + other.id() + " both have " + x + " " + y + " " + z));
        }
        List<Building> yards = List.of(Building.TRAMPOLINE, Building.SPARRING_STAGE, Building.SWIMMING_POOL);
        List<AABB> stands = RanchSites.taken(Building::first);
        int g = (int) HubRanch.MIDDLE.y - 1;
        for (boolean after : new boolean[] {false, true}) {
            Site site = Levels.get(HubLayout.LAND.id(after)).join();
            for (RanchSites.Spot spot : all) {
                if (spot.id().equals(Building.KITCHEN.id()) || spot.id().equals(Building.SEWING_ROOM.id())) continue;
                // The flower bed is planted from the start (RanchGarden): only its ground is still asked for.
                boolean planted = spot == RanchSites.FLOWER_BED;
                each(spot, (x, y, z) -> {
                    if (y > g && planted) return;
                    if (y > g) check(helper, site.volume.isOpen(x, y, z), site.id + ": " + site.volume.at(x, y, z) + " stands on " + spot.id() + " at " + x + " " + y + " " + z);
                    // One more under it, or a pool would run out.
                    else check(helper, site.volume.isFull(x, y, z) && site.volume.isFull(x, y - 1, z), site.id + ": no ground under " + spot.id() + " at " + x + " " + y + " " + z);
                });
            }
        }
        for (Building one : yards) {
            RanchSites.Spot spot = RanchSites.of(one);
            AABB box = AABB.of(spot.box());
            stands.forEach(taken -> check(helper, !taken.intersects(box), spot.id() + " runs into what stands at " + taken));
            for (Vec3 toy : List.of(HubRanch.SEESAW.add(HubRanch.SEESAW_HALF, 0, 1), HubRanch.SEESAW.add(-HubRanch.SEESAW_HALF, 0, 1), HubRanch.BALL, HubRanch.BARREL.add(0, 0, HubRanch.BARREL_HALF),
                    HubRanch.BARREL.add(0, 0, -HubRanch.BARREL_HALF), spot.before(1))) check(helper, !box.contains(toy.add(0, 0.5, 0)), "a toy or the front of " + spot.id() + " is on it: " + toy);
        }
        check(helper, RanchSites.taken(one -> 1).size() == stands.size() + 4 && RanchSites.taken(one -> 3).size() == stands.size() + 4, "what is built takes no room");
        helper.succeed();
    }

    private interface Cell {
        void at(int x, int y, int z);
    }

    private static void each(RanchSites.Spot spot, Cell cell) {
        BoundingBox box = spot.box();
        for (int x = box.minX(); x <= box.maxX(); x++) for (int z = box.minZ(); z <= box.maxZ(); z++) for (int y = box.minY(); y <= box.maxY(); y++) if (spot.has(x, y, z)) cell.at(x, y, z);
    }

    /** What is built stays on its own spot, at every level and in both versions of the hub. */
    @GameTest(template = "empty")
    public static void ranchPaintersKeepToTheirSites(GameTestHelper helper) {
        for (boolean after : new boolean[] {false, true}) {
            Site site = Levels.get(HubLayout.LAND.id(after)).join();
            for (Building one : Building.values()) for (int level = 1; level <= Building.TOP; level++) {
                List<String> strays = RanchLook.strays(site, one, level);
                check(helper, strays.isEmpty(), one.id() + " " + level + " paints outside of its spot: " + strays);
            }
        }
        helper.succeed();
    }

    /** A basin as deep as the level with a fence round it, a post as high as twice that, a word on a sign, and one block where it has no business. */
    private static void sample(Sculpt s, RanchSites.Spot spot, int level) {
        BoundingBox b = spot.box();
        int f = spot.feet();
        s.box(b.minX(), f, b.minZ(), b.maxX(), f, b.maxZ(), Blocks.SPRUCE_FENCE);
        s.clear(b.minX() + 1, f, b.minZ() + 1, b.maxX() - 1, f, b.maxZ() - 1);
        s.box(b.minX() + 2, f - level, b.minZ() + 2, b.maxX() - 2, f - 1, b.maxZ() - 2, Blocks.WATER);
        s.box(b.minX() + 1, f, b.minZ() + 1, b.minX() + 1, f + level * 2 - 1, b.minZ() + 1, Blocks.STRIPPED_OAK_LOG);
        s.set(b.minX() - 1, f, b.minZ(), Blocks.GOLD_BLOCK);
    }

    /** Up, down and back to the meadow, leaving nothing of another level, and with somebody standing in the way. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void ranchLevelsArePainted(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Site land = Levels.get(HubLayout.LAND.id(true)).join();
        RanchSites.Spot spot = RanchSites.of(Building.SWIMMING_POOL);
        BoundingBox b = spot.box();
        BlockPos from = land.world(new BlockPos(b.minX(), b.minY(), b.minZ())), to = land.world(new BlockPos(b.maxX(), b.maxY(), b.maxZ()));
        for (int x = (from.getX() >> 4) - 1; x <= (to.getX() >> 4) + 1; x++) for (int z = (from.getZ() >> 4) - 1; z <= (to.getZ() >> 4) + 1; z++) level.setChunkForced(x, z, true);
        helper.runAfterDelay(40, () -> {
            RanchLook.put(level, land, spot, null, 0);
            check(helper, others(level, land, spot) == 0, "the empty meadow isn't there");
            // One where the post will be, one on free ground.
            Pig stuck = pig(level, land.world(new Vec3(b.minX() + 1.5, spot.feet(), b.minZ() + 1.5))), free = pig(level, land.world(spot.before(2)));
            Vec3 was = free.position();
            RanchLook.put(level, land, spot, RanchLookGameTests::sample, 3);
            int f = spot.feet();
            check(helper, at(level, land, b.minX() + 1, f + 5, b.minZ() + 1).is(Blocks.STRIPPED_OAK_LOG) && at(level, land, b.minX() + 1, f + 6, b.minZ() + 1).isAir(), "no post of level 3");
            check(helper, at(level, land, b.minX() + 3, f - 3, b.minZ() + 3).is(Blocks.WATER) && at(level, land, b.minX() + 3, f - 4, b.minZ() + 3).isSolid(), "no basin of level 3");
            BlockState fence = at(level, land, b.minX() + 4, f, b.minZ());
            check(helper, fence.is(Blocks.SPRUCE_FENCE) && fence.getValue(BlockStateProperties.EAST) && fence.getValue(BlockStateProperties.WEST) && !fence.getValue(BlockStateProperties.SOUTH), "the fence isn't joined: " + fence);
            check(helper, !at(level, land, b.minX() - 1, f, b.minZ()).is(Blocks.GOLD_BLOCK), "it was painted outside of its spot");
            check(helper, level.noBlockCollision(stuck, stuck.getBoundingBox().deflate(0.02)) && stuck.position().distanceTo(land.world(spot.before(1))) < 4, "one is stuck in the post at " + stuck.position());
            check(helper, free.position().distanceTo(was) < 1, "one was moved that stood in nobody's way");
            RanchLook.put(level, land, spot, RanchLookGameTests::sample, 1);
            check(helper, at(level, land, b.minX() + 1, f + 2, b.minZ() + 1).isAir() && at(level, land, b.minX() + 3, f - 2, b.minZ() + 3).isSolid(), "something of level 3 is left at level 1");
            RanchLook.put(level, land, spot, null, 0);
            check(helper, others(level, land, spot) == 0, others(level, land, spot) + " blocks were left on the meadow");
            stuck.discard();
            free.discard();
            for (int x = (from.getX() >> 4) - 1; x <= (to.getX() >> 4) + 1; x++) for (int z = (from.getZ() >> 4) - 1; z <= (to.getZ() >> 4) + 1; z++) level.setChunkForced(x, z, false);
            helper.succeed();
        });
    }

    private static Pig pig(ServerLevel level, Vec3 at) {
        Pig pig = new Pig(EntityType.PIG, level);
        pig.setNoAi(true);
        pig.moveTo(at);
        level.addFreshEntity(pig);
        return pig;
    }

    private static BlockState at(ServerLevel level, Site land, int x, int y, int z) {
        return level.getBlockState(land.world(new BlockPos(x, y, z)));
    }

    /** How many blocks of the spot are not the hub's own. */
    private static int others(ServerLevel level, Site land, RanchSites.Spot spot) {
        int[] n = {0};
        each(spot, (x, y, z) -> {
            if (at(level, land, x, y, z) != land.volume.at(x, y, z)) n[0]++;
        });
        return n[0];
    }

    /** Without an owner of the world it is whoever came first of those still here. */
    @GameTest(template = "empty")
    public static void ranchIsTheHosts(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer first = TestKit.fakePlayer(helper.getLevel()), second = TestKit.fakePlayer(helper.getLevel());
        List<UUID> joined = List.of(UUID.randomUUID(), first.getUUID(), second.getUUID());
        check(helper, RanchLook.host(server, joined) == first, "the host is " + RanchLook.host(server, joined));
        TestKit.leave(first);
        check(helper, RanchLook.host(server, joined) == second, "after the first left the host is " + RanchLook.host(server, joined));
        TestKit.leave(second);
        check(helper, RanchLook.host(server, joined) == null, "somebody who left is the host");
        check(helper, RanchLook.level(helper.getLevel(), Building.KITCHEN) == 1 && RanchLook.level(helper.getLevel(), Building.RAILWAY) == 0, "something stands outside of the hub");
        helper.succeed();
    }
}
