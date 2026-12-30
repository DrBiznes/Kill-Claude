package com.killclaude.rooms.content.cold_storage;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for sliding on ice and curling stones (docs/layers/cold_storage/README.md §4c). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class IceGameTests {
    private IceGameTests() {}

    private static final String BATCH = "ice";
    /** Dedicated pads in the arena dimension (combat zone), clear of ToyGameTests. */
    private static final BlockPos STONE_PAD = new BlockPos(-100, 110, -40);
    private static final BlockPos ENEMY_PAD = new BlockPos(-100, 110, 40);

    private static void load(ServerLevel level, BlockPos at, boolean on) {
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        for (int x = cx - 3; on && x <= cx + 3; x++) for (int z = cz - 3; z <= cz + 3; z++) level.getChunk(x, z);
        for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 2; z <= cz + 2; z++) level.setChunkForced(x, z, on);
    }

    private static void fill(ServerLevel level, BlockPos from, BlockPos to, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) level.setBlock(pos, block.defaultBlockState(), 2);
    }

    private static UUID spawnStone(ServerLevel level, BlockPos at, String owner, String name) {
        level.setBlock(at, IceTuning.STONE_BLOCK.defaultBlockState(), 3);
        UUID id = SableBridge.assemble(level, at, at, at, name);
        if (id == null) {
            level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            return null;
        }
        SableBridge.setMass(level, id, IceTuning.STONE_MASS);
        PhysicsRegistry.track(level, owner, id);
        return id;
    }

    private static void check(GameTestHelper helper, boolean ok, String message) {
        if (ok) return;
        KillClaude.LOGGER.error("[ice] FAIL {}", message);
        helper.fail(message);
    }

    /**
     * A curling stone glides ~25 blocks on clear ice (far further than on snow), deals 18 damage to a Token,
     * and snow carpet on packed ice counts as grip.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 240)
    public static void curlingStoneSlidesAndHurts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(KcIds.ARENA);
        String owner = "test/rink_stone";
        BlockPos at = STONE_PAD;
        load(level, at, true);
        SableBridge.removeInside(level, new AABB(at).inflate(40));
        fill(level, at.offset(-6, -2, -4), at.offset(6, 6, 32), Blocks.AIR);
        // West lane (x = -3): snow (grip). East lane (x = 2): clear packed ice.
        fill(level, at.offset(-5, -1, -2), at.offset(-1, -1, 30), Blocks.SNOW_BLOCK);
        fill(level, at.offset(0, -1, -2), at.offset(4, -1, 30), Blocks.PACKED_ICE);
        // Packed ice under a snow layer is grip (Cold Storage §1 Rule 1).
        level.setBlock(at.offset(3, 0, -1), Blocks.SNOW.defaultBlockState(), 2);
        check(helper, IceSliding.isClearIce(level, at.offset(2, -1, 0)), "packed_ice must be clear ice");
        check(helper, !IceSliding.isClearIce(level, at.offset(-3, -1, 0)), "snow_block must not be clear ice");
        check(helper, !IceSliding.isClearIce(level, at.offset(3, -1, -1)), "packed_ice under snow layer must not be clear ice");

        UUID snowStone = spawnStone(level, at.offset(-3, 0, 0), owner, "kc_test_snow_stone");
        UUID iceStone = spawnStone(level, at.offset(2, 0, 0), owner, "kc_test_ice_stone");
        Mob token = (Mob) BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
        token.moveTo(at.getX() + 2.5, at.getY(), at.getZ() + 10.5);
        token.setNoAi(true);
        level.addFreshEntity(token);
        float startHp = token.getHealth();

        Vec3[] start = new Vec3[2];
        double[] tokenDmg = {0};
        helper.runAtTickTime(20, () -> {
            start[0] = SableBridge.position(level, snowStone);
            start[1] = SableBridge.position(level, iceStone);
            // Same weapon-strength push on both stones.
            Push.at(level, snowStone, start[0], new Vec3(0, 0, 3.0), null);
            Push.at(level, iceStone, start[1], new Vec3(0, 0, 3.0), null);
        });
        for (int t = 21; t < 160; t++) {
            helper.runAtTickTime(t, () -> {
                if (token.isAlive()) tokenDmg[0] = Math.max(tokenDmg[0], startHp - token.getHealth());
                else tokenDmg[0] = startHp;
            });
        }
        helper.runAtTickTime(160, () -> {
            Vec3 endSnow = SableBridge.position(level, snowStone);
            Vec3 endIce = SableBridge.position(level, iceStone);
            double snowDist = endSnow == null ? 0 : endSnow.z - start[0].z;
            double iceDist = endIce == null ? 0 : endIce.z - start[1].z;
            KillClaude.LOGGER.info("[ice] curling stone: snowDist={} iceDist={} tokenDmg={}", snowDist, iceDist, tokenDmg[0]);
            check(helper, iceDist > 14.0, "curling stone on clear ice slid only " + iceDist + " blocks");
            check(helper, snowDist < 6.0, "curling stone on snow slid too far: " + snowDist);
            check(helper, tokenDmg[0] >= IceTuning.STONE_DAMAGE - 0.1 || !token.isAlive(),
                    "curling stone dealt only " + tokenDmg[0] + " to Token (expected " + IceTuning.STONE_DAMAGE + ")");
            PhysicsRegistry.remove(level, owner);
            token.discard();
            fill(level, at.offset(-6, -2, -4), at.offset(6, 6, 32), Blocks.AIR);
            load(level, at, false);
            helper.succeed();
        });
    }

    /**
     * Hard-hit enemies on clear ice slide into boards for 8 damage, and into another enemy for 8 to both
     * while passing speed on so the second enemy slides too.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void enemySlidesIntoWallAndEnemy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(KcIds.ARENA);
        BlockPos at = ENEMY_PAD;
        load(level, at, true);
        fill(level, at.offset(-8, -2, -4), at.offset(8, 6, 22), Blocks.AIR);
        // Clear ice floor with a board wall at z = +12.
        fill(level, at.offset(-6, -1, -2), at.offset(6, -1, 14), Blocks.PACKED_ICE);
        fill(level, at.offset(-6, 0, 12), at.offset(6, 2, 12), Blocks.WHITE_CONCRETE);

        // Lane A (x = -3): one Token slid into the board wall at z = +12.
        Mob wallToken = (Mob) BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
        wallToken.moveTo(at.getX() - 2.5, at.getY(), at.getZ() + 2.5);
        wallToken.setNoAi(true);
        level.addFreshEntity(wallToken);

        // Lane B (x = +3): Token 1 slid into Token 2 at z = +7; Token 2 should take 8 and slide on into the wall.
        Mob first = (Mob) BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
        first.moveTo(at.getX() + 3.5, at.getY(), at.getZ() + 2.5);
        first.setNoAi(true);
        level.addFreshEntity(first);

        Mob second = (Mob) BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
        second.moveTo(at.getX() + 3.5, at.getY(), at.getZ() + 7.5);
        second.setNoAi(true);
        level.addFreshEntity(second);

        float wallHp0 = wallToken.getHealth(), firstHp0 = first.getHealth(), secondHp0 = second.getHealth();
        double secondZ0 = second.getZ();

        helper.runAtTickTime(10, () -> {
            wallToken.setNoAi(false);
            first.setNoAi(false);
            second.setNoAi(false);
            // 1 damage + hard knockback (>= HARD_HIT_KB) so the Token survives the initial hit and takes wall/enemy damage clearly.
            Combat.api().damage(DamageEvent.of(null, wallToken, KcIds.ATK_BLADE_COMBO, DamageEvent.Kind.MELEE, 1.0)
                    .noCrit().knockback(new Vec3(0, 0.05, 0.7)).hitStop(1));
            Combat.api().damage(DamageEvent.of(null, first, KcIds.ATK_BLADE_COMBO, DamageEvent.Kind.MELEE, 1.0)
                    .noCrit().knockback(new Vec3(0, 0.05, 0.7)).hitStop(1));
        });

        helper.runAtTickTime(90, () -> {
            double wallLoss = wallToken.isAlive() ? wallHp0 - wallToken.getHealth() : wallHp0;
            double firstLoss = first.isAlive() ? firstHp0 - first.getHealth() : firstHp0;
            double secondLoss = second.isAlive() ? secondHp0 - second.getHealth() : secondHp0;
            double secondMoved = second.getZ() - secondZ0;
            KillClaude.LOGGER.info("[ice] enemy slide: wallLoss={} firstLoss={} secondLoss={} secondMoved={}", wallLoss, firstLoss, secondLoss, secondMoved);
            // 1 initial + 8 board crash = 9.
            check(helper, wallLoss >= 1.0 + IceTuning.WALL_DAMAGE - 0.1, "wall crash dealt only " + (wallLoss - 1.0));
            // 1 initial + 8 enemy crash = 9.
            check(helper, firstLoss >= 1.0 + IceTuning.ENEMY_DAMAGE - 0.1, "first enemy took only " + (firstLoss - 1.0) + " on collision");
            // Second enemy took >= 8 from collision (and possibly +8 from wall).
            check(helper, secondLoss >= IceTuning.ENEMY_DAMAGE - 0.1, "second enemy took only " + secondLoss + " on collision");
            check(helper, secondMoved > 2.0, "speed was not passed on to second enemy, moved only " + secondMoved);
            wallToken.discard();
            first.discard();
            second.discard();
            fill(level, at.offset(-8, -2, -4), at.offset(8, 6, 22), Blocks.AIR);
            load(level, at, false);
            helper.succeed();
        });
    }
}
