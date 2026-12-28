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
import com.killclaude.world.hub.Hub;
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

    /** Borrowing gives the weapon, asking again takes it back, and leaving takes everything. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void borrowedWeaponsGoBack(GameTestHelper helper) {
        ServerPlayer player = fakePlayer(helper.getLevel());
        var inv = player.getInventory();
        inv.clearContent();
        var bread = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 4);
        inv.setItem(8, bread);
        int racks = TrainingGround.weapons(player.server).size();
        if (racks <= WeaponLoot.all().size()) helper.fail("a weapon has no place on the racks");
        if (TrainingGround.pages(player.server) * com.killclaude.rooms.content.hub.HubRange.RACKS.size() < racks) helper.fail("the buttons don't reach every weapon");
        for (int i = 0; i < racks; i++) {
            TrainingGround.use(player, i);
            if (count(inv) < 2) helper.fail("nothing borrowed from rack " + i);
            TrainingGround.use(player, i);
            if (count(inv) != 1) helper.fail("rack " + i + " left something behind");
        }
        for (int i = 0; i < 4; i++) TrainingGround.use(player, i);
        TrainingGround.giveBack(player);
        if (count(inv) != 1 || inv.getItem(8).getCount() != 4) helper.fail("not everything went back, or too much");
        TestKit.leave(player);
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
        for (int i = 0; i < HubRange.RACKS.size(); i++) spots.add(TrainingGround.before(i).subtract(land.origin().getX(), 0, land.origin().getZ()));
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
