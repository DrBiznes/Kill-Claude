package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.hub.HubLedge;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.plane.PaperPlaneEntity;
import com.killclaude.world.plane.PlaneFlight;
import com.killclaude.world.plane.PlaneModule;
import com.killclaude.world.plane.Planes;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The paper plane: how far it flies, that the hub's deck throws it into open air, and a flight from a click to the ground. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class PlaneGameTests {
    private PlaneGameTests() {}

    /** Flies with the nose held one way and says how far it got and how high it ever was, by the time it has lost {@code drop} blocks. */
    private static double[] glide(float pitch, double drop, int most) {
        float yaw = 0, tip = 0;
        double speed = PlaneFlight.LAUNCH, far = 0, y = 0, highest = 0, fastest = 0;
        int t = 0;
        for (; t < most && y > -drop; t++) {
            PlaneFlight.Step step = PlaneFlight.step(yaw, tip, speed, 0, pitch, t);
            yaw = step.yaw();
            tip = step.pitch();
            speed = step.speed();
            far += step.move().horizontalDistance();
            y += step.move().y;
            highest = Math.max(highest, y);
            fastest = Math.max(fastest, speed);
        }
        return new double[] {far, highest, fastest, t, y};
    }

    /** From the ledge's height it crosses the island and no more, diving is faster, and nobody climbs away. */
    @GameTest(template = "empty")
    public static void aPaperPlaneOnlyComesDown(GameTestHelper helper) {
        double[] level = glide(4, 60, 4000), dive = glide(45, 60, 4000), climb = glide(-90, 60, 4000);
        KillClaude.LOGGER.info("[plane] 60 blocks down: {} blocks in {} ticks held level, {} in {} diving (fastest {}), {} in {} with the nose up (highest {})",
                (int) level[0], (int) level[3], (int) dive[0], (int) dive[3], dive[2], (int) climb[0], (int) climb[3], climb[1]);
        helper.assertTrue(level[0] > 250 && level[0] < 700, "held level it goes " + level[0] + " blocks");
        helper.assertTrue(level[3] > 20 * 15, "the flight is over after " + level[3] + " ticks");
        helper.assertTrue(dive[3] < level[3] / 3 && dive[2] <= PlaneFlight.FASTEST, "a dive takes " + dive[3] + " ticks at up to " + dive[2]);
        helper.assertTrue(climb[4] <= -60 && climb[1] < 12, "with the nose up it gets " + climb[1] + " blocks above the deck and ends at " + climb[4]);
        // Up and down again and again never gains anything.
        float yaw = 0, tip = 0;
        double speed = PlaneFlight.LAUNCH, y = 0, highest = 0;
        for (int t = 0; t < 2000 && y > -60; t++) {
            PlaneFlight.Step step = PlaneFlight.step(yaw, tip, speed, 0, t / 40 % 2 == 0 ? 50 : -35, t);
            tip = step.pitch();
            speed = step.speed();
            y += step.move().y;
            highest = Math.max(highest, y);
        }
        helper.assertTrue(highest < 12 && y <= -60, "diving and pulling up gets it " + highest + " blocks above the deck");
        helper.succeed();
    }

    /** In both versions of the hub the plane waits on the deck, and the air it is thrown into is empty for a long way. */
    @GameTest(template = "empty", batch = "levels", timeoutTicks = 100)
    public static void theLedgeThrowsIntoOpenAir(GameTestHelper helper) {
        Planes.Pad pad = HubLedge.field().pads().get(0);
        for (boolean before : new boolean[] {true, false}) {
            Site site = Levels.get(before ? "homestead_before" : "homestead").join();
            BlockPos feet = BlockPos.containing(pad.at());
            helper.assertTrue(!site.volume.isAir(feet.getX(), feet.getY() - 1, feet.getZ()) && site.volume.isAir(feet.getX(), feet.getY(), feet.getZ()), site.id + ": the plane doesn't lie on the deck at " + feet.toShortString());
            float yaw = pad.yaw(), tip = 0;
            double speed = PlaneFlight.LAUNCH;
            Vec3 at = pad.at();
            for (int t = 0; t < 100; t++) {
                PlaneFlight.Step step = PlaneFlight.step(yaw, tip, speed, yaw, 0, t);
                speed = step.speed();
                at = at.add(step.move());
                if (t < 3) continue;
                for (double[] off : new double[][] {{0, 0.1}, {0, 1.2}, {-1.4, 2.6}, {1.4, 2.6}, {0, 2.6}}) {
                    BlockPos p = BlockPos.containing(at.add(off[0], off[1], 0));
                    helper.assertTrue(site.volume.isAir(p.getX(), p.getY(), p.getZ()), site.id + ": " + site.volume.at(p.getX(), p.getY(), p.getZ()) + " in the plane's way at " + p.toShortString());
                }
            }
        }
        helper.succeed();
    }

    /** A click, a flight steered by hand down to a floor, and standing there; the pad has a new plane; whoever drops out wakes up on the deck. */
    @GameTest(template = "empty", batch = "plane", timeoutTicks = 400)
    public static void aFlightFromAClickToTheGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(BlockPos.ZERO).above(40);
        for (int x = -1; x <= 1; x++) for (int z = -3; z <= 0; z++) level.setBlock(base.offset(x, 0, z), Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
        // Something to come down on, wherever in the glide that is.
        for (int x = -2; x <= 2; x++) for (int z = 1; z <= 60; z++) level.setBlock(base.offset(x, -6, z), Blocks.STONE.defaultBlockState(), 3);
        Planes.Pad pad = new Planes.Pad(Vec3.atBottomCenterOf(base.above()), 0);
        net.minecraft.world.level.ChunkPos here = new net.minecraft.world.level.ChunkPos(base);
        net.minecraft.world.level.ChunkPos.rangeClosed(here, 3).forEach(c -> level.setChunkForced(c.x, c.z, true));
        Planes.onTrial = new Planes.Field(List.of(pad), pad.at(), 500);
        // Not in the level: Sable can't greet a player without a client. A plane takes them all the same.
        ServerPlayer[] party = new ServerPlayer[2];
        for (int i = 0; i < 2; i++) {
            GameProfile name = new GameProfile(UUID.randomUUID(), "plane" + i);
            party[i] = new ServerPlayer(level.getServer(), level, name, ClientInformation.createDefault());
            party[i].connection = new FakePlayer(level, name).connection;
            party[i].setPos(pad.at().add(0, 0, -2));
        }
        PaperPlaneEntity first = PaperPlaneEntity.park(level, pad);
        helper.assertTrue(first.interact(party[0], InteractionHand.MAIN_HAND).consumesAction() && party[0].getVehicle() == first && first.isFlying(), "a click doesn't put them in it");
        helper.assertTrue(!first.interact(party[1], InteractionHand.MAIN_HAND).consumesAction(), "a second rider got into a plane in the air");
        // What the rider's client does, twenty times a second: looking a little down.
        for (int t = 1; t < 120; t++) helper.runAfterDelay(t, () -> {
            if (!first.isRemoved()) first.fly(0, 20);
        });
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(first.isRemoved() && !party[0].isPassenger(), "the plane is still there after it met the floor at " + first.position());
            double under = party[0].getY() - (base.getY() - 5);
            helper.assertTrue(Math.abs(under) < 1.5 && party[0].getZ() > base.getZ() + 8, "its rider stands at " + party[0].position());
            PaperPlaneEntity next = Planes.waiting(level, pad);
            helper.assertTrue(next == null, "a plane lies ready though nobody is near");
            // Nobody is in the level to be near, so the second one is put out by hand.
            PaperPlaneEntity second = PaperPlaneEntity.park(level, pad);
            helper.assertTrue(second.board(party[1]), "the second rider was left behind");
            for (int i = 0; i < 30; i++) second.fly(0, 0);
            NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(party[1]));
            helper.assertTrue(party[1].position().distanceTo(pad.at()) < 0.1 && !party[1].isPassenger() && second.isRemoved(), "whoever drops out wakes up at " + party[1].position());
            helper.assertTrue(level.getEntities(PlaneModule.PLANE.get(), e -> true).isEmpty(), "a plane is left over");
            net.minecraft.world.level.ChunkPos.rangeClosed(here, 3).forEach(c -> level.setChunkForced(c.x, c.z, false));
            Planes.onTrial = null;
            helper.succeed();
        });
    }
}
