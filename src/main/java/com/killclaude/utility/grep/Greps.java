package com.killclaude.utility.grep;

import com.killclaude.enemy.KcEnemy;
import com.killclaude.net.KcNetwork;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.chest.Chests;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Who has a Grep running, and what it finds (docs/UTILITIES.md). Only its owner is told. Nothing is saved. Server thread only. */
public final class Greps {
    private Greps() {}

    public static final int TICKS = 300;
    private static final int LOOK = 10;
    static final double ENEMIES = 64, PLACES = 96;

    private static final Map<UUID, Integer> ENDS = new HashMap<>();

    public static boolean active(ServerPlayer player) {
        Integer end = ENDS.get(player.getUUID());
        return end != null && player.server.getTickCount() < end;
    }

    /** Everything it would show this player now: enemies, the chests they have not opened, and the layer's secrets. */
    public static List<GrepPayload.Mark> find(ServerPlayer player) {
        List<GrepPayload.Mark> out = new ArrayList<>();
        for (LivingEntity enemy : player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(ENEMIES),
                e -> e instanceof KcEnemy && e.isAlive())) {
            out.add(new GrepPayload.Mark(GrepPayload.ENEMY, enemy.getId(), enemy.getX(), enemy.getY(), enemy.getZ()));
        }
        for (Chests.Unopened chest : Chests.unopened(player)) {
            add(out, player, chest.hidden() ? GrepPayload.HIDDEN_CHEST : GrepPayload.CHEST, chest.at());
        }
        Run run = RunManager.current();
        LiveSite live = run == null ? null : run.siteOf(player);
        if (live != null && live.site != null) {
            for (Site.Secret secret : live.site.secrets) {
                add(out, player, GrepPayload.SECRET, SableBridge.toWorld(player.level(), Vec3.atCenterOf(live.site.world(secret.pos()))));
            }
        }
        return out;
    }

    private static void add(List<GrepPayload.Mark> out, ServerPlayer player, int kind, Vec3 at) {
        if (at.distanceToSqr(player.position()) <= PLACES * PLACES) out.add(new GrepPayload.Mark(kind, -1, at.x, at.y, at.z));
    }

    static void start(ServerPlayer player, List<GrepPayload.Mark> found) {
        ENDS.put(player.getUUID(), player.server.getTickCount() + TICKS);
        send(player, true, TICKS, found);
    }

    static void end(ServerPlayer player) {
        if (ENDS.remove(player.getUUID()) != null) send(player, false, 0, List.of());
    }

    private static void send(ServerPlayer player, boolean pulse, int left, List<GrepPayload.Mark> marks) {
        KcNetwork.sendToPlayer(player, new GrepPayload(pulse, left, player.getX(), player.getY() + 1, player.getZ(), marks));
    }

    static void init(IEventBus gameBus) {
        gameBus.addListener((PlayerTickEvent.Post event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            Integer end = ENDS.get(player.getUUID());
            if (end == null) return;
            int left = end - player.server.getTickCount();
            if (left <= 0 || !player.isAlive()) end(player);
            else if (player.server.getTickCount() % LOOK == 0) send(player, false, left, find(player));
        });
        gameBus.addListener((LivingDeathEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) end(player);
        });
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> ENDS.remove(event.getEntity().getUUID()));
        gameBus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) end(player);
        });
        gameBus.addListener((ServerStoppedEvent event) -> ENDS.clear());
    }
}
