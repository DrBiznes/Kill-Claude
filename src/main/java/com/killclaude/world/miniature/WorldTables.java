package com.killclaude.world.miniature;

import com.killclaude.KillClaude;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubWorlds;
import com.killclaude.world.hub.Hub;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The worktables in the hub's workshop, on the server: takes the sheet off when a player who has earned it looks, and finishes the model the same way. */
public final class WorldTables {
    private WorldTables() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredBlock<WorldTableBlock> BLOCK = BLOCKS.registerBlock("world_table", WorldTableBlock::new,
            BlockBehaviour.Properties.of().noOcclusion().dynamicShape().noLootTable().strength(-1, 3600000).pushReaction(PushReaction.BLOCK));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WorldTableBlock.Table>> ENTITY = ENTITIES.register("world_table",
            () -> BlockEntityType.Builder.of(WorldTableBlock.Table::new, BLOCK.get()).build(null));

    /** From just inside the way in, the farthest table of the ground floor is nineteen blocks away. */
    private static final double SEEN_FROM = 20;
    /** Between one step and the next, for somebody who has earned both. In ticks. */
    private static final int REST = 50;
    private static final int EVERY = 10;

    /** The worlds of the player at this computer. The client puts it in. */
    public static Supplier<Worlds> own = () -> Worlds.NONE;

    private static final Map<UUID, Integer> LAST = new HashMap<>();
    private static final Set<UUID> EXPECTED = new HashSet<>();

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            if (event.getServer().getTickCount() % EVERY == 0) for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) look(player);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            LAST.clear();
            EXPECTED.clear();
        });
    }

    static Worlds of(Player player) {
        return player instanceof ServerPlayer there ? Profiles.get(there, Worlds.PART) : own.get();
    }

    private static void look(ServerPlayer player) {
        if (HubLayout.of(player.level()) != HubLayout.LAND) return;
        if (EXPECTED.remove(player.getUUID())) {
            Vec3 at = HubLayout.LAND.world(HubWorlds.BEFORE_THEM);
            // Nobody has been near, so the chunk may not be there yet, and one that isn't has no ground.
            player.level().getChunkAt(BlockPos.containing(at));
            BlockPos ground = player.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(at));
            player.teleportTo(player.serverLevel(), at.x, ground.getY(), at.z, -90, 0);
            return;
        }
        int now = player.server.getTickCount();
        if (!Profiles.ready(player) || now - LAST.getOrDefault(player.getUUID(), now - REST) < REST) return;
        for (int i = 0; i < MiniWorld.ALL.size(); i++) {
            if (!inView(player, HubLayout.LAND.world(HubWorlds.at(i)))) continue;
            int next = next(MiniWorld.ALL.get(i), Profiles.get(player, Worlds.PART), Profiles.get(player, Unveiled.PART));
            if (next < 0) continue;
            String id = MiniWorld.ALL.get(i).id();
            Profiles.change(player, Unveiled.PART, seen -> seen.with(id, next));
            LAST.put(player.getUUID(), now);
            return;
        }
    }

    /** One step at a time: a world beaten on the first visit is uncovered first and finished then. @return -1 if there is nothing new */
    public static int next(MiniWorld world, Worlds mine, Unveiled seen) {
        int is = seen.get(world.id());
        return is < world.earned(mine) ? is + 1 : -1;
    }

    private static boolean inView(ServerPlayer player, BlockPos table) {
        Vec3 way = Vec3.atBottomCenterOf(table).add(0, 1.5, 0).subtract(player.getEyePosition());
        return way.length() < SEEN_FROM && way.normalize().dot(player.getLookAngle()) > 0.6 && clear(player, player.getEyePosition(), way);
    }

    /** No wall or floor in between: a table on the floor below is not looked at through the one above it. A rail or a stair hides nothing. */
    private static boolean clear(ServerPlayer player, Vec3 eye, Vec3 way) {
        double far = way.length();
        for (double at = 0.5; at < far; at += 0.25) {
            BlockPos p = BlockPos.containing(eye.add(way.scale(at / far)));
            if (player.level().getBlockState(p).isSolidRender(player.level(), p)) return false;
        }
        return true;
    }

    /** From the playground: to the workshop's way in. */
    static void visit(ServerPlayer player, boolean after) {
        EXPECTED.add(player.getUUID());
        Hub.toLand(player, after);
    }
}
