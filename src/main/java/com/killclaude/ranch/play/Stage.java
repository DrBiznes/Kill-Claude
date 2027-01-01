package com.killclaude.ranch.play;

import com.killclaude.KcIds;
import com.killclaude.net.KcNetwork;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.Ranch;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** What happens on the sparring stage: its bell starts a bout, and two who are in the ring may shove each other about without anybody being hurt. */
public final class Stage {
    private Stage() {}

    /** How long the crowd cheers after the bell, and after a shove, in ticks. */
    public static final int BOUT = 120, SHOVE = 30;
    private static final int BELL_EVERY = 60, SHOVE_EVERY = 10, HEARS = 48;

    private static final double X = HubRanch.MIDDLE.x - 0.5, F = HubRanch.MIDDLE.y, Z = HubRanch.MIDDLE.z - 0.5;
    /** The ring and the air over it, and where one clicks to ring the bell, in level coordinates. */
    public static final AABB RING = new AABB(X + 2, F, Z - 13, X + 9, F + 4, Z - 6);
    public static final BlockPos BELL = BlockPos.containing(X + 9.5, F + 1.5, Z - 5.5);

    private static final Map<ResourceKey<Level>, Long> RUNG = new HashMap<>();
    private static final Map<UUID, Long> SHOVED = new HashMap<>();

    /** Wired by {@code client/StageView}. */
    public static volatile Consumer<Cheer> onCheer = cheer -> {};

    /** S2C: the crowd cheers for that long, and the bell swings if it was what started it. */
    public record Cheer(int ticks, boolean bell) implements CustomPacketPayload {
        public static final Type<Cheer> TYPE = new Type<>(KcIds.id("ranch_cheer"));
        public static final StreamCodec<FriendlyByteBuf, Cheer> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeVarInt(payload.ticks);
            buf.writeBoolean(payload.bell);
        }, buf -> new Cheer(buf.readVarInt(), buf.readBoolean()));

        @Override
        public Type<Cheer> type() {
            return TYPE;
        }
    }

    static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(KcNetwork.VERSION).playToClient(Cheer.TYPE, Cheer.CODEC, (payload, ctx) -> onCheer.accept(payload)));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (event.getEntity() instanceof ServerPlayer player && event.getHand() == InteractionHand.MAIN_HAND && !player.isSpectator()) rung(player, event.getPos());
        });
        // Before the weapons, which would swallow the blow without a shove.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (AttackEntityEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof ServerPlayer other && shove(player, other)) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            RUNG.clear();
            SHOVED.clear();
        });
    }

    /** @return whether that was the stage's bell and it started something */
    public static boolean rung(ServerPlayer player, BlockPos at) {
        ServerLevel level = player.serverLevel();
        if (RanchLook.level(level, Building.SPARRING_STAGE) < 2 || !Ranch.at(player) || !at.equals(HubLayout.LAND.world(BELL))) return false;
        if (!cooled(RUNG, level.dimension(), level.getGameTime(), BELL_EVERY)) return false;
        level.playSound(null, at, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2, 1);
        return tell(level, BOUT, true);
    }

    /** @return whether both stand in the ring, so that this is play and nobody is hurt */
    public static boolean shove(ServerPlayer from, ServerPlayer to) {
        ServerLevel level = from.serverLevel();
        AABB ring = HubLayout.LAND.world(RING);
        if (from == to || to.level() != level || RanchLook.level(level, Building.SPARRING_STAGE) < 1 || !Ranch.at(from) || !ring.contains(from.position()) || !ring.contains(to.position())) return false;
        if (cooled(SHOVED, from.getUUID(), level.getGameTime(), SHOVE_EVERY)) {
            Vec3 way = to.position().subtract(from.position()).multiply(1, 0, 1).normalize();
            to.setDeltaMovement(way.x * 0.45, 0.25, way.z * 0.45);
            to.hurtMarked = true;
            tell(level, SHOVE, false);
        }
        return true;
    }

    private static <K> boolean cooled(Map<K, Long> last, K who, long now, int every) {
        Long was = last.get(who);
        // A time from another world may be ahead of this one.
        if (was != null && now >= was && now - was < every) return false;
        last.put(who, now);
        return true;
    }

    /** The crowd cheers for a bout of the pets'. */
    public static void cheer(ServerLevel level, int ticks) {
        if (HubLayout.of(level) == HubLayout.LAND) tell(level, ticks, false);
    }

    private static boolean tell(ServerLevel level, int ticks, boolean rung) {
        Vec3 bell = Vec3.atCenterOf(HubLayout.LAND.world(BELL));
        for (ServerPlayer player : level.players()) if (player.position().closerThan(bell, HEARS)) KcNetwork.sendToPlayer(player, new Cheer(ticks, rung));
        return true;
    }
}
