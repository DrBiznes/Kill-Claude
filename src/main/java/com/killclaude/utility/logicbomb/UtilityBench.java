package com.killclaude.utility.logicbomb;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.physics.SableBridge;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** For the tests of the thrown utilities: a stone floor of their own in the arena, a player without a client, and enemies. */
public final class UtilityBench {
    public final GameTestHelper helper;
    public final ServerLevel level;
    public final BlockPos base;
    public final ServerPlayer player;
    private final List<Entity> made = new ArrayList<>();

    public UtilityBench(GameTestHelper helper, BlockPos base) {
        this.helper = helper;
        this.base = base;
        this.level = helper.getLevel().getServer().getLevel(KcIds.ARENA);
        int cx = base.getX() >> 4, cz = base.getZ() >> 4;
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 2; z <= cz + 3; z++) {
                level.getChunk(x, z);
                level.setChunkForced(x, z, true);
            }
        }
        // Until the chunks are ticking, an entity that moves into one stands still there.
        long giveUp = System.nanoTime() + 30_000_000_000L;
        for (int x = (base.getX() - 7) >> 4; x <= (base.getX() + 7) >> 4; x++) {
            for (int z = (base.getZ() - 6) >> 4; z <= (base.getZ() + 18) >> 4; z++) {
                while (!level.isPositionEntityTicking(new BlockPos((x << 4) + 8, base.getY(), (z << 4) + 8)) && System.nanoTime() < giveUp) {
                    if (!level.getChunkSource().pollTask()) Thread.onSpinWait();
                }
            }
        }
        SableBridge.removeInside(level, new AABB(base).inflate(20));
        for (int x = -7; x <= 7; x++) {
            for (int z = -6; z <= 18; z++) {
                level.setBlock(base.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 3);
                for (int y = 1; y <= 7; y++) level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        level.getEntities((Entity) null, new AABB(base).inflate(20), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
        GameProfile profile = new GameProfile(UUID.randomUUID(), "kc-test");
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.teleportTo(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        player.setGameMode(GameType.ADVENTURE);
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        player.setHealth(1000);
    }

    /** A point of the world, from the floor's middle block. */
    public Vec3 at(double x, double y, double z) {
        return Vec3.atLowerCornerOf(base).add(0.5 + x, 1 + y, 0.5 + z);
    }

    /** An enemy with much health, standing still unless {@code thinking}. */
    public LivingEntity enemy(ResourceLocation id, Vec3 at, boolean thinking) {
        LivingEntity e = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.get(id).create(level);
        e.moveTo(at.x, at.y, at.z, 180f, 0f);
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        e.setHealth(500);
        if (!thinking && e instanceof Mob mob) mob.setNoAi(true);
        level.addFreshEntity(e);
        made.add(e);
        return e;
    }

    public void hold(ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    /** One click with what is in the hand, aimed at a point, its cooldown not waited for. */
    public void click(Vec3 aim, boolean secondary) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, aim);
        ItemStack stack = player.getMainHandItem();
        player.getCooldowns().removeCooldown(stack.getItem());
        if (stack.getItem() instanceof com.killclaude.utility.UtilityItem item) item.press(player, stack, secondary);
    }

    public void check(boolean ok, String message) {
        if (ok) return;
        KillClaude.LOGGER.error("[utility] FAIL {}", message);
        helper.fail(message);
    }

    public void done() {
        made.forEach(Entity::discard);
        level.getEntities((Entity) null, new AABB(base).inflate(24), e -> e instanceof ThrownUtility).forEach(Entity::discard);
        SableBridge.removeInside(level, new AABB(base).inflate(20));
        player.getServer().getPlayerList().remove(player);
        helper.succeed();
    }
}
