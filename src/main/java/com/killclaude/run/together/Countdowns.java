package com.killclaude.run.together;

import com.killclaude.run.together.Gather.Member;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

/** The {@link Gather}s of one run, and what the players see of them: a big number for everyone, wherever they are. Server thread only. */
public final class Countdowns {
    /** Where a player looked last, and since when that hasn't changed. Walking a minute without ever turning is not something people do. */
    private record Look(float yaw, float pitch, int since) {}

    private final Map<String, Gather> gathers = new HashMap<>();
    private final Map<UUID, Look> looks = new HashMap<>();
    private List<ServerPlayer> party = List.of();
    private int ticks;

    /** Once a tick, before any place is asked. @param party everyone connected, ghosts too */
    public void begin(List<ServerPlayer> party) {
        this.party = party;
        ticks++;
        for (ServerPlayer player : party) {
            Look last = looks.get(player.getUUID());
            if (last == null || last.yaw() != player.getYRot() || last.pitch() != player.getXRot()) {
                looks.put(player.getUUID(), new Look(player.getYRot(), player.getXRot(), ticks));
            }
        }
    }

    private boolean idle(ServerPlayer player) {
        Look look = looks.get(player.getUUID());
        return look != null && ticks - look.since() > Gather.IDLE_TICKS && Util.getMillis() - player.getLastActionTime() > Gather.IDLE_TICKS * 50L;
    }

    /** The owner of the world; on a dedicated server, whoever joined the run first. */
    public @Nullable ServerPlayer host() {
        for (ServerPlayer player : party) if (player.server.isSingleplayerOwner(player.getGameProfile())) return player;
        return party.isEmpty() ? null : party.get(0);
    }

    /**
     * One tick of one place.
     *
     * @param here  who stands in it
     * @param where what it leads to, as a player reads it
     * @param hint  whether friends who are here without the host are told whom they wait for
     * @return who led, once it is time for everybody to go; otherwise null
     */
    public @Nullable ServerPlayer tick(String place, Gather.Kind kind, Predicate<ServerPlayer> here, Component where, boolean hint) {
        ServerPlayer host = host();
        if (host == null) return null;
        List<Member> members = new ArrayList<>();
        for (ServerPlayer player : party) members.add(new Member(player.getUUID(), here.test(player), !player.isSpectator(), idle(player)));
        Gather gather = gathers.computeIfAbsent(place, p -> new Gather(kind));
        int before = gather.seconds();
        Gather.State state = gather.tick(members, host.getUUID());
        switch (state) {
            case COUNTING -> {
                if (party.size() > 1 && gather.seconds() != before) show(gather, here, where);
            }
            case CALLED_OFF -> {
                if (party.size() > 1) calledOff(where);
            }
            case NEEDS_LEADER -> {
                if (hint && ticks % 20 == 0) askFor(host, here, where);
            }
            case GO -> {
                clear();
                return find(gather.leader());
            }
            case EMPTY -> {}
        }
        return null;
    }

    private @Nullable ServerPlayer find(@Nullable UUID id) {
        for (ServerPlayer player : party) if (player.getUUID().equals(id)) return player;
        return null;
    }

    private void show(Gather gather, Predicate<ServerPlayer> here, Component where) {
        for (ServerPlayer player : party) {
            String how = player.getUUID().equals(gather.leader()) ? "lead" : here.test(player) ? "here" : "away";
            player.connection.send(new ClientboundSetTitlesAnimationPacket(0, 26, 4));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("killclaude.together." + how, where)));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(String.valueOf(gather.seconds())).withStyle(ChatFormatting.GOLD)));
            player.displayClientMessage(Component.translatable("killclaude.together.count", gather.here(), gather.awaited()), true);
            player.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.8f, gather.seconds() <= 3 ? 1.4f : 1f);
        }
    }

    private void calledOff(Component where) {
        for (ServerPlayer player : party) {
            player.connection.send(new ClientboundClearTitlesPacket(true));
            player.displayClientMessage(Component.translatable("killclaude.together.off", where), true);
        }
    }

    private void askFor(ServerPlayer host, Predicate<ServerPlayer> here, Component where) {
        for (ServerPlayer player : party) {
            if (here.test(player) && !player.isSpectator()) player.displayClientMessage(Component.translatable("killclaude.together.ask", host.getDisplayName()), true);
        }
        host.displayClientMessage(Component.translatable("killclaude.together.asked", where), true);
    }

    /** Stops counting at this place, without a word. */
    public void forget(String place) {
        Gather gather = gathers.remove(place);
        if (gather != null && gather.seconds() > 0 && party.size() > 1) party.forEach(p -> p.connection.send(new ClientboundClearTitlesPacket(true)));
    }

    /** The party has gone somewhere: everything starts over. */
    public void clear() {
        gathers.clear();
    }
}
