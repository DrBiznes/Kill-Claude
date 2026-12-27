package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Move;
import com.killclaude.combat.Stat;
import com.killclaude.combat.weapon.MoveServer;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.MovePayload;
import com.killclaude.run.RunPack;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Slam, Wall Kick and Leap come from items or from the branch somebody is in (docs/COMBAT_AND_ITEMS.md §2.5). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class MoveGameTests {
    private MoveGameTests() {}

    private static final String BATCH = "items";

    private static boolean hasOnly(ItemGameTests.Stage s, Set<Move> moves) {
        for (Move move : Move.values()) if (MoveServer.has(s.player, move) != moves.contains(move)) return false;
        return true;
    }

    /** Carrying the item is having the move, and nothing is left of it once the item is gone. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void movesComeFromItems(GameTestHelper helper) {
        ItemGameTests.Stage s = new ItemGameTests.Stage(helper, new BlockPos(32, 70, -30));
        s.check(hasOnly(s, Set.of()), "somebody starts with a move");
        for (Move move : Move.values()) {
            s.check(Passive.of(move).move() == move, move + " and its item don't agree");
            s.give(Passive.of(move), 1);
            s.tick();
            s.check(hasOnly(s, Set.of(move)), "carrying " + Passive.of(move).id + " doesn't give just " + move);
            s.player.getInventory().clearContent();
            s.tick();
            s.check(hasOnly(s, Set.of()), move + " stayed without its item");
        }
        s.done();
    }

    /** What a branch lends goes back at its door. An item of one's own stays, and the two never add up. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void lentMovesGoBack(GameTestHelper helper) {
        ItemGameTests.Stage s = new ItemGameTests.Stage(helper, new BlockPos(48, 70, -30));
        s.give(Passive.SKIP_CONNECTION, 1);
        s.tick();
        MoveServer.lend(s.player, EnumSet.of(Move.LEAP, Move.SLAM));
        s.check(hasOnly(s, Set.of(Move.LEAP, Move.SLAM)), "not lent");
        ListTag kept = RunPack.of(s.player).inventory();
        s.check(kept.size() == 1 && RunPack.of(s.player).oldMoves().isEmpty(), "a lent move would be saved: " + kept);
        MoveServer.lend(s.player, Set.of());
        s.check(hasOnly(s, Set.of(Move.LEAP)), "leaving took the wrong move, or none");
        MoveServer.lend(s.player, EnumSet.allOf(Move.class));
        MoveServer.forget(s.player);
        s.tick();
        s.check(hasOnly(s, Set.of(Move.LEAP)), "a lent move outlived the run");
        s.done();
    }

    /** More copies hit harder and come back sooner, but never in less than half the time. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void moreCopiesOfAMove(GameTestHelper helper) {
        ItemGameTests.Stage s = new ItemGameTests.Stage(helper, new BlockPos(64, 70, -30));
        int one = Move.Tuning.leapCooldown(1), two = Move.Tuning.leapCooldown(2), many = Move.Tuning.leapCooldown(64);
        s.check(one == Move.Tuning.LEAP_COOLDOWN && Move.Tuning.leapCooldown(0) == one && two < one && many < two && many * 2 >= one, "Leap comes back after " + one + ", " + two + ", " + many);

        s.sheetNoCrit();
        double[] hurt = new double[2];
        Vec3 floor = Vec3.atBottomCenterOf(s.base.above());
        for (int i = 0; i < 2; i++) {
            int copies = i + 1;
            LivingEntity[] spinner = new LivingEntity[1];
            helper.runAtTickTime(2 + i * 10, () -> {
                s.player.getInventory().clearContent();
                s.give(Passive.DROP_TABLE, copies);
                spinner[0] = s.enemy(KcIds.SPINNER, new Vec3(1.5, 1, 0));
                s.player.setPos(floor.add(0, 3, 0));
                s.player.setOnGround(false);
                s.tick();
                KcNetwork.onMove.accept(new MovePayload(Move.SLAM), s.player);
            });
            helper.runAtTickTime(6 + i * 10, () -> {
                s.player.setDeltaMovement(0, -0.1, 0); // pressed onto the floor, as a real landing is
                s.player.setPos(floor);
                s.player.setOnGround(true);
                s.tick();
                hurt[copies - 1] = spinner[0].getMaxHealth() - spinner[0].getHealth();
                spinner[0].discard();
            });
        }
        helper.runAtTickTime(20, () -> {
            s.check(hurt[0] > 0 && Math.abs(hurt[1] - 2 * hurt[0]) < 0.1, "one Slam hurts " + hurt[0] + ", with two copies " + hurt[1]);
            kick(s);
            s.done();
        });
    }

    private static void kick(ItemGameTests.Stage s) {
        s.player.getInventory().clearContent();
        s.give(Passive.BOUNCE_BUFFER, 2);
        s.tick();
        KcNetwork.onMove.accept(new MovePayload(Move.WALL_KICK), s.player);
        s.near(s.stat(Stat.DAMAGE), 1 + 2 * Move.Tuning.WALL_KICK_DAMAGE, "damage after a Wall Kick");
        MoveServer.forget(s.player);
        s.near(s.stat(Stat.DAMAGE), 1, "damage once the run is over");
    }

    /** Who had moves in a save from before they were items gets the items. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void oldMovesBecomeItems(GameTestHelper helper) {
        ItemGameTests.Stage s = new ItemGameTests.Stage(helper, new BlockPos(80, 70, -30));
        RunPack now = RunPack.of(s.player);
        new RunPack(new ListTag(), 0, now.items(), EnumSet.of(Move.WALL_KICK, Move.SLAM), now.health()).giveTo(s.player);
        s.tick();
        s.check(hasOnly(s, Set.of(Move.WALL_KICK, Move.SLAM)) && s.player.getInventory().countItem(ItemModule.item(Passive.DROP_TABLE)) == 1, "an old save lost its moves");
        s.check(RunPack.of(s.player).oldMoves().isEmpty(), "they would be handed out again");
        s.done();
    }
}
