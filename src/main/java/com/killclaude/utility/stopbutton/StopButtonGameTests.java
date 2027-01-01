package com.killclaude.utility.stopbutton;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.utility.UtilityModule;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Stop Button (docs/UTILITIES.md). Also the stage that Safe Mode's tests stand on. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class StopButtonGameTests {
    /** A stone floor in the arena, where damage counts, and a player on it without a client. */
    public static ServerPlayer stage(GameTestHelper helper, BlockPos base) {
        ServerLevel level = helper.getLevel().getServer().getLevel(KcIds.ARENA);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) level.setChunkForced((base.getX() >> 4) + x, (base.getZ() >> 4) + z, true);
        }
        // In a new world the chunks are still being made, and until they are, nothing in them can be found or moves.
        long giveUp = System.nanoTime() + 30_000_000_000L;
        for (int x = (base.getX() - 7) >> 4; x <= (base.getX() + 7) >> 4; x++) {
            for (int z = (base.getZ() - 6) >> 4; z <= (base.getZ() + 18) >> 4; z++) {
                BlockPos in = new BlockPos((x << 4) + 8, base.getY(), (z << 4) + 8);
                level.getChunk(x, z);
                while (!level.isPositionEntityTicking(in) && System.nanoTime() < giveUp) {
                    if (!level.getChunkSource().pollTask()) Thread.onSpinWait();
                }
            }
        }
        for (int x = -7; x <= 7; x++) {
            for (int z = -6; z <= 18; z++) {
                level.setBlock(base.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 3);
                for (int y = 1; y <= 6; y++) level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        // The test world is kept from run to run: whatever a failed test left standing here goes.
        level.getEntities((Entity) null, new AABB(base).inflate(48), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "kc-test"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), helper.getLevel(), cookie.gameProfile(), ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.setGameMode(GameType.ADVENTURE);
        return player;
    }

    public static void require(GameTestHelper helper, boolean ok, String message) {
        if (!ok) helper.fail(message);
    }

    private static Mob scraper(ServerLevel level, Vec3 at) {
        Mob mob = EnemyEntities.SCRAPER.get().create(level);
        mob.moveTo(at);
        mob.setNoAi(true);
        level.addFreshEntity(mob);
        return mob;
    }

    @GameTest(template = "empty", batch = "utility_stop_button", timeoutTicks = 200)
    public static void stopButtonClearsShotsAndShoves(GameTestHelper helper) {
        BlockPos base = new BlockPos(0, 102, -10);
        ServerPlayer player = stage(helper, base);
        ServerLevel level = player.serverLevel();
        Vec3 feet = player.position();
        ItemStack stack = new ItemStack(UtilityModule.STOP_BUTTON.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        AABB room = new AABB(base).inflate(48);
        Mob[] placed = new Mob[2];

        helper.runAtTickTime(20, () -> {
            level.getEntities((Entity) null, room, e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
            Mob near = placed[0] = scraper(level, feet.add(0, 0, 4)), far = placed[1] = scraper(level, feet.add(0, 0, 12));
            for (int i = -1; i <= 1; i++) {
                EnemyProjectiles.spawn(level, null, feet.add(i * 2, 2, 14), new Vec3(0, 0, -1), 6, ProjectileColor.ORANGE, 1f, KcIds.id("test"), 200);
            }
            require(helper, !level.getEntities((Entity) null, room, e -> e instanceof KcEnemyProjectile).isEmpty(), "no shots to clear");
            float health = near.getHealth();
            near.setDeltaMovement(Vec3.ZERO);
            far.setDeltaMovement(Vec3.ZERO);
            UtilityModule.STOP_BUTTON.get().press(player, stack, false);
            require(helper, level.getEntities((Entity) null, room, e -> e instanceof KcEnemyProjectile && e.isAlive()).isEmpty(), "shots left");
            require(helper, near.getDeltaMovement().z > 0.5 && near.getDeltaMovement().y > 0.1, "not shoved away: " + near.getDeltaMovement());
            require(helper, far.getDeltaMovement().horizontalDistance() < 1e-4, "shoved from too far");
            require(helper, near.getHealth() == health, "it hurt");
            require(helper, stack.getCount() == 1, "not used up");
        });
        helper.runAtTickTime(60, () -> {
            require(helper, level.getEntitiesOfClass(StopButtonSlamEntity.class, room).isEmpty(), "the slam is still there");
            placed[0].discard();
            placed[1].discard();
            player.getCooldowns().removeCooldown(UtilityModule.STOP_BUTTON.get());
            UtilityModule.STOP_BUTTON.get().press(player, stack, false);
            require(helper, stack.getCount() == 1, "used up with nothing to stop");
            level.getServer().getPlayerList().remove(player);
            helper.succeed();
        });
    }
}
