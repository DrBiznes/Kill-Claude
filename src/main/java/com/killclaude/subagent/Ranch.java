package com.killclaude.subagent;

import com.killclaude.layout.Wings;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.RanchPayload;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.world.hub.PracticeDummy;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.RunManager;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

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
        KcNetwork.onName = (payload, player) -> {
            Herd.One one = along(player);
            if (one != null) name(player, one, payload.name());
        };
        RanchBook.init();
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> NEW.add(event.getEntity().getUUID()));
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> NEW.remove(event.getEntity().getUUID()));
        bus.addListener((ServerStoppedEvent event) -> NEW.clear());
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        bus.addListener(EventPriority.HIGH, Ranch::onUseBlock);
        Carving.init();
        RunEvents.listen((run, event) -> {
            if (!(event instanceof RunEvent.Over over) || !run.counts()) return;
            if (over.outcome() == Run.Outcome.WON) won(run);
            // Whoever leaves a run comes back to it, and it isn't over.
            if (over.outcome() != Run.Outcome.LEFT) {
                errands(run);
                for (UUID player : everyone(run)) Herd.ran(player, over.outcome() == Run.Outcome.WON);
            }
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

    /** How near the rancher's desk, which he stands beside, his lesson shows. */
    private static final double LESSON_REACH = 6;

    /** On both sides: whether this one stands by the rancher. */
    public static boolean byRancher(Entity entity) {
        return at(entity) && entity.position().distanceTo(Vec3.atBottomCenterOf(HubLayout.LAND.world(HubRanch.BOOK))) < LESSON_REACH;
    }

    /** How near the training dummy F calls the ability instead of doing nothing. */
    private static final double DUMMY_REACH = 20;

    /** The training dummy on the meadow if this player is near it, else null. */
    public static @Nullable PracticeDummy dummy(ServerPlayer player) {
        Vec3 at = HubLayout.LAND.world(HubRanch.DUMMY);
        if (player.position().distanceTo(at) > DUMMY_REACH) return null;
        return player.serverLevel().getEntitiesOfClass(PracticeDummy.class, AABB.ofSize(at, 3, 3, 3)).stream().findFirst().orElse(null);
    }

    /** Everybody starts a run with a key (docs/SUBAGENTS.md §4): whoever owns nobody is handed a Fork in clay. */
    private static void handOut(Run run) {
        for (ServerPlayer player : run.party()) {
            if (!Profiles.ready(player) || player.isSpectator() || !Profiles.get(player, Herd.PART).all().isEmpty()) continue;
            Herd.give(player.getUUID(), SubagentKind.FORK, SubagentSkin.CLAY);
            Herd.take(player, new Herd.One(SubagentKind.FORK, SubagentSkin.CLAY).key());
            back(player);
            player.sendSystemMessage(Component.translatable("killclaude.lost.handout", Component.keybind("key.swapOffhand")).withStyle(ChatFormatting.GOLD));
        }
    }

    private static void tick(MinecraftServer server) {
        Run run = RunManager.current();
        // Not again once somebody owns one, so this can look every second.
        if (run != null && run.counts() && server.getTickCount() % 20 == 0) handOut(run);
        if (!NEW.isEmpty()) NEW.removeIf(id -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || !Profiles.ready(player)) return player == null;
            back(player);
            return true;
        });
        if (server.getTickCount() % 100 == 0) server.getPlayerList().getPlayers().forEach(Ranch::wool);
        RanchBook.tick(server);
    }

    /** The one this player had along last time, and still has if only the connection was lost. */
    public static void back(ServerPlayer player) {
        Herd herd = Profiles.get(player, Herd.PART);
        Herd.One one = herd.get(herd.with());
        if (one != null && one.isA() != null && Subagents.of(player) == null) {
            Subagents.call(player, one.isA(), one.look(), one.outfit(), null);
            Subagents.trick(player, one.trick());
        }
    }

    // ---- Paint ----------------------------------------------------------------------------------------

    private static Set<UUID> everyone(Run run) {
        Set<UUID> all = new LinkedHashSet<>(run.away());
        run.party().forEach(player -> all.add(player.getUUID()));
        return all;
    }

    private static void won(Run run) {
        for (UUID player : everyone(run)) {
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
        Clothes piece = clothesAt(event.getLevel(), event.getPos());
        boolean tag = tagAt(event.getLevel(), event.getPos()), book = bookAt(event.getLevel(), event.getPos()), bench = benchAt(event.getLevel(), event.getPos());
        Errand errand = errandAt(event.getLevel(), event.getPos());
        if (pot < 0 && piece == null && !tag && !book && !bench && errand == null) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (book) RanchBook.open(player);
        else if (bench) RanchBook.open(player, true);
        else if (errand != null) sendAll(player, errand);
        else if (pot >= 0) paint(player, PAINTS.get(pot));
        else if (piece != null) dress(player, piece);
        else if (along(player) == null) tell(player, Component.translatable("killclaude.ranch.tag.nobody"));
    }

    /** The one that is with the player goes in, or comes out clean. */
    public static void paint(ServerPlayer player, SubagentSkin paint) {
        paint(player, along(player), paint);
    }

    /** @param one any of theirs, from the book; null if the pot was clicked with nobody along */
    static void paint(ServerPlayer player, Herd.@Nullable One one, SubagentSkin paint) {
        Herd herd = Profiles.get(player, Herd.PART);
        if (!herd.hasPaint(paint)) {
            tell(player, Component.translatable("killclaude.ranch.paint.none." + paint.id()));
        } else if (one == null) {
            tell(player, Component.translatable("killclaude.ranch.paint.nobody"));
        } else {
            boolean off = one.paint().equals(paint.id());
            Herd.paint(player, one.key(), off ? null : paint);
            if (one.key().equals(herd.with())) Subagents.paint(player, Profiles.get(player, Herd.PART).get(one.key()).look());
            tell(player, Component.translatable(off ? "killclaude.ranch.paint.off" : "killclaude.ranch.paint.on", one.isA().title(), paint.title()));
            player.level().playSound(null, player.blockPosition(), off ? SoundEvents.GENERIC_SPLASH : SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 0.6f, 1.3f);
        }
    }

    // ---- Clothes and name tags ------------------------------------------------------------------------------

    /** On both sides: which piece lies or hangs there. The wall behind a hat belongs to it. */
    public static @Nullable Clothes clothesAt(Level level, BlockPos at) {
        if (HubLayout.of(level) != HubLayout.LAND) return null;
        for (int i = 0; i < HubRanch.HATS.size(); i++) {
            BlockPos hat = HubLayout.LAND.world(HubRanch.HATS.get(i));
            if (at.equals(hat) || at.equals(hat.above().north())) return Clothes.all(true)[i];
            if (at.equals(hat.above(2).north())) return Clothes.all(false)[i];
        }
        return null;
    }

    /** On both sides: whether name tags are written there. */
    public static boolean tagAt(Level level, BlockPos at) {
        return HubLayout.of(level) == HubLayout.LAND && at.equals(HubLayout.LAND.world(HubRanch.TAG));
    }

    /** On both sides: the errand whose column of the board that is, or null. */
    public static @Nullable Errand errandAt(Level level, BlockPos at) {
        if (HubLayout.of(level) != HubLayout.LAND) return null;
        int column = HubRanch.errandAt(at.subtract(HubLayout.LAND.world(BlockPos.ZERO)));
        return column < 0 || column >= Errand.values().length ? null : Errand.values()[column];
    }

    /** A click on the board: everybody goes there from now on, or chooses again if that is where all of them go already. */
    static void sendAll(ServerPlayer player, Errand errand) {
        if (!Profiles.ready(player)) return;
        Herd herd = Profiles.get(player, Herd.PART);
        if (herd.all().stream().noneMatch(one -> one.isA() != null && !one.wrapped())) {
            tell(player, Component.translatable("killclaude.ranch.board.nobody"));
            return;
        }
        boolean off = Herd.planAll(player, errand);
        tell(player, off ? Component.translatable("killclaude.ranch.board.off") : Component.translatable(herd.things().open(errand) ? "killclaude.ranch.board.sent" : "killclaude.ranch.board.sent.done", Component.translatable("killclaude.errand." + errand.id())));
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, off ? 0.8f : 1.2f);
    }

    /** On both sides: whether the rancher's book lies there. */
    public static boolean bookAt(Level level, BlockPos at) {
        return HubLayout.of(level) == HubLayout.LAND && at.equals(HubLayout.LAND.world(HubRanch.BOOK));
    }

    /** On both sides: whether the tailor's bench stands there. */
    public static boolean benchAt(Level level, BlockPos at) {
        return HubLayout.of(level) == HubLayout.LAND && at.equals(HubLayout.LAND.world(HubRanch.BENCH));
    }

    /** The one of their own that is with the player. */
    private static @Nullable Herd.One along(ServerPlayer player) {
        Herd herd = Profiles.get(player, Herd.PART);
        Herd.One one = herd.get(herd.with());
        return one == null || one.isA() == null ? null : one;
    }

    /** The one that is with the player puts it on, or takes it off again. */
    public static void dress(ServerPlayer player, Clothes piece) {
        dress(player, along(player), piece);
    }

    /** @param one any of theirs, from the book; null if the wardrobe was clicked with nobody along */
    static void dress(ServerPlayer player, Herd.@Nullable One one, Clothes piece) {
        Herd herd = Profiles.get(player, Herd.PART);
        if (!owns(player, piece)) {
            tell(player, Component.translatable(piece.hat() ? "killclaude.ranch.clothes.none.hat" : "killclaude.ranch.clothes.none.scarf"));
        } else if (one == null) {
            tell(player, Component.translatable("killclaude.ranch.clothes.nobody"));
        } else {
            Herd.dress(player, one.key(), piece);
            Outfit now = Profiles.get(player, Herd.PART).get(one.key()).outfit();
            if (one.key().equals(herd.with())) Subagents.dress(player, now);
            boolean on = switch (piece.slot()) {
                case HAT -> now.hat();
                case SCARF -> now.scarf();
                case BACK -> now.back();
            } == piece;
            tell(player, Component.translatable(on ? "killclaude.ranch.clothes.on" : "killclaude.ranch.clothes.off", called(one), piece.title()));
            player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8f, on ? 1.3f : 0.9f);
        }
    }

    /** A piece from the shop, or one they made. */
    private static boolean owns(ServerPlayer player, Clothes piece) {
        return piece.set() == null ? Profiles.get(player, Herd.PART).things().has(piece) : Profiles.get(player, Gear.PART).has(piece);
    }

    /** Made at the tailor's bench, and put on the one picked, if there is one. */
    static void craft(ServerPlayer player, Herd.@Nullable One one, Clothes piece) {
        if (!Profiles.get(player, Gear.PART).canMake(piece)) return;
        Profiles.change(player, Gear.PART, gear -> gear.make(piece));
        boolean set = piece.set().pieces().stream().allMatch(Profiles.get(player, Gear.PART)::has);
        player.level().playSound(null, player.blockPosition(), set ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.PLAYERS, 0.8f, 1.1f);
        tell(player, set ? Component.translatable("killclaude.gear.whole", piece.set().title()) : Component.translatable("killclaude.gear.made", piece.title()));
        if (one != null && switch (piece.slot()) {
            case HAT -> one.hat();
            case SCARF -> one.scarf();
            case BACK -> one.back();
        } != piece.id()) dress(player, one, piece);
    }

    static void name(ServerPlayer player, Herd.One one, String typed) {
        if (!at(player)) return;
        String name = Outfit.clean(typed);
        Herd.name(player, one.key(), name);
        if (one.key().equals(Profiles.get(player, Herd.PART).with())) Subagents.dress(player, Profiles.get(player, Herd.PART).get(one.key()).outfit());
        if (!name.isEmpty()) RanchBook.learned(player, RanchBook.Step.NAME);
        tell(player, name.isEmpty() ? Component.translatable("killclaude.ranch.tag.off", one.isA().title()) : Component.translatable("killclaude.ranch.tag.on", one.isA().title(), name));
        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.7f, 1.2f);
    }

    private static Component called(Herd.One one) {
        return one.name().isEmpty() ? one.isA().title() : Component.literal(one.name());
    }

    // ---- Errands ----------------------------------------------------------------------------------------------

    /** One of those at home for each finished branch, up to three. */
    private static void errands(Run run) {
        int branches = (int) run.dealt().values().stream().distinct().filter(run::isDone).count();
        if (branches == 0) return;
        for (UUID player : everyone(run)) Herd.errands(player, run.seed() ^ player.getLeastSignificantBits(), branches);
        for (ServerPlayer player : run.party()) {
            int back = Profiles.get(player, Herd.PART).things().news().size();
            if (back > 0) player.sendSystemMessage(Component.translatable(back == 1 ? "killclaude.errand.back.one" : "killclaude.errand.back", back).withStyle(ChatFormatting.GOLD));
        }
    }

    /** It gives you what it brought. */
    private static void handOver(ServerPlayer player, Herd.One one, Things.News news, Vec3 at) {
        Herd.handOver(player, one.key());
        Errand errand = news.from();
        // Which postcard it is goes in the smaller line: the big one has room for four words.
        boolean card = errand == Errand.TRAVELLING;
        title(player, (card ? Component.translatable("killclaude.errand.card") : errand.title(news.what()).copy()).withStyle(ChatFormatting.GOLD),
                card ? errand.title(news.what()) : Component.translatable("killclaude.errand." + errand.id() + ".where"));
        Vec3 burst = at.closerThan(player.position(), REACH) ? at : player.position();
        player.serverLevel().sendParticles(ParticleTypes.WAX_ON, burst.x, burst.y + 0.9, burst.z, 14, 0.3, 0.3, 0.3, 0.5);
        player.level().playSound(null, BlockPos.containing(burst), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.6f);
    }

    private static void title(ServerPlayer player, Component title, Component under) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 15));
        player.connection.send(new ClientboundSetSubtitleTextPacket(under));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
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
        Things.News news = Profiles.get(player, Herd.PART).things().from(one.key());
        // One of a later build's errands is kept for that build.
        if (news != null && news.from() != null) {
            handOver(player, one, news, payload.at());
            return;
        }
        take(player, one, payload.at());
    }

    /** This one comes along from now on. @param from where it stood on the meadow, or null if it was picked in the book */
    static void take(ServerPlayer player, Herd.One one, @Nullable Vec3 from) {
        if (one.key().equals(Profiles.get(player, Herd.PART).with()) && Subagents.of(player) != null) return;
        Herd.take(player, one.key());
        // Where it stood, if that is a place it can stand on.
        boolean near = from != null && at(player.level(), from) && from.closerThan(player.position(), REACH)
                && player.level().noCollision(SubagentModule.SUBAGENT.get().getDimensions().makeBoundingBox(from.add(0, 0.05, 0)));
        Subagents.call(player, one.isA(), one.look(), one.outfit(), near ? from : null);
        Subagents.trick(player, one.trick());
        RanchBook.learned(player, RanchBook.Step.TAKE);
    }

    /** A new one opens its bundle, and only now anybody sees its skin and name. A Legendary skin is news for everybody. */
    private static void unpack(ServerPlayer player, Herd.One one, Vec3 at) {
        Herd.unwrap(player, one.key());
        boolean rare = one.found() == SubagentSkin.STARRY;
        Component name = Component.translatable("killclaude.ranch.name", one.isA().title(), one.look().title()).withStyle(rare ? ChatFormatting.GOLD : ChatFormatting.WHITE);
        title(player, name, one.isA().does());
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
