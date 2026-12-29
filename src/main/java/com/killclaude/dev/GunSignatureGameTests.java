package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.OwnTuning;
import com.killclaude.combat.gun.Signatures;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What each gun of the pool does that no other does (docs/m1b/arsenal.md §2). Floors in the x+32 column. */
@GameTestHolder(KillClaude.MODID)
public final class GunSignatureGameTests {
    private GunSignatureGameTests() {}

    private static final String BATCH = "weapons";

    /** Token Stream: hits in a row climb. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void streamingClimbs(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 70, -10), 3);
        range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("token_stream"));
        float[] dealt = new float[2];
        for (int i = 0; i < 12; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 3, () -> {
                range.reset();
                check(helper, range.fire(), "shot " + shot);
            });
            if (i == 0 || i == 11) helper.runAtTickTime(7 + i * 3, () -> dealt[shot == 0 ? 0 : 1] = range.dealt());
        }
        helper.runAtTickTime(45, () -> {
            KillClaude.LOGGER.info("[weapons] token_stream: first hit {}, twelfth {}", dealt[0], dealt[1]);
            check(helper, dealt[0] > 0 && dealt[1] > dealt[0] * (1 + OwnTuning.STREAM_PER_HIT * 8), "hits " + dealt[0] + " then " + dealt[1]);
            range.done(helper);
        });
    }

    /** Hot Path: a kill flares, which hurts and lights the one beside it; that one keeps burning. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void wildfireSpreads(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 78, -10), 5);
        IronGolem beside = GunRange.golem(range, 2, 5);
        range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("hot_path"));
        float[] afterFlare = {0};
        helper.runAtTickTime(5, () -> {
            range.reset();
            range.target().setHealth(3);
            check(helper, range.fire(), "did not fire");
        });
        helper.runAtTickTime(9, () -> {
            check(helper, !range.target().isAlive(), "the target survived");
            afterFlare[0] = beside.getMaxHealth() - beside.getHealth();
            check(helper, GunRange.near(afterFlare[0], (float) OwnTuning.FLARE_DAMAGE, 1), "flare dealt " + afterFlare[0]);
            check(helper, Signatures.isBurning(beside), "the neighbour isn't burning");
        });
        helper.runAtTickTime(40, () -> {
            float burned = beside.getMaxHealth() - beside.getHealth() - afterFlare[0];
            check(helper, burned >= 2 * OwnTuning.BURN_DAMAGE, "burned for " + burned);
            beside.discard();
            range.done(helper);
        });
    }

    /** Breaking Change: down in the air lifts, speed is kept, and a shot along the ground only nudges. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void kickbackThrows(GameTestHelper helper) {
        Vec3 falling = Signatures.kick(new Vec3(0.4, -1.5, 0), new Vec3(0, -1, 0), false);
        check(helper, Math.abs(falling.y - OwnTuning.KICK_AIR) < 1e-6 && Math.abs(falling.x - 0.4) < 1e-6, "falling: " + falling);
        Vec3 fast = Signatures.kick(new Vec3(0, 0, 2), new Vec3(0, 0, -1), false);
        check(helper, Math.abs(fast.z - 2) < 1e-6, "speed above the cap was changed: " + fast);
        Vec3 ground = Signatures.kick(Vec3.ZERO, new Vec3(0, 0, -1), true);
        check(helper, Math.abs(ground.z - OwnTuning.KICK_GROUND) < 1e-6 && ground.y == 0, "on the ground: " + ground);
        helper.succeed();
    }

    /** Full Stop: a miss starts the count again, the fourth hit in a row is triple and also hurts the bystander, and a kill with it fills the gun. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void punctuationEndsIt(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 86, -10), 5);
        IronGolem beside = GunRange.golem(range, 2, 5);
        ItemStack gun = GunBuilds.create("full_stop");
        range.player().setItemInHand(InteractionHand.MAIN_HAND, gun);
        // Hit, hit, a miss into the sky, then four hits. The third of those would have been the big one without the miss.
        float[] dealt = new float[7];
        for (int i = 0; i < 7; i++) {
            int shot = i;
            helper.runAtTickTime(5 + i * 20, () -> {
                range.reset();
                if (shot == 4) range.player().setItemInHand(InteractionHand.MAIN_HAND, ArtificeBridge.loadedForTest(gun, 4));
                if (shot == 6) range.target().setHealth(5);
                check(helper, shot == 2 ? ArtificeBridge.fireForTest(range.player(), new Vec3(0, 1, 0)) : range.fire(), "shot " + shot + " did not fire");
            });
            helper.runAtTickTime(10 + i * 20, () -> dealt[shot] = range.dealt());
        }
        helper.runAtTickTime(102, () -> check(helper, beside.getHealth() == beside.getMaxHealth(), "a wave before the fourth hit in a row"));
        helper.runAtTickTime(135, () -> {
            KillClaude.LOGGER.info("[weapons] full_stop shots: {}", java.util.Arrays.toString(dealt));
            for (int i : new int[] {1, 3, 4, 5}) check(helper, GunRange.near(dealt[i], dealt[0], 1), "shot " + i + " dealt " + dealt[i] + ", the first " + dealt[0]);
            check(helper, dealt[2] == 0, "the miss dealt " + dealt[2]);
            check(helper, GunRange.near(beside.getMaxHealth() - beside.getHealth(), (float) OwnTuning.PUNCTUATION_WAVE, 1), "wave dealt " + (beside.getMaxHealth() - beside.getHealth()));
            int rounds = ArtificeBridge.magazineCount(range.player().getMainHandItem());
            check(helper, !range.target().isAlive() && rounds == 4, "rounds after the kill: " + rounds);
            beside.discard();
            range.done(helper);
        });
    }

    /** Edge Case: a shot at a wall comes back for the enemy behind the shooter, stronger. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void bankShotFindsEnemy(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 94, -10), -4);
        BlockPos wall = range.base().offset(0, 1, 4);
        BlockPos.betweenClosed(wall.offset(-2, 0, 0), wall.offset(2, 3, 0)).forEach(p -> range.level().setBlock(p, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3));
        range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("edge_case"));
        helper.runAtTickTime(5, () -> {
            range.reset();
            check(helper, ArtificeBridge.fireForTest(range.player(), new Vec3(0.2, 0, 1).normalize()), "did not fire");
        });
        helper.runAtTickTime(15, () -> {
            KillClaude.LOGGER.info("[weapons] edge_case off a wall: {}", range.dealt());
            check(helper, range.dealt() >= 14, "dealt " + range.dealt());
            BlockPos.betweenClosed(wall.offset(-2, 0, 0), wall.offset(2, 3, 0)).forEach(p -> range.level().removeBlock(p, false));
            range.done(helper);
        });
    }

    /** Long Context: one shot through three, each hit harder than the one before. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void longContextReadsTheLine(GameTestHelper helper) {
        GunRange range = GunRange.at(helper, new BlockPos(32, 102, -10), 4);
        IronGolem second = GunRange.golem(range, 0, 7), third = GunRange.golem(range, 0, 10);
        range.player().setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("long_context"));
        helper.runAtTickTime(5, () -> {
            check(helper, ArtificeBridge.fireForTest(range.player(), new Vec3(0, 0, 1)), "did not fire");
        });
        helper.runAtTickTime(12, () -> {
            float a = range.dealt(), b = second.getMaxHealth() - second.getHealth(), c = third.getMaxHealth() - third.getHealth();
            KillClaude.LOGGER.info("[weapons] long_context line: {} {} {}", a, b, c);
            check(helper, a > 0 && GunRange.near(b, a, 1 + OwnTuning.LINE_PER_ENEMY) && GunRange.near(c, a, 1 + 2 * OwnTuning.LINE_PER_ENEMY), "line " + a + " " + b + " " + c);
            second.discard();
            third.discard();
            range.done(helper);
        });
    }
}
