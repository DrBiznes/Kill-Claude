package com.killclaude.run;

import com.killclaude.combat.CombatZones;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.LocatorPayload;
import com.killclaude.rooms.level.LiveSite;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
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
 * Feeds the locator bar (HUD_AND_UI §2a). In a run it shows each player their own next goals ({@link Run#goals})
 * and the teammates, or the way to them when they are in another part of the layer. The playground puts marks here by hand. Sent to each player in a combat zone every
 * {@link #INTERVAL} ticks while there is something to show. Server thread only.
 */
public final class Locator {
    private Locator() {}

    /** What a marker is. The ordinal goes over the wire; append only. */
    public enum Kind {
        TEAMMATE,
        GUARDIAN,
        CHEST,
        EXIT,
        /** A branch that is still to be done. */
        BRANCH,
        MONUMENT,
        BELL,
        /** The shopkeeper's. */
        SHOP,
        /** A mountain shrine nobody has used. */
        MOUNTAIN_SHRINE,
        /** Somebody a new player is to go and talk to. */
        TASK,
        FOOD_SHOP,
        LOCAL_SHOP,
        CHANCE_SHRINE,
        COPY_PRESS,
        GROVE,
        /** A combat shrine nobody has used. */
        COMBAT_SHRINE
    }

    /**
     * @param entity follow this entity instead of {@code pos} (a mark whose entity is gone is skipped)
     * @param profile face to draw, for a teammate mark
     * @param label   what it is called, shown over the place itself
     * @param colour  tints the icon
     */
    public record Mark(Kind kind, ResourceKey<Level> dimension, Vec3 pos, @Nullable UUID entity, @Nullable UUID profile, boolean downed,
            @Nullable Component label, int colour) {
        public Mark(Kind kind, ResourceKey<Level> dimension, Vec3 pos, @Nullable UUID entity, @Nullable UUID profile, boolean downed) {
            this(kind, dimension, pos, entity, profile, downed, null, 0xFFFFFF);
        }

        /** A goal, with its name. */
        public static Mark goal(Kind kind, ResourceKey<Level> dimension, Vec3 pos, Component label, int colour) {
            return new Mark(kind, dimension, pos, null, null, false, label, colour);
        }

        public Mark withDowned(boolean value) {
            return new Mark(kind, dimension, pos, entity, profile, value, label, colour);
        }
    }

    public static final int INTERVAL = 4;
    /** Objectives shown at once; the nearest win. Teammates are never capped. */
    public static final int MAX_OBJECTIVES = 4;

    private static final Map<String, Mark> MARKS = new LinkedHashMap<>();
    private static final Set<UUID> SENT_NON_EMPTY = new HashSet<>();

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            MARKS.clear();
            SENT_NON_EMPTY.clear();
        });
    }

    /** Marks that are one player's own, asked for each time. */
    public static final List<Function<ServerPlayer, @Nullable Mark>> OWN = new ArrayList<>();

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

    /** What a player's bar and maps show now. */
    public static List<LocatorPayload.Entry> entriesFor(ServerPlayer viewer) {
        ServerLevel level = viewer.serverLevel();
        List<LocatorPayload.Entry> out = new ArrayList<>();
        Run run = RunManager.current();
        if (run != null && !run.has(viewer)) run = null;
        for (ServerPlayer other : level.players()) {
            if (other == viewer || other.isSpectator()) continue;
            if (run != null && run.siteOf(other) != run.siteOf(viewer)) {
                // In another branch: that is another place, so it is the way there that is shown.
                Vec3 way = run.wayTo(viewer, other);
                if (way != null) out.add(new LocatorPayload.Entry(Kind.TEAMMATE.ordinal(), LocatorPayload.FLAG_AWAY, way.x, way.y, way.z, other.getUUID(), run.whereabouts(other), 0xFFFFFF));
                continue;
            }
            out.add(new LocatorPayload.Entry(Kind.TEAMMATE.ordinal(), 0, other.getX(), other.getY(), other.getZ(), other.getUUID(), null, 0xFFFFFF));
        }
        List<LocatorPayload.Entry> objectives = new ArrayList<>();
        List<Mark> marks = new ArrayList<>(MARKS.values());
        if (run != null) marks.addAll(run.goals(viewer));
        OWN.stream().map(own -> own.apply(viewer)).filter(Objects::nonNull).forEach(marks::add);
        for (Mark mark : marks) {
            if (mark.dimension() != level.dimension()) continue;
            Vec3 pos = mark.pos();
            if (mark.entity() != null) {
                Entity entity = level.getEntity(mark.entity());
                if (entity == null || !entity.isAlive()) continue;
                pos = entity.position();
            }
            LocatorPayload.Entry entry = new LocatorPayload.Entry(mark.kind().ordinal(), mark.downed() ? LocatorPayload.FLAG_DOWNED : 0,
                    pos.x, pos.y, pos.z, mark.profile(), mark.label(), mark.colour());
            (mark.kind() == Kind.TEAMMATE ? out : objectives).add(entry);
        }
        Vec3 eye = viewer.position();
        objectives.sort((a, b) -> Double.compare(eye.distanceToSqr(a.x(), a.y(), a.z()), eye.distanceToSqr(b.x(), b.y(), b.z())));
        out.addAll(objectives.subList(0, Math.min(MAX_OBJECTIVES, objectives.size())));
        // Not goals, so they don't take a goal's place: the shops for the maps, and what a Search has found.
        LiveSite site = run == null ? null : run.siteOf(viewer);
        if (site != null) out.addAll(site.loot().marks(viewer));
        return out;
    }
}
