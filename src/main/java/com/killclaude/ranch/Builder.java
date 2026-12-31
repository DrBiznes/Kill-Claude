package com.killclaude.ranch;

import com.killclaude.KcIds;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Building and upgrading, on the server. The screen's word counts for nothing: what a player has and may do is looked up here. */
public final class Builder {
    private Builder() {}

    /**
     * C2S: that button on the book's Ranch page.
     *
     * @param level the one it said, so that two clicks in a row can't buy two
     */
    public record Buy(String building, int level) implements CustomPacketPayload {
        public static final Type<Buy> TYPE = new Type<>(KcIds.id("ranch_buy"));
        public static final StreamCodec<FriendlyByteBuf, Buy> CODEC = StreamCodec.ofMember((payload, buf) -> {
            buf.writeUtf(payload.building, 64);
            buf.writeVarInt(payload.level);
        }, buf -> new Buy(buf.readUtf(64), buf.readVarInt()));

        @Override
        public Type<Buy> type() {
            return TYPE;
        }
    }

    /** What the screen sends, also for the robot. */
    public static void clicked(ServerPlayer player, Buy payload) {
        Building building = Building.byId(payload.building());
        if (building == null || !building.open() || !player.isAlive() || !Ranch.at(player) || !buy(player, building, payload.level())) return;
        RanchBook.learned(player, RanchBook.Step.BUILD);
        player.displayClientMessage(Component.translatable(payload.level() == 1 ? "killclaude.ranch.built" : "killclaude.ranch.built.more", building.title(), payload.level()), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_WORK_TOOLSMITH, SoundSource.PLAYERS, 0.8f, 0.9f);
    }

    /**
     * The purchase itself, wherever the player stands and whether or not it is {@link Building#open}: for tests.
     *
     * @return whether they have that level now and hadn't before
     */
    public static boolean buy(ServerPlayer player, Building building, int level) {
        if (!Profiles.ready(player)) return false;
        int bosses = Built.bosses(Profiles.get(player, Worlds.PART)), had = Profiles.get(player, Built.PART).level(building);
        Profiles.change(player, Built.PART, built -> built.buy(building, level, bosses));
        return Profiles.get(player, Built.PART).level(building) > had;
    }
}
