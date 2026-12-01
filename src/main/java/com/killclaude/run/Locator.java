package com.killclaude.run;

import com.killclaude.combat.CombatZones;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.LocatorPayload;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Feeds the locator bar (HUD_AND_UI §2a). Teammates are every other player in the same combat
 * zone (there is no party yet, so a zone's players are the party). Objectives are marks that the
 * run, the layout or the playground put here. Sent to each player in a combat zone every
 * {@link #INTERVAL} ticks while there is something to show. Server thread only.
 */
public final class Locator {
    private Locator() {}

    /** What a marker is. The ordinal goes over the wire; append only. */
    public enum Kind {
        TEAMMATE,
        GUARDIAN,
        CHEST,
        EXIT
    }

    /**
     * @param entity follow this entity instead of {@code pos} (a mark whose entity is gone is skipped)
     * @param profile face to draw, for a teammate mark
     */
    public record Mark(Kind kind, ResourceKey<Level> dimension, Vec3 pos, @Nullable UUID entity, @Nullable UUID profile, boolean downed) {
        public Mark withDowned(boolean value) {
            return new Mark(kind, dimension, pos, entity, profile, value);
        }
    }

    public static final int INTERVAL = 4;
    /** Objectives shown at once; the nearest win. Teammates are never capped. */
    public static final int MAX_OBJECTIVES = 2;

    private static final Map<String, Mark> MARKS = new LinkedHashMap<>();
    private static final Set<UUID> SENT_NON_EMPTY = new HashSet<>();

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            MARKS.clear();
            SENT_NON_EMPTY.clear();
        });
    }

    public static void put(String id, Mark mark) {
        MARKS.put(id, mark);
    }

    @Nullable
    public static Mark get(String id) {
        return MARKS.get(id);
    }

    /** Removes every mark whose id starts with the prefix; returns how many. */
    public static int removeAll(String prefix) {
        int before = MARKS.size();
        MARKS.keySet().removeIf(id -> id.startsWith(prefix));
        return before - MARKS.size();
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % INTERVAL != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean zone = CombatZones.isCombatZone(player);
            List<LocatorPayload.Entry> entries = zone ? entriesFor(player) : List.of();
            if (entries.isEmpty()) {
                // One empty update when the bar should go away, then silence.
                if (SENT_NON_EMPTY.remove(player.getUUID())) KcNetwork.sendToPlayer(player, new LocatorPayload(List.of()));
            } else {
                SENT_NON_EMPTY.add(player.getUUID());
                KcNetwork.sendToPlayer(player, new LocatorPayload(entries));
            }
        }
    }

    private static List<LocatorPayload.Entry> entriesFor(ServerPlayer viewer) {
        ServerLevel level = viewer.serverLevel();
        List<LocatorPayload.Entry> out = new ArrayList<>();
        for (ServerPlayer other : level.players()) {
            if (other == viewer || other.isSpectator()) continue;
            out.add(entry(Kind.TEAMMATE, false, other.position(), other.getUUID()));
        }
        List<LocatorPayload.Entry> objectives = new ArrayList<>();
        for (Mark mark : MARKS.values()) {
            if (mark.dimension() != level.dimension()) continue;
            Vec3 pos = mark.pos();
            if (mark.entity() != null) {
                Entity entity = level.getEntity(mark.entity());
                if (entity == null || !entity.isAlive()) continue;
                pos = entity.position();
            }
            LocatorPayload.Entry entry = entry(mark.kind(), mark.downed(), pos, mark.profile());
            (mark.kind() == Kind.TEAMMATE ? out : objectives).add(entry);
        }
        Vec3 eye = viewer.position();
        objectives.sort((a, b) -> Double.compare(eye.distanceToSqr(a.x(), a.y(), a.z()), eye.distanceToSqr(b.x(), b.y(), b.z())));
        out.addAll(objectives.subList(0, Math.min(MAX_OBJECTIVES, objectives.size())));
        return out;
    }

    private static LocatorPayload.Entry entry(Kind kind, boolean downed, Vec3 pos, @Nullable UUID profile) {
        return new LocatorPayload.Entry(kind.ordinal(), downed ? LocatorPayload.FLAG_DOWNED : 0, pos.x, pos.y, pos.z, profile);
    }
}
