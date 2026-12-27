package com.killclaude.dev;

import static com.killclaude.dev.TestKit.token;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Tokens;
import com.killclaude.items.tool.HookEntity;
import com.killclaude.items.tool.HookMotion;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.hook.Drawers;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Hookshot on anchors, stone, Tokens and physics objects (docs/m2b/items.md). */
@GameTestHolder(KillClaude.MODID)
public final class HookshotGameTests {
    private HookshotGameTests() {}

    private static final String BATCH = "items";

    /** Fired at an anchor, the hook bites, reels the player in, and lets go on release. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void hookshotReelsToAnchor(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 70, -10));
        BlockPos anchor = s.base.offset(0, 6, 14);
        s.level.setBlock(anchor, RoomBlocks.GRAPPLE_ANCHOR.get().defaultBlockState(), 3);
        s.fire(Vec3.atCenterOf(anchor));
        helper.onEachTick(s::ride);
        helper.runAtTickTime(40, () -> {
            HookEntity hook = HookEntity.live(s.player);
            double left = HookMotion.chest(s.player).distanceTo(Vec3.atCenterOf(anchor));
            s.check(hook != null && hook.mode() == HookEntity.Mode.REEL_PLAYER, "the hook is not holding");
            s.check(left < 2.5, "still " + left + " blocks from the anchor");
            ItemModule.HOOKSHOT.get().release(s.player, s.player.getMainHandItem(), true, 30);
        });
        helper.runAtTickTime(50, () -> {
            s.check(HookEntity.live(s.player) == null, "the hook never came back");
            s.done();
        });
    }

    /** A shot a little off still finds the anchor; speed on the rope is kept on letting go, and a rested hang has none. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void hookshotForgivesAndThrows(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-16, 94, -10));
        BlockPos anchor = s.base.offset(0, 6, 14);
        s.level.setBlock(anchor, RoomBlocks.GRAPPLE_ANCHOR.get().defaultBlockState(), 3);
        s.fire(Vec3.atCenterOf(anchor).add(1.6, 0, 0));
        double[] fastest = {0};
        helper.onEachTick(() -> {
            s.ride();
            fastest[0] = Math.max(fastest[0], s.player.getDeltaMovement().length());
        });
        helper.runAtTickTime(30, () -> {
            HookEntity hook = HookEntity.live(s.player);
            s.check(hook != null && hook.mode() == HookEntity.Mode.REEL_PLAYER, "a near miss did not hold");
            s.check(fastest[0] > 1.1, "top speed only " + fastest[0]);
            Vec3 thrown = HookMotion.release(new Vec3(0, 0.5, 1.2), Vec3.ZERO, false);
            s.near(thrown.z, 1.2, "speed kept forward");
            s.check(thrown.y > 0.5, "no lift");
            s.near(HookMotion.release(Vec3.ZERO, Vec3.ZERO, false).length(), 0, "speed after a rested hang");
            s.near(HookMotion.release(Vec3.ZERO, Vec3.ZERO, true).y, HookMotion.JUMP_MIN_UP, "jump off a rested hang");
            s.done();
        });
    }

    /** Plain stone gives no hold. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 60)
    public static void hookshotSlipsOffStone(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 78, -10));
        s.level.setBlock(s.base.offset(0, 2, 8), Blocks.STONE.defaultBlockState(), 3);
        s.fire(Vec3.atCenterOf(s.base.offset(0, 2, 8)));
        boolean[] held = {false};
        helper.onEachTick(() -> {
            HookEntity hook = HookEntity.live(s.player);
            if (hook != null && hook.mode() == HookEntity.Mode.REEL_PLAYER) held[0] = true;
        });
        helper.runAtTickTime(25, () -> {
            s.check(!held[0], "the hook held on to stone");
            s.check(HookEntity.live(s.player) == null, "the hook never came back");
            s.done();
        });
    }

    /** A Token is light: it comes to the player, who stays put. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void hookshotPullsToken(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 86, -10));
        LivingEntity token = s.enemy(KcIds.TOKEN, new Vec3(0, 1, 11));
        ((Mob) token).setNoAi(false); // a mob without AI ignores its velocity
        double before = token.distanceTo(s.player);
        s.fire(token.getBoundingBox().getCenter());
        double[] nearest = {before};
        helper.onEachTick(() -> nearest[0] = Math.min(nearest[0], token.distanceTo(s.player)));
        // On foot a Token covers under 5 blocks in this time.
        helper.runAtTickTime(20, () -> {
            s.check(token.getHealth() < token.getMaxHealth(), "the hook did not hurt the Token");
            s.check(nearest[0] < 4, "Token only came from " + before + " to " + nearest[0]);
            token.discard();
            s.done();
        });
    }

    /** The open Sable question (ROOM_KIT): the hook grips a body where it is, and a light one comes over. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void hookshotGripsSableBody(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(16, 94, -10));
        BlockPos at = s.base.offset(0, 1, 10);
        s.level.setBlock(at, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        UUID crate = SableBridge.assemble(s.level, at, at, at, "kc_test_hook_crate");
        s.check(crate != null, "no crate");
        helper.runAtTickTime(10, () -> s.fire(SableBridge.position(s.level, crate)));
        double[] nearest = {100};
        boolean[] strayed = {false};
        helper.onEachTick(() -> {
            Vec3 p = SableBridge.position(s.level, crate);
            if (p != null) nearest[0] = Math.min(nearest[0], p.distanceTo(s.player.position()));
            HookEntity hook = HookEntity.live(s.player);
            if (hook != null && hook.distanceTo(s.player) > 40) strayed[0] = true;
        });
        helper.runAtTickTime(70, () -> {
            SableBridge.removeNamed(s.level, "kc_test_hook_crate");
            s.check(!strayed[0], "the hook went to the body's plot");
            s.check(nearest[0] < 5, "the crate only came within " + nearest[0]);
            s.done();
        });
    }

    /** A platform is caught by its anchor only: its deck gives no hold, and a near miss finds the anchor where the platform is now. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void hookshotNeedsAnchorOnPlatform(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(-16, 78, -10));
        BlockPos from = s.base.offset(-2, 2, 10), to = s.base.offset(2, 6, 12), anchor = s.base.offset(0, 6, 11);
        for (BlockPos pos : BlockPos.betweenClosed(from, new BlockPos(to.getX(), from.getY(), to.getZ()))) s.level.setBlock(pos, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        for (int y = 3; y <= 5; y++) s.level.setBlock(s.base.offset(0, y, 11), Blocks.OAK_PLANKS.defaultBlockState(), 3);
        s.level.setBlock(anchor, RoomBlocks.GRAPPLE_ANCHOR.get().defaultBlockState(), 3);
        UUID deck = SableBridge.assemble(s.level, from, to, from, "kc_test_hook_deck");
        s.check(deck != null, "no deck");
        // Three to the side by the time the hook is fired, so an aim at where it was built finds nothing.
        KinematicMover.start(s.level, deck, new Drawers.Errand(new Vec3(-3, 0, 0), 6, 60));
        boolean[] held = {false};
        helper.onEachTick(() -> {
            s.ride();
            HookEntity hook = HookEntity.live(s.player);
            if (hook != null && (hook.mode() == HookEntity.Mode.REEL_PLAYER || hook.mode() == HookEntity.Mode.PULL_TARGET)) held[0] = true;
        });
        Vec3[] shift = {Vec3.ZERO};
        Vec3 built = SableBridge.position(s.level, deck);
        helper.runAtTickTime(20, () -> {
            s.check(SableBridge.position(s.level, deck).distanceTo(built) > 2.5, "the deck never moved");
            shift[0] = SableBridge.position(s.level, deck).subtract(built);
            s.fire(Vec3.atCenterOf(from).add(shift[0]));
        });
        helper.runAtTickTime(45, () -> {
            s.check(!held[0], "the hook held on to the deck");
            shift[0] = SableBridge.position(s.level, deck).subtract(built);
            s.fire(Vec3.atCenterOf(anchor).add(shift[0]).add(0.9, 0, 0));
        });
        helper.runAtTickTime(75, () -> {
            HookEntity hook = HookEntity.live(s.player);
            Vec3 at = Vec3.atCenterOf(anchor).add(SableBridge.position(s.level, deck).subtract(built));
            boolean reeled = hook != null && hook.mode() == HookEntity.Mode.REEL_PLAYER && hook.position().distanceTo(at) < 1.5;
            SableBridge.removeNamed(s.level, "kc_test_hook_deck");
            s.check(reeled, "a near miss of the anchor on the deck did not hold");
            s.done();
        });
    }
}
