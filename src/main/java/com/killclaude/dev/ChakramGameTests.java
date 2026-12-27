package com.killclaude.dev;

import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;
import static com.killclaude.dev.TestKit.token;

import com.killclaude.KillClaude;
import com.killclaude.combat.thrown.ChakramEntity;
import com.killclaude.combat.thrown.ThrownModule;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Chakram: ricochets, catches and bank shots (docs/m1b/arsenal.md). */
@GameTestHolder(KillClaude.MODID)
public final class ChakramGameTests {
    private ChakramGameTests() {}

    private static final String BATCH = "arsenal";

    /** Thrown at a wall past a Token: it hits, ricochets, comes back and is caught. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void chakramRicochetsAndReturns(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 86, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 8f); // facing +Z, aimed a little down
        player.hasChangedDimension();
        // A wall 10 blocks ahead, a Token 5 ahead.
        for (int x = -3; x <= 3; x++) {
            for (int y = 1; y <= 4; y++) level.setBlock(base.offset(x, y, 10), Blocks.STONE.defaultBlockState(), 3);
        }
        LivingEntity token = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, 5)));
        float startHp = token.getHealth();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ThrownModule.CHAKRAM.get()));
        ThrownModule.CHAKRAM.get().press(player, player.getMainHandItem(), false);
        check(helper, !level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(40)).isEmpty(), "no chakram in flight");

        int[] maxBounces = {0};
        helper.onEachTick(() -> {
            if (!player.isRemoved()) player.doTick();
            for (Entity e : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(40))) {
                maxBounces[0] = Math.max(maxBounces[0], ((ChakramEntity) e).bounces());
            }
        });
        helper.runAtTickTime(160, () -> {
            KillClaude.LOGGER.info("[arsenal] chakram: token hp {} -> {}, bounces {}", startHp, token.getHealth(), maxBounces[0]);
            for (ChakramEntity c : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(40))) {
                KillClaude.LOGGER.info("[arsenal] chakram left at {} vel {} returning {} age {} player at {}", c.position(),
                        c.getDeltaMovement(), c.isReturning(), c.tickCount, player.position());
            }
            check(helper, token.getHealth() < startHp || !token.isAlive(), "token not hit (hp " + token.getHealth() + ")");
            check(helper, maxBounces[0] >= 1, "chakram never bounced");
            check(helper, level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(40)).isEmpty(), "chakram never came back");
            check(helper, !player.getCooldowns().isOnCooldown(ThrownModule.CHAKRAM.get()), "still on cooldown after the catch");
            token.discard();
            leave(player);
            helper.succeed();
        });
    }

    /**
     * Playtest bug: a Chakram that hit a Sable body jumped into the body's far-away plot, stopped
     * ticking and could never be thrown again. It must bounce off the body like a wall and come back.
     */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void chakramBouncesOffSableBody(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(-16, 70, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 2f);
        player.hasChangedDimension();
        BlockPos min = base.offset(-3, 1, 8), max = base.offset(3, 4, 8);
        for (BlockPos p : BlockPos.betweenClosed(min, max)) level.setBlock(p, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        UUID body = com.killclaude.physics.SableBridge.assemble(level, min, max, min, "kc_test_chakram_wall");
        check(helper, body != null, "Sable assembled no wall");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ThrownModule.CHAKRAM.get()));
        helper.runAtTickTime(5, () -> ThrownModule.CHAKRAM.get().press(player, player.getMainHandItem(), false));
        int[] maxBounces = {0};
        boolean[] strayed = {false};
        helper.onEachTick(() -> {
            if (!player.isRemoved()) player.doTick();
            for (ChakramEntity c : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(200))) {
                maxBounces[0] = Math.max(maxBounces[0], c.bounces());
                if (c.distanceTo(player) > 40) strayed[0] = true;
            }
        });
        helper.runAtTickTime(150, () -> {
            KillClaude.LOGGER.info("[arsenal] chakram vs sable: bounces {}, strayed {}", maxBounces[0], strayed[0]);
            com.killclaude.physics.SableBridge.removeNamed(level, "kc_test_chakram_wall");
            check(helper, !strayed[0], "the chakram flew off into the body's plot");
            check(helper, maxBounces[0] >= 1, "the chakram never bounced off the body");
            check(helper, level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(200)).isEmpty(), "the chakram never came back");
            check(helper, !player.getCooldowns().isOnCooldown(ThrownModule.CHAKRAM.get()), "still on cooldown after the catch");
            leave(player);
            helper.succeed();
        });
    }

    /** Recalled, then LMB as it enters the catch window: caught and rethrown at once, no recovery. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void chakramPerfectCatch(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 78, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        ItemStack stack = new ItemStack(ThrownModule.CHAKRAM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        ThrownModule.CHAKRAM.get().press(player, stack, false);
        Set<Integer> seen = new HashSet<>();
        boolean[] pressed = {false};
        int[] tick = {0};
        helper.onEachTick(() -> {
            if (!player.isRemoved()) player.doTick();
            tick[0]++;
            if (tick[0] == 5) ThrownModule.CHAKRAM.get().press(player, stack, true); // recall
            for (ChakramEntity c : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(30, 3, 30))) {
                seen.add(c.getId());
                if (!pressed[0] && c.inCatchWindow()) {
                    pressed[0] = true;
                    ThrownModule.CHAKRAM.get().press(player, stack, false);
                }
            }
        });
        helper.runAtTickTime(40, () -> {
            check(helper, pressed[0], "the recalled chakram never entered the catch window");
            check(helper, seen.size() >= 2, "no rethrow after the Perfect catch (chakrams seen: " + seen.size() + ")");
            check(helper, !player.getCooldowns().isOnCooldown(ThrownModule.CHAKRAM.get()), "a Perfect catch left a cooldown");
            for (ChakramEntity c : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(30, 3, 30))) c.discard();
            leave(player);
            helper.succeed();
        });
    }

    /** Thrown at a side wall at an angle: the bounce steers it into a Token the plain reflection would miss. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void chakramBankShotAssist(GameTestHelper helper) {
        ServerLevel level = arena(helper);
        BlockPos base = floor(helper, new BlockPos(0, 70, -10));
        ServerPlayer player = fakePlayer(helper.getLevel());
        // yaw -30: heading +X/+Z at 30 degrees off +Z, into a wall at x+5.
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), -30f, 0f);
        player.hasChangedDimension();
        for (int z = 0; z <= 15; z++) {
            for (int y = 1; y <= 4; y++) level.setBlock(base.offset(5, y, z), Blocks.STONE.defaultBlockState(), 3);
        }
        // The plain reflection passes about 3 blocks to the side of this Token.
        LivingEntity token = token(level, Vec3.atBottomCenterOf(base.offset(0, 1, 12)));
        float startHp = token.getHealth();
        ItemStack stack = new ItemStack(ThrownModule.CHAKRAM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        ThrownModule.CHAKRAM.get().press(player, stack, false);
        int[] maxBounces = {0};
        boolean[] hitOutbound = {false};
        helper.onEachTick(() -> {
            if (!player.isRemoved()) player.doTick();
            for (ChakramEntity c : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(30, 3, 30))) {
                if (c.isReturning()) continue;
                maxBounces[0] = Math.max(maxBounces[0], c.bounces());
                // The way back passes the Token too; only an outbound (banked) hit counts.
                if (token.getHealth() < startHp || !token.isAlive()) hitOutbound[0] = true;
            }
        });
        helper.runAtTickTime(20, () -> {
            KillClaude.LOGGER.info("[arsenal] bank shot: token hp {} -> {}, bounces {}", startHp, token.getHealth(), maxBounces[0]);
            check(helper, maxBounces[0] >= 1, "chakram never bounced off the side wall");
            check(helper, hitOutbound[0], "bank shot missed the Token (hp " + token.getHealth() + ")");
            for (ChakramEntity c : level.getEntitiesOfClass(ChakramEntity.class, new AABB(base).inflate(30, 3, 30))) c.discard();
            token.discard();
            leave(player);
            helper.succeed();
        });
    }
}
