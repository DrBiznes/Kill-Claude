package com.killclaude.utility.safemode;

import static com.killclaude.utility.stopbutton.StopButtonGameTests.require;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.ParcelEntity;
import com.killclaude.utility.UtilityModule;
import com.killclaude.utility.stopbutton.StopButtonGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Safe Mode (docs/UTILITIES.md). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class SafeModeGameTests {
    private static EnemyProjectiles.Shot shot(Vec3 from, Vec3 way) {
        return new EnemyProjectiles.Shot(from, way, 8, ProjectileColor.ORANGE, 1f, KcIds.id("test"), 200, false);
    }

    private static Entity fire(ServerLevel level, EnemyProjectiles.Shot shot, boolean wave) {
        return EnemyProjectiles.spawn(level, null, shot.center(), shot.direction(), shot.blocksPerSecond(), shot.color(), shot.damage(),
                shot.sourceId(), shot.lifetimeTicks(), wave);
    }

    @GameTest(template = "empty", batch = "utility_safe_mode", timeoutTicks = 320)
    public static void safeModeStopsShotsFromOutsideOnly(GameTestHelper helper) {
        BlockPos base = new BlockPos(0, 102, -10);
        ServerPlayer player = StopButtonGameTests.stage(helper, base);
        ServerLevel level = player.serverLevel();
        Vec3 feet = player.position();
        ItemStack stack = new ItemStack(UtilityModule.SAFE_MODE.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        AABB room = new AABB(base).inflate(48);
        Entity[] in = new Entity[2], out = new Entity[1], late = new Entity[1];
        ParcelEntity[] parcel = new ParcelEntity[1];
        Mob thrower = EnemyEntities.SPINNER.get().create(level);
        double[] nearest = {100, 100, 100}, farthest = {0};

        helper.runAtTickTime(20, () -> {
            UtilityModule.SAFE_MODE.get().press(player, stack, false);
            require(helper, stack.getCount() == 1, "not used up");
            require(helper, level.getEntitiesOfClass(SafeModeDomeEntity.class, room).size() == 1, "no dome");
            player.getCooldowns().removeCooldown(UtilityModule.SAFE_MODE.get());
            UtilityModule.SAFE_MODE.get().press(player, stack, false);
            require(helper, stack.getCount() == 1, "a second dome on the first one");
        });
        helper.runAtTickTime(25, () -> {
            in[0] = fire(level, shot(feet.add(0, 1, 10), new Vec3(0, 0, -1)), false);
            in[1] = fire(level, shot(feet.add(0, 0.3, 10), new Vec3(0, 0, -1)), true);
            out[0] = fire(level, shot(feet.add(1.5, 1, 1), new Vec3(0, 0, 1)), false);
            require(helper, in[0] != null && in[1] != null && out[0] != null, "no shots");
            thrower.moveTo(feet.add(0, 0, 12));
            thrower.setNoAi(true);
            level.addFreshEntity(thrower);
            parcel[0] = ParcelEntity.lob(level, thrower, feet.add(0, 1.5, 11), feet, ParcelEntity.ATTACK);
        });
        for (int tick = 26; tick < 60; tick++) {
            helper.runAtTickTime(tick, () -> {
                Entity[] watched = {in[0], in[1], parcel[0]};
                for (int i = 0; i < 3; i++) {
                    if (!watched[i].isRemoved()) nearest[i] = Math.min(nearest[i], watched[i].position().distanceTo(feet));
                }
                if (!out[0].isRemoved()) farthest[0] = Math.max(farthest[0], out[0].position().distanceTo(feet));
            });
        }
        helper.runAtTickTime(60, () -> {
            for (int i = 0; i < 2; i++) require(helper, in[i].isRemoved() && nearest[i] >= SafeModeDomeEntity.RADIUS - 0.7, "shot " + i + " got to " + nearest[i]);
            require(helper, parcel[0].isRemoved() && nearest[2] >= SafeModeDomeEntity.RADIUS - 1, "the parcel got to " + nearest[2]);
            require(helper, farthest[0] > SafeModeDomeEntity.RADIUS + 2, "a shot from inside only got to " + farthest[0]);
            thrower.discard();
        });
        int gone = 20 + SafeModeDomeEntity.LASTS + 5;
        helper.runAtTickTime(gone, () -> {
            require(helper, level.getEntitiesOfClass(SafeModeDomeEntity.class, room).isEmpty(), "the dome is still there");
            late[0] = fire(level, shot(feet.add(0, 1, 10), new Vec3(0, 0, -1)), false);
            nearest[0] = 100;
        });
        for (int tick = gone + 1; tick < gone + 40; tick++) {
            helper.runAtTickTime(tick, () -> {
                if (!late[0].isRemoved()) nearest[0] = Math.min(nearest[0], late[0].position().distanceTo(feet));
            });
        }
        helper.runAtTickTime(gone + 40, () -> {
            require(helper, nearest[0] < 2.5, "without a dome the shot should arrive, got to " + nearest[0]);
            level.getServer().getPlayerList().remove(player);
            helper.succeed();
        });
    }
}
