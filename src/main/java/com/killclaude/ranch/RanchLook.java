package com.killclaude.ranch;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Volume;
import com.killclaude.world.hub.Hub;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

/**
 * What stands on the ranch in the hub (docs/RANCH.md §7): the host's levels, in real blocks that everybody sees. The hub itself is built with the
 * empty meadow and both rooms at level 1. Whatever is more than that a {@link Painter} puts on its {@link RanchSites.Spot}, as soon as the
 * ranch is loaded, and again whenever the host or their level changes. A building without a painter stays as the hub has it.
 */
public final class RanchLook {
    private RanchLook() {}

    /** Builds one level of something. */
    @FunctionalInterface
    public interface Painter {
        /**
         * Called for every level above {@link Building#first}, each time on the spot as the hub has it, so nothing of another level is there. A room
         * starts from its level 1. Must give the same blocks each time, and touch only what the spot {@code has}: the rest is not taken over.
         *
         * @param s in level coordinates, as everywhere in {@code rooms/content/hub}. Only the spot and two blocks round it are there to look at
         */
        void paint(Sculpt s, RanchSites.Spot spot, int level);
    }

    /** For what is there besides blocks: carts, crowds, bodies of Sable. */
    @FunctionalInterface
    public interface Changed {
        /**
         * The blocks of level {@code to} stand now.
         *
         * @param bought whether the host has just built it, so that it may make a show of it. The dust and the noise come by themselves
         */
        void changed(ServerLevel level, RanchSites.Spot spot, int from, int to, boolean bought);
    }

    /** Ticks between two looks at what the host has. */
    private static final int EVERY = 10;
    /** How far round a spot a painter can see. */
    private static final int ROUND = 2;

    private static final Map<Building, Painter> PAINTERS = new ConcurrentHashMap<>();
    private static final Map<Building, List<Changed>> LISTENERS = new ConcurrentHashMap<>();

    /** Who is on this server, whoever joined first at the front. */
    private static final Set<UUID> JOINED = new LinkedHashSet<>();
    /** What stands in each version of the hub, by {@link Building#ordinal}. The key is whether it is the one after the first win. */
    private static final Map<Boolean, int[]> STANDS = new HashMap<>();
    /** Whose levels all stand there. */
    private static final Map<Boolean, UUID> WHOSE = new HashMap<>();
    /** The same as {@link #STANDS}, as this client was told. */
    private static final Map<Boolean, int[]> TOLD = new ConcurrentHashMap<>();

    /** Call it once, in the {@code init} of the module that owns the building. */
    public static void paint(Building building, Painter painter) {
        PAINTERS.put(building, painter);
    }

    public static boolean painted(Building building) {
        return PAINTERS.containsKey(building);
    }

    /** Call it in a module's {@code init}. */
    public static void listen(Building building, Changed changed) {
        LISTENERS.computeIfAbsent(building, k -> new CopyOnWriteArrayList<>()).add(changed);
    }

    /** Which level of it stands in this hub, on either side: what a hologram names, and what pets can play on. Not the level of whoever asks. */
    public static int level(Level level, Building building) {
        if (!Hub.isHub(level)) return building.first();
        return (level.isClientSide ? TOLD : STANDS).getOrDefault(Hub.isAfter(level), NOTHING)[building.ordinal()];
    }

    private static final int[] NOTHING = Arrays.stream(Building.values()).mapToInt(Building::first).toArray();

    // ---- Keeping it as the host has it -------------------------------------------------------------

    static void init(IEventBus bus) {
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            JOINED.add(player.getUUID());
            for (boolean after : new boolean[] {false, true}) KcNetwork.sendToPlayer(player, stands(after));
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> JOINED.remove(event.getEntity().getUUID()));
        bus.addListener((ServerTickEvent.Post event) -> {
            if (event.getServer().getTickCount() % EVERY == 0) look(event.getServer());
        });
        bus.addListener((ServerStoppedEvent event) -> {
            JOINED.clear();
            STANDS.clear();
            WHOSE.clear();
        });
    }

    /** The hub was put down again, as it is authored. What was built goes back on it with the next look. */
    public static void rebuilt(MinecraftServer server, boolean after) {
        WHOSE.remove(after);
        if (STANDS.remove(after) != null) tell(server, after);
    }

    private static void look(MinecraftServer server) {
        if (PAINTERS.isEmpty()) return;
        ServerPlayer host = host(server, List.copyOf(JOINED));
        // Before anybody's levels are known, and after everybody has left, it stays as it is.
        if (host == null) return;
        Built built = Profiles.get(host, Built.PART);
        for (boolean after : new boolean[] {false, true}) {
            ServerLevel level = server.getLevel(HubLayout.LAND.dimension(after));
            if (level == null || level.players().isEmpty() || !Hub.ready(after)) continue;
            int[] stands = STANDS.computeIfAbsent(after, k -> NOTHING.clone());
            boolean known = host.getUUID().equals(WHOSE.get(after)), all = true, any = false;
            Site land = Levels.get(HubLayout.LAND.id(after)).join();
            for (Building one : Building.values()) {
                int had = stands[one.ordinal()], want = built.level(one);
                if (had == want || !painted(one)) continue;
                RanchSites.Spot spot = RanchSites.of(one);
                // It is put there when somebody comes near enough to load it.
                if (!loaded(level, land, spot)) {
                    all = false;
                    continue;
                }
                put(level, land, one, want);
                stands[one.ordinal()] = want;
                any = true;
                boolean bought = known && want > had;
                if (bought) show(level, land, spot);
                for (Changed listener : LISTENERS.getOrDefault(one, List.of())) listener.changed(level, spot, had, want, bought);
            }
            if (all) WHOSE.put(after, host.getUUID());
            else WHOSE.remove(after);
            if (any) tell(server, after);
        }
    }

    /**
     * Whose ranch it is: the owner of the world that is open to friends, or on a dedicated server whoever of those here joined first.
     *
     * @param joined everybody here, the first first
     * @return null while their profile hasn't arrived
     */
    public static @Nullable ServerPlayer host(MinecraftServer server, List<UUID> joined) {
        boolean owned = server.getSingleplayerProfile() != null;
        for (UUID id : joined) {
            // Asked for by name, since dying makes a new player of them.
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || owned && !server.isSingleplayerOwner(player.getGameProfile())) continue;
            return Profiles.ready(player) ? player : null;
        }
        return null;
    }

    private static boolean loaded(ServerLevel level, Site land, RanchSites.Spot spot) {
        BlockPos from = land.world(new BlockPos(spot.box().minX(), spot.box().minY(), spot.box().minZ())), to = land.world(new BlockPos(spot.box().maxX(), spot.box().maxY(), spot.box().maxZ()));
        for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) if (!level.hasChunk(x, z)) return false;
        return true;
    }

    private static void show(ServerLevel level, Site land, RanchSites.Spot spot) {
        Vec3 middle = land.world(spot.middle());
        double x = spot.box().getXSpan() / 4.0, z = spot.box().getZSpan() / 4.0;
        // Dust all round it, where the new blocks don't hide it.
        AABB rim = land.world(AABB.of(spot.box()));
        for (double t = 0; t < 1; t += 0.05) for (int side = 0; side < 2; side++) {
            level.sendParticles(ParticleTypes.CLOUD, rim.minX + rim.getXsize() * t, middle.y + 0.3, side == 0 ? rim.minZ : rim.maxZ, 2, 0.3, 0.2, 0.3, 0.04);
            level.sendParticles(ParticleTypes.CLOUD, side == 0 ? rim.minX : rim.maxX, middle.y + 0.3, rim.minZ + rim.getZsize() * t, 2, 0.3, 0.2, 0.3, 0.04);
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), middle.x, middle.y + 1, middle.z, 80, x, 0.7, z, 0.1);
        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 2, 0.7f);
        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.VILLAGER_WORK_TOOLSMITH, SoundSource.BLOCKS, 1.5f, 0.8f);
    }

    // ---- Blocks ----------------------------------------------------------------------------------

    /**
     * Puts that level on its spot, whatever stands there now, and whoever would be inside a block then outside. The spot must be loaded.
     *
     * @param land the hub, whose own blocks are the ground
     */
    public static void put(ServerLevel level, Site land, Building building, int to) {
        Painter painter = PAINTERS.get(building);
        put(level, land, RanchSites.of(building), to > building.first() ? painter : null, to);
    }

    /** @param painter null for the spot as the hub has it */
    public static void put(ServerLevel level, Site land, RanchSites.Spot spot, @Nullable Painter painter, int to) {
        List<String> strays = new ArrayList<>();
        Volume plan = plan(land, spot, painter, to, strays);
        if (!strays.isEmpty()) KillClaude.LOGGER.error("[ranch] level {} of {} is painted outside of its spot, which is left out: {}", to, spot.id(), strays);
        BoundingBox box = spot.box();
        // Those stuck before are none of ours: some sit in a stair on purpose.
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, land.world(AABB.of(box)), one -> !one.isSpectator() && !stuck(level, one));
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = box.minY(); y <= box.maxY(); y++) for (int z = box.minZ(); z <= box.maxZ(); z++) for (int x = box.minX(); x <= box.maxX(); x++) {
            if (!spot.has(x, y, z)) continue;
            at.set(land.origin.getX() + x, land.origin.getY() + y, land.origin.getZ() + z);
            BlockState want = plan.at(x, y, z);
            // No neighbour is asked: everything is as painted, and nothing drops or falls.
            if (level.getBlockState(at) != want) level.setBlock(at, want, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
            CompoundTag tag = plan.blockEntities().get(BlockPos.asLong(x, y, z));
            BlockEntity entity = tag == null ? null : level.getBlockEntity(at);
            if (entity == null) continue;
            entity.loadWithComponents(tag, level.registryAccess());
            entity.setChanged();
            level.sendBlockUpdated(at, want, want, Block.UPDATE_CLIENTS);
        }
        int n = 0;
        for (LivingEntity one : near) if (stuck(level, one)) out(level, land, spot, one, n++);
    }

    private static boolean stuck(ServerLevel level, LivingEntity one) {
        return !level.noBlockCollision(one, one.getBoundingBox().deflate(0.01));
    }

    /** Up a step if that is enough, or else before the front, side by side. */
    private static void out(ServerLevel level, Site land, RanchSites.Spot spot, LivingEntity one, int n) {
        Vec3 side = Vec3.atLowerCornerOf(spot.front().getClockWise().getNormal());
        Vec3 to = land.world(spot.before(1)).add(side.scale(n % 5 - 2));
        for (double up = 0.25; up <= 1; up += 0.25) {
            if (!level.noBlockCollision(one, one.getBoundingBox().deflate(0.01).move(0, up, 0))) continue;
            to = one.position().add(0, up, 0);
            break;
        }
        one.stopRiding();
        one.teleportTo(level, to.x, to.y, to.z, Set.of(), one.getYRot(), one.getXRot());
        one.setDeltaMovement(Vec3.ZERO);
        one.resetFallDistance();
    }

    /**
     * That level of it on the hub's own blocks: the spot and a little round it.
     *
     * @param strays gets what the painter did outside of its spot
     */
    private static Volume plan(Site land, RanchSites.Spot spot, @Nullable Painter painter, int to, List<String> strays) {
        BoundingBox box = spot.box().inflatedBy(ROUND);
        Volume plan = new Volume();
        for (int y = box.minY(); y <= box.maxY(); y++) for (int z = box.minZ(); z <= box.maxZ(); z++) for (int x = box.minX(); x <= box.maxX(); x++) {
            BlockState state = ground(land, x, y, z);
            if (state != null) plan.set(x, y, z, state);
        }
        land.volume.blockEntities().long2ObjectEntrySet().forEach(entry -> {
            BlockPos at = BlockPos.of(entry.getLongKey());
            if (box.isInside(at)) plan.blockEntity(at.getX(), at.getY(), at.getZ(), entry.getValue().copy());
        });
        if (painter == null) return plan;
        Sculpt s = new Sculpt(plan, land.sculpt.seed);
        s.look = land.sculpt.look;
        painter.paint(s, spot, to);
        plan.forEachSection((key, states) -> {
            for (int i = 0; i < states.length && strays.size() < 8; i++) {
                int x = (SectionPos.x(key) << 4) + (i & 15), y = (SectionPos.y(key) << 4) + (i >> 8), z = (SectionPos.z(key) << 4) + (i >> 4 & 15);
                BlockState is = states[i] == null ? Sculpt.AIR : states[i], was = box.isInside(x, y, z) ? ground(land, x, y, z) : null;
                if (!spot.has(x, y, z) && is != (was == null ? Sculpt.AIR : was)) strays.add(x + " " + y + " " + z + " " + is);
            }
        });
        s.connect();
        return plan;
    }

    /** Read past the volume's own shortcut, which is for one thread. */
    private static @Nullable BlockState ground(Site land, int x, int y, int z) {
        BlockState[] section = land.volume.sectionAt(x >> 4, y >> 4, z >> 4);
        return section == null ? null : section[(y & 15) << 8 | (z & 15) << 4 | x & 15];
    }

    /** What the painter of this building does outside of its spot at that level, for tests. */
    public static List<String> strays(Site land, Building building, int to) {
        List<String> strays = new ArrayList<>();
        Painter painter = PAINTERS.get(building);
        if (painter != null && to > building.first()) plan(land, RanchSites.of(building), painter, to, strays);
        return strays;
    }

    /** Everything at that level on the sculpted hub itself, for {@code levelViews}. */
    public static void paintOn(Site land, int to) {
        for (Building one : Building.values()) {
            Painter painter = PAINTERS.get(one);
            if (painter == null || to <= one.first()) continue;
            RanchSites.Spot spot = RanchSites.of(one);
            List<String> strays = new ArrayList<>();
            Volume plan = plan(land, spot, painter, to, strays);
            if (!strays.isEmpty()) KillClaude.LOGGER.warn("[ranch] level {} of {} is painted outside of its spot: {}", to, spot.id(), strays);
            BoundingBox box = spot.box();
            for (int y = box.minY(); y <= box.maxY(); y++) for (int z = box.minZ(); z <= box.maxZ(); z++) for (int x = box.minX(); x <= box.maxX(); x++) {
                if (spot.has(x, y, z)) land.volume.set(x, y, z, plan.get(x, y, z));
            }
        }
    }

    // ---- Telling the clients ------------------------------------------------------------------------

    /** S2C: what stands in one version of the hub, by {@link Building#ordinal}. Everybody on a server has the same build. */
    public record Stands(boolean after, int[] levels) implements CustomPacketPayload {
        public static final Type<Stands> TYPE = new Type<>(KcIds.id("ranch_stands"));
        public static final StreamCodec<FriendlyByteBuf, Stands> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeBoolean(payload.after);
            buf.writeVarIntArray(payload.levels);
        }, buf -> new Stands(buf.readBoolean(), buf.readVarIntArray(Building.values().length)));

        @Override
        public Type<Stands> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Stands.TYPE, Stands.CODEC, (payload, ctx) -> {
            if (payload.levels.length == NOTHING.length) TOLD.put(payload.after, payload.levels);
        });
    }

    /** With a copy: in one's own world the client gets the very same object. */
    private static Stands stands(boolean after) {
        return new Stands(after, STANDS.getOrDefault(after, NOTHING).clone());
    }

    private static void tell(MinecraftServer server, boolean after) {
        Stands now = stands(after);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) KcNetwork.sendToPlayer(player, now);
    }
}
