package com.killclaude.subagent;

import com.killclaude.layout.Wings;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.RanchPayload;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.Temperature;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The server's side of the ranch (docs/SUBAGENTS.md §6): which one comes along, and the pots of paint. Those at home are each
 * player's own and only in their own game ({@code client/RanchLife}).
 */
public final class Ranch {
    private Ranch() {}

    /** As many skins as there are pots, in the pots' order. */
    public static final List<SubagentSkin> PAINTS = List.of(SubagentSkin.GOLD, SubagentSkin.WOOL, SubagentSkin.MAGMA);
    /** The hand reaches less far than this. */
    private static final double REACH = 8;

    /** Came in, and their profile has not arrived yet. */
    private static final Set<UUID> NEW = new HashSet<>();

    static void init(IEventBus bus) {
        KcNetwork.onRanch = Ranch::clicked;
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> NEW.add(event.getEntity().getUUID()));
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> NEW.remove(event.getEntity().getUUID()));
        bus.addListener((ServerStoppedEvent event) -> NEW.clear());
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        bus.addListener(EventPriority.HIGH, Ranch::onUseBlock);
        RunEvents.listen((run, event) -> {
            if (event instanceof RunEvent.Over over && over.outcome() == Run.Outcome.WON && run.counts()) won(run);
        });
    }

    /** On both sides: whether this place is the ranch. */
    public static boolean at(Level level, Vec3 pos) {
        if (HubLayout.of(level) != HubLayout.LAND) return false;
        Vec3 middle = HubLayout.LAND.world(HubRanch.MIDDLE);
        return HubRanch.on(pos.x - middle.x + HubRanch.MIDDLE.x, pos.z - middle.z + HubRanch.MIDDLE.z) && Math.abs(pos.y - middle.y) < 12;
    }

    public static boolean at(Entity entity) {
        return at(entity.level(), entity.position());
    }

    private static void tick(MinecraftServer server) {
        if (!NEW.isEmpty()) NEW.removeIf(id -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || !Profiles.ready(player)) return player == null;
            back(player);
            return true;
        });
        if (server.getTickCount() % 100 == 0) server.getPlayerList().getPlayers().forEach(Ranch::wool);
    }

    /** The one this player had along last time, and still has if only the connection was lost. */
    public static void back(ServerPlayer player) {
        Herd herd = Profiles.get(player, Herd.PART);
        Herd.One one = herd.get(herd.with());
        if (one != null && one.isA() != null && Subagents.of(player) == null) Subagents.call(player, one.isA(), one.look());
    }

    // ---- Paint ----------------------------------------------------------------------------------------

    private static void won(Run run) {
        Set<UUID> all = new LinkedHashSet<>(run.away());
        run.party().forEach(player -> all.add(player.getUUID()));
        for (UUID player : all) {
            Herd.givePaint(player, SubagentSkin.GOLD);
            if (run.temperature() == Temperature.HOT) Herd.givePaint(player, SubagentSkin.MAGMA);
        }
    }

    /** Every branch in the game, finished at some time. More branches later take nothing away. */
    private static void wool(ServerPlayer player) {
        if (!Profiles.ready(player) || Profiles.get(player, Herd.PART).hasPaint(SubagentSkin.WOOL)) return;
        Branches done = Profiles.get(player, Branches.PART);
        if (Wings.all().stream().allMatch(wing -> done.has(wing.id()))) Herd.givePaint(player.getUUID(), SubagentSkin.WOOL);
    }

    /** On both sides: which of the {@link #PAINTS} stands there, or -1. */
    public static int potAt(Level level, BlockPos at) {
        if (HubLayout.of(level) != HubLayout.LAND) return -1;
        for (int i = 0; i < PAINTS.size(); i++) if (at.equals(HubLayout.LAND.world(HubRanch.POTS.get(i)))) return i;
        return -1;
    }

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        int pot = potAt(event.getLevel(), event.getPos());
        if (pot < 0) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) paint(player, PAINTS.get(pot));
    }

    /** The one that is with the player goes in, or comes out clean. */
    public static void paint(ServerPlayer player, SubagentSkin paint) {
        Herd herd = Profiles.get(player, Herd.PART);
        Herd.One one = herd.get(herd.with());
        if (!herd.hasPaint(paint)) {
            tell(player, Component.translatable("killclaude.ranch.paint.none." + paint.id()));
        } else if (one == null || one.isA() == null) {
            tell(player, Component.translatable("killclaude.ranch.paint.nobody"));
        } else {
            boolean off = one.paint().equals(paint.id());
            Herd.paint(player, one.key(), off ? null : paint);
            Subagents.paint(player, Profiles.get(player, Herd.PART).get(one.key()).look());
            tell(player, Component.translatable(off ? "killclaude.ranch.paint.off" : "killclaude.ranch.paint.on", one.isA().title(), paint.title()));
            player.level().playSound(null, player.blockPosition(), off ? SoundEvents.GENERIC_SPLASH : SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 0.6f, 1.3f);
        }
    }

    // ---- Taking one along ---------------------------------------------------------------------------------

    private static void clicked(RanchPayload payload, ServerPlayer player) {
        if (!at(player) || !player.isAlive()) return;
        if (payload.key().isEmpty()) {
            home(player);
            return;
        }
        Herd.One one = Profiles.get(player, Herd.PART).get(payload.key());
        if (one == null || one.isA() == null) return;
        if (one.wrapped()) {
            unpack(player, one, payload.at());
            return;
        }
        Herd.take(player, one.key());
        // Where it stood, if that is a place it can stand on.
        Vec3 from = payload.at();
        boolean near = at(player.level(), from) && from.closerThan(player.position(), REACH) && player.level().noCollision(SubagentModule.SUBAGENT.get().getDimensions().makeBoundingBox(from.add(0, 0.05, 0)));
        Subagents.call(player, one.isA(), one.look(), near ? from : null);
    }

    /** A new one opens its bundle, and only now anybody sees what it is. A super rare one is news for everybody. */
    private static void unpack(ServerPlayer player, Herd.One one, Vec3 at) {
        Herd.unwrap(player, one.key());
        boolean rare = one.isA().rare();
        Component name = Component.translatable("killclaude.ranch.name", one.isA().title(), one.look().title()).withStyle(rare ? ChatFormatting.GOLD : ChatFormatting.WHITE);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 15));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("killclaude.subagent." + one.kind() + ".does")));
        player.connection.send(new ClientboundSetTitleTextPacket(name));
        if (rare) player.server.getPlayerList().broadcastSystemMessage(Component.translatable("killclaude.ranch.rare", player.getDisplayName(), name), false);
        Vec3 burst = at.closerThan(player.position(), REACH) ? at : player.position();
        player.serverLevel().sendParticles(rare ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.FIREWORK, burst.x, burst.y + 0.6, burst.z, 40, 0.2, 0.3, 0.2, rare ? 0.35 : 0.12);
        player.level().playSound(null, BlockPos.containing(burst), rare ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.2f);
    }

    /** The one with this player stays at the ranch. */
    public static void home(ServerPlayer player) {
        Subagents.Pet pet = Subagents.of(player);
        if (pet != null) Subagents.say(player, pet, "home");
        Herd.take(player, "");
        Subagents.sendHome(player);
    }

    private static void tell(ServerPlayer player, Component text) {
        player.displayClientMessage(text, true);
    }
}
