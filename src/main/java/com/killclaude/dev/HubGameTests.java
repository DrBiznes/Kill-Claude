package com.killclaude.dev;

import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRange;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.loadout.TestLoadout;
import com.killclaude.world.hub.PracticeDummy;
import com.killclaude.world.hub.TrainingGround;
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
        ServerLevel level = TestKit.arena(helper);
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
            TestKit.leave(player);
            if (health >= PracticeDummy.HEALTH) helper.fail("the dummy took no damage");
            if (moved > 0.05) helper.fail("the dummy moved " + moved);
            helper.succeed();
        });
    }

    /** One on a rail goes on between its two ends, whatever is done to it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void railDummiesKeepToTheRail(GameTestHelper helper) {
        ServerLevel level = TestKit.arena(helper);
        Vec3 a = floor(helper, new BlockPos(40, 78, -10)).getCenter().add(0, 0.5, 0);
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, a.x, a.y, a.z - 3, java.util.Set.of(), 0, 0);
        PracticeDummy dummy = Hub.DUMMY.get().create(level);
        dummy.post(a, a.add(3, 0, 0), 1, 90);
        level.addFreshEntity(dummy);
        double[] far = {0, 0};
        helper.onEachTick(() -> {
            far[0] = Math.max(far[0], dummy.getX() - a.x);
            far[1] = Math.max(far[1], Math.max(Math.abs(dummy.getZ() - a.z), Math.abs(dummy.getY() - a.y)));
        });
        helper.runAtTickTime(15, () -> dummy.knockback(2, -1, 3));
        helper.runAtTickTime(60, () -> {
            dummy.discard();
            TestKit.leave(player);
            if (far[0] < 2.8 || far[0] > 3.01) helper.fail("it went " + far[0] + " of 3 blocks");
            if (far[1] > 0.05) helper.fail("it left the rail by " + far[1]);
            helper.succeed();
        });
    }

    /** The test loadout (docs/HUB.md §2c): taking and putting back, stacking, trying a kit, and Clear leaves the kit and nothing else. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void theTestLoadoutClearsToTheKit(GameTestHelper helper) {
        ServerLevel level = TestKit.arena(helper);
        ServerPlayer player = fakePlayer(helper.getLevel());
        BlockPos base = floor(helper, new BlockPos(44, 78, -10));
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, java.util.Set.of(), 0, 0);
        var inv = player.getInventory();
        StartingSet mine = StartingSet.REVOLVER;
        Loadouts.choose(player, mine);
        int kit = count(inv);
        try {
            if (TestLoadout.holds(player)) helper.fail("a kit counts as taken at the range");
            for (WeaponLoot.Entry entry : WeaponLoot.all()) {
                if (TestLoadout.weapon(player, entry.id()) == null || TestLoadout.count(player, entry.id()) != 1) helper.fail("nothing taken of " + entry.id());
                TestLoadout.weapon(player, entry.id());
                if (count(inv) != kit || TestLoadout.holds(player)) helper.fail(entry.id() + " left something behind");
            }
            String passive = com.killclaude.items.Passive.values()[0].id;
            for (int i = 0; i < 3; i++) TestLoadout.item(player, passive, true);
            TestLoadout.item(player, passive, false);
            if (TestLoadout.count(player, passive) != 2) helper.fail("three copies and one back are " + TestLoadout.count(player, passive));
            TestLoadout.weapon(player, WeaponLoot.all().getFirst().id());
            if (TestLoadout.weapon(player, "no_such_weapon") != null) helper.fail("it hands out what does not exist");
            TestLoadout.kit(player, StartingSet.WAND);
            if (Loadouts.get(player) != mine) helper.fail("trying a kit changed the one runs start with");
            if (inv.countItem(StartingSet.WAND.startingItems().getFirst().getItem()) == 0 || TestLoadout.count(player, passive) != 0) helper.fail("a kit to try did not take the place of everything");
            if (!TestLoadout.clear(player) || TestLoadout.holds(player)) helper.fail("Clear left something from the range");
            if (count(inv) != kit || !inv.contains(mine.startingItems().getFirst())) helper.fail("after Clear they don't hold their kit and nothing else");
            if (TestLoadout.clear(player)) helper.fail("Clear found something twice");
        } finally {
            TestKit.leave(player);
        }
        helper.succeed();
    }

    /** His screen puts groups of dummies up and away, and only those. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void everyDummyIsInAGroup(GameTestHelper helper) {
        java.util.Set<HubRange.Group> seen = java.util.EnumSet.noneOf(HubRange.Group.class);
        for (HubLayout.Dummy post : HubLayout.LAND.dummies()) {
            HubRange.Group group = HubRange.group(post);
            if (group == null) helper.fail("a dummy his screen can't put away at " + post.at());
            else seen.add(group);
        }
        if (seen.size() != HubRange.Group.values().length) helper.fail("a group without dummies: " + seen);
        helper.succeed();
    }

    private static int count(net.minecraft.world.entity.player.Inventory inv) {
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (!inv.getItem(i).isEmpty()) n++;
        return n;
    }

    /** On the new land, in both versions: everybody the code puts somewhere has a floor and room there. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void everySpotOnTheLandIsFree(GameTestHelper helper) {
        HubLayout land = HubLayout.LAND;
        java.util.List<Vec3> spots = new java.util.ArrayList<>();
        land.teachers().forEach(t -> spots.add(t.at()));
        for (HubLayout.Dummy d : land.dummies()) for (int i = 0; i <= 12; i++) spots.add(d.at().lerp(d.to(), i / 12.0));
        for (int i = 0; i < 4; i++) spots.add(land.row().add((i - 1.5) * 2.3, 0, 0));
        spots.add(TrainingGround.before().subtract(land.origin().getX(), 0, land.origin().getZ()));
        for (boolean after : new boolean[] {false, true}) {
            Site site = Levels.get(land.id(after)).join();
            java.util.List<Vec3> all = new java.util.ArrayList<>(spots);
            all.addAll(site.labels.values());
            for (Vec3 at : all) {
                BlockPos feet = BlockPos.containing(at.add(0, 0.6, 0));
                if (!site.volume.isOpen(feet.getX(), feet.getY(), feet.getZ()) || !site.volume.isOpen(feet.getX(), feet.getY() + 1, feet.getZ())) helper.fail(site.id + ": something stands in the way at " + at);
                if (site.volume.isOpen(feet.getX(), feet.getY() - 1, feet.getZ())) helper.fail(site.id + ": no floor at " + at);
            }
        }
        helper.succeed();
    }
}
