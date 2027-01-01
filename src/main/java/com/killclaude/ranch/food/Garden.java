package com.killclaude.ranch.food;

import com.killclaude.KcIds;
import com.killclaude.meta.Profiles;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchGarden;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Growing and picking, on the server (docs/RANCH.md §3). The beds are the same for everybody and what is ripe on them is each player's own, so
 * their own game draws it ({@code client/GardenArt}).
 */
public final class Garden {
    private Garden() {}

    /** How far from a bed one can still pick it. More than a hand reaches, because a bed is wide and one stands beside it. */
    private static final double REACH = 5;

    /** C2S: a click on that bed, or a fish that bit. */
    public record Pick(Ingredient what) implements CustomPacketPayload {
        public static final Type<Pick> TYPE = new Type<>(KcIds.id("ranch_pick"));
        public static final StreamCodec<FriendlyByteBuf, Pick> CODEC = StreamCodec.ofMember((payload, buf) -> buf.writeEnum(payload.what), buf -> new Pick(buf.readEnum(Ingredient.class)));

        @Override
        public Type<Pick> type() {
            return TYPE;
        }
    }

    static void init() {
        RunEvents.listen((run, event) -> {
            if (!run.counts()) return;
            if (event instanceof RunEvent.WoolTaken wool && !run.stage()) finished(everyone(run), run.id(), run.world().id() + "." + wool.branch());
            // Whoever leaves a run comes back to it, and the next layer is the same run.
            if (event instanceof RunEvent.Over over && over.outcome() != Run.Outcome.LEFT && over.outcome() != Run.Outcome.NEXT) {
                over(run.party().stream().findFirst().map(ServerPlayer::getServer).orElse(null), everyone(run), run.id());
            }
        });
    }

    private static Set<UUID> everyone(Run run) {
        Set<UUID> all = new LinkedHashSet<>(run.away());
        run.party().forEach(player -> all.add(player.getUUID()));
        return all;
    }

    /** Noted with each player, so whoever comes later has only what was done since. Also for the playground and tests. */
    public static void finished(Set<UUID> players, UUID run, String branch) {
        for (UUID id : players) Profiles.change(id, Pantry.PART, pantry -> pantry.finished(run, branch));
    }

    /** That run is over for good. Also for the playground and tests. @param server to tell those who are here, or null to say nothing */
    public static void over(@Nullable MinecraftServer server, Set<UUID> players, UUID run) {
        for (UUID id : players) {
            ServerPlayer here = server == null ? null : server.getPlayerList().getPlayer(id);
            Pantry was = here == null ? null : Profiles.get(here, Pantry.PART);
            Profiles.change(id, Pantry.PART, pantry -> pantry.over(run));
            if (here != null) said(here, was, Profiles.get(here, Pantry.PART));
        }
    }

    /** "Ripe in your garden: Wheat, Apples". */
    static void said(ServerPlayer player, Pantry was, Pantry now) {
        MutableComponent news = Component.empty();
        boolean any = false;
        for (Ingredient one : Ingredient.values()) {
            if (now.ripe(one) <= was.ripe(one)) continue;
            if (any) news.append(", ");
            news.append(one.title());
            any = true;
        }
        if (any) player.sendSystemMessage(Component.translatable("killclaude.ranch.garden.grown", news).withStyle(ChatFormatting.GOLD));
    }

    /** What the client sends, also for the robot. @return whether something was picked */
    public static boolean picked(ServerPlayer player, Ingredient what) {
        if (!player.isAlive() || player.isSpectator() || !Ranch.at(player) || !Profiles.ready(player)) return false;
        return near(player, what) && pick(player, what);
    }

    /** On both sides: whether that bed is within reach. */
    public static boolean near(Player player, Ingredient what) {
        return RanchGarden.bed(what).move(HubLayout.LAND.world(Vec3.ZERO)).distanceToSqr(player.getEyePosition()) < REACH * REACH;
    }

    /** The picking itself, wherever the player stands: for tests. */
    public static boolean pick(ServerPlayer player, Ingredient what) {
        int n = Profiles.get(player, Pantry.PART).ripe(what);
        if (n == 0) return false;
        Profiles.change(player, Pantry.PART, pantry -> pantry.pick(what));
        RanchBook.learned(player, RanchBook.Step.HARVEST);
        player.displayClientMessage(Component.translatable("killclaude.ranch.garden.picked", n, what.title()), true);
        effect(player, what);
        return true;
    }

    /** Everybody sees and hears it. The plants themselves are gone in the picker's own game alone. */
    private static void effect(ServerPlayer player, Ingredient what) {
        Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(1.6)).add(0, -0.3, 0);
        player.serverLevel().sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(what.icon())), at.x, at.y, at.z, 14, 0.3, 0.2, 0.3, 0.08);
        player.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 6, 0.4, 0.3, 0.4, 0);
        player.level().playSound(null, player.blockPosition(), what == Ingredient.FISH ? SoundEvents.FISHING_BOBBER_SPLASH : what == Ingredient.APPLE ? SoundEvents.CAVE_VINES_PICK_BERRIES : SoundEvents.CROP_BREAK, SoundSource.PLAYERS, 0.8f, 1.1f);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5f, 1.4f);
    }
}
