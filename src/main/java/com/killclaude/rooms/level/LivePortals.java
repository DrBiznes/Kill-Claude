package com.killclaude.rooms.level;

import com.killclaude.layout.Wings;
import com.killclaude.run.Run;
import com.killclaude.run.together.Gather;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The ways between the levels of a run: portals, gates on offer, and the doors of branches that stand on the map. Server thread only.
 */
final class LivePortals {
    private final LiveSite live;
    private final Site site;
    private final Run run;
    /** Gates on offer this run, by slot. */
    private final Set<String> openGates = new HashSet<>();
    private final Map<UUID, Integer> inPortal = new HashMap<>();
    /** Just arrived by portal: no portal takes them until they have stepped off every pad. */
    private final Set<UUID> arrived = new HashSet<>();
    private final Map<String, AABB> gates = new HashMap<>();

    LivePortals(LiveSite live) {
        this.live = live;
        this.site = live.site;
        this.run = live.run;
    }

    void openGate(String slot) {
        openGates.add(slot);
    }

    boolean gateOpen(String slot) {
        return openGates.contains(slot);
    }

    void arrived(ServerPlayer player) {
        arrived.add(player.getUUID());
        inPortal.remove(player.getUUID());
    }

    void tick(List<ServerPlayer> here) {
        tickPortals(here);
        tickBuildings();
    }

    private void tickPortals(List<ServerPlayer> here) {
        Set<UUID> onAny = new HashSet<>();
        for (Site.Portal portal : site.portals) {
            // A gate that is not on offer this run is scenery.
            if (portal.to().startsWith("wing:") && (!openGates.contains(portal.to().substring(5)) || run.outcome() != null)) continue;
            AABB box = site.world(portal.volume());
            List<ServerPlayer> inside = here.stream().filter(p -> box.contains(p.position().add(0, 0.1, 0))).toList();
            inside.forEach(p -> onAny.add(p.getUUID()));
            boolean stays = live.fighting() && !portal.to().startsWith("wing:");
            if (stays) inside.stream().filter(p -> !p.isSpectator() && !arrived.contains(p.getUUID())).forEach(live::tellShut);
            if (portal.party()) {
                String place = "door/" + site.id + "/" + portal.id();
                if (stays) {
                    run.countdowns().forget(place);
                    continue;
                }
                Component where = portal.to().startsWith("wing:") ? Wings.get(run.wingAt(portal.to().substring(5))).title() : Component.translatable("killclaude.together.main");
                ServerPlayer leader = run.countdowns().tick(place, Gather.Kind.DOOR,
                        p -> run.siteOf(p) == live && !arrived.contains(p.getUUID()) && box.contains(p.position().add(0, 0.1, 0)), where, true);
                if (leader == null) continue;
                inPortal.clear();
                // Ghosts come along.
                run.travel(live, portal.to(), run.party());
                return;
            }
            List<ServerPlayer> waiting = inside.stream().filter(p -> !arrived.contains(p.getUUID())).toList();
            if (waiting.isEmpty() || stays) continue;
            for (ServerPlayer player : waiting) {
                if (inPortal.merge(player.getUUID(), 1, Integer::sum) < 10) continue;
                inPortal.remove(player.getUUID());
                run.travel(live, portal.to(), List.of(player));
            }
        }
        arrived.removeIf(id -> !onAny.contains(id));
        inPortal.keySet().removeIf(id -> !onAny.contains(id));
    }

    /**
     * The door of a branch that stands here: in together, and out together once the host stands at it from inside or has walked out.
     * Whoever leans on the shut door stands at it too, on either side: the box before it is only where one waits.
     */
    private void tickBuildings() {
        for (Site.Building building : site.buildings.values()) {
            String id = building.id(), in = "door/" + id + "/in", out = "door/" + id + "/out";
            // Once the layer is won nothing leads into a branch any more: the next layer may need its ground.
            if (!openGates.contains(id) || run.isDone(id) || run.outcome() != null && run.building() == null) continue;
            AABB door = site.world(building.door()), gate = gates.computeIfAbsent(id, this::gate);
            Predicate<Vec3> inside = feet -> building.inside().stream().anyMatch(box -> site.world(box).contains(feet));
            Predicate<ServerPlayer> atDoor = p -> run.siteOf(p) == live && (door.contains(feet(p)) || gate.contains(feet(p)) && !inside.test(feet(p)));
            if (run.building() == null) {
                if (run.countdowns().tick(in, Gather.Kind.DOOR, atDoor, Wings.get(id).title(), true) != null) {
                    run.enterBuilding(id);
                    return;
                }
                continue;
            }
            if (!id.equals(run.building())) continue;
            // Whoever fell out of it goes back in alone, and at once.
            for (ServerPlayer player : live.playersHere()) {
                if (!player.isSpectator() && atDoor.test(player)) run.arrive(live, "in_" + id, List.of(player));
            }
            Predicate<ServerPlayer> left = p -> run.siteOf(p) == live && (!inside.test(feet(p)) || gate.contains(feet(p)) && !door.contains(feet(p)));
            if (live.fightingIn(building.inside())) {
                run.countdowns().forget(out);
                live.playersHere().stream().filter(p -> !p.isSpectator() && left.test(p)).forEach(live::tellShut);
                continue;
            }
            if (run.countdowns().tick(out, Gather.Kind.DOOR, left, Component.translatable("killclaude.together.main"), true) != null) {
                run.leaveBuilding();
                return;
            }
        }
    }

    private static Vec3 feet(ServerPlayer player) {
        return player.position().add(0, 0.1, 0);
    }

    private AABB gate(String id) {
        return site.world(leaning(site, id));
    }

    /** Where somebody stands who leans on a building's shut door, from either side, in the level's own coordinates. Nowhere if it has none. */
    static AABB leaning(Site site, String id) {
        Site.Door door = site.doors.get("gate_" + id);
        if (door == null) return new AABB(0, 0, 0, 0, 0, 0);
        AABB box = new AABB(door.cells().getFirst());
        for (BlockPos cell : door.cells()) box = box.minmax(new AABB(cell));
        return box.inflate(0.8, 0, 0.8);
    }
}
