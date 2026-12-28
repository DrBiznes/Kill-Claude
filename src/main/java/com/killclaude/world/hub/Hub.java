package com.killclaude.world.hub;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.layout.Layers;
import com.killclaude.run.RunManager;
import com.killclaude.run.Says;
import com.killclaude.run.Temperature;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.ArenaSession;
import com.killclaude.watch.Watchers;
import com.killclaude.world.Home;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.study.Study;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/**
 * Claude's house (docs/HUB.md): which of its two versions you get, who is standing where, picking a class, and
 * starting a run by asking Claude. Server thread only.
 */
public final class Hub {
    private Hub() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ClaudeEntity>> CLAUDE = ENTITIES.register("claude",
            () -> EntityType.Builder.of(ClaudeEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).fireImmune().noSave()
                    .clientTrackingRange(8).build("killclaude:claude"));

    public static final DeferredHolder<EntityType<?>, EntityType<PracticeDummy>> DUMMY = ENTITIES.register("practice_dummy",
            () -> EntityType.Builder.of(PracticeDummy::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).fireImmune().noSave()
                    .clientTrackingRange(8).build("killclaude:practice_dummy"));

    /** Claude himself, who is a {@code host/HostEntity}. Everybody else who lives here is a {@code people/Resident}. */
    public static final String HOST = "host";

    /** Asking takes three clicks within this long of each other: the offer, "are you sure", and the gate. */
    private static final int PATIENCE = 20 * 30;
    private static final int GATE_OPEN = 20 * 120;

    /** Looks like a sheet with a world on it. Real paper would unlock recipes, with a toast. */
    private static final Item CARD = Items.GLOBE_BANNER_PATTERN;

    private record Asked(int step, int at) {}

    private static final Map<UUID, Asked> ASKED = new HashMap<>();
    /** Looking at one version on purpose, from the playground: whether it is the one after the first win. */
    private static final Map<UUID, Boolean> VISITING = new HashMap<>();
    /** The playground's "first win": moved to the good hub at this tick. */
    private static final Map<UUID, Integer> WINNING = new HashMap<>();
    private static int gateUntil;

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(CLAUDE.get(), Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.32).build());
            event.put(DUMMY.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH, PracticeDummy.HEALTH).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                    .add(Attributes.MOVEMENT_SPEED, 0).build());
        });
        Home.onArrive(Home.Door.HUB, Hub::enter);
        KcNetwork.onTravel = (payload, player) -> travel(player, payload.place());
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        LandWalk.init(bus);
        StorageHall.init(bus);
        HubShows.init(modBus);
        TrainingGround.init(bus);
        Study.init(bus);
        OddPlaces.init(bus);
        bus.addListener(Hub::onDeath);
        bus.addListener(Hub::onUseBlock);
        // The hubs have real biomes, and real biomes come with sheep.
        bus.addListener((MobSpawnEvent.PositionCheck event) -> {
            if (isHub(event.getLevel().getLevel())) event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> forget(event.getEntity().getUUID()));
        bus.addListener((ServerStoppedEvent event) -> {
            ASKED.clear();
            VISITING.clear();
            WINNING.clear();
            gateUntil = 0;
        });
    }

    private static void forget(UUID id) {
        ASKED.remove(id);
        VISITING.remove(id);
        WINNING.remove(id);
    }

    public static boolean isHub(@Nullable Level level) {
        return HubLayout.of(level) != null;
    }

    /** Whether this is a hub as it is after the first win. */
    public static boolean isAfter(Level level) {
        return level.dimension() == KcIds.HOMESTEAD;
    }

    // ---- Arriving -------------------------------------------------------------------------------

    /** Takes a player to the hub this save has earned, building it first if needed. @return true once they are there */
    public static boolean enter(ServerPlayer player) {
        VISITING.remove(player.getUUID());
        return enter(player, Home.claudeSaved(player.server));
    }

    /** One version on purpose, whatever the save says. */
    static boolean visit(ServerPlayer player, boolean after) {
        VISITING.put(player.getUUID(), after);
        return enter(player, after);
    }

    private static boolean enter(ServerPlayer player, boolean after) {
        ServerLevel level = player.server.getLevel(HubLayout.LAND.dimension(after));
        if (level == null || !player.isAlive()) return false;
        // A stash holds what they had outside a run: put it back before going anywhere.
        if (ArenaSession.hasStash(player)) ArenaSession.restore(player);
        Site site = LandWalk.finish(level, after);
        place(player, level, site);
        if (player.level() != level) return false;
        player.setGameMode(GameType.ADVENTURE);
        player.removeAllEffects();
        player.setHealth(player.getMaxHealth());
        ArenaSession.rekit(player, Loadouts.get(player).startingItems());
        // So that the first run does not wait for the map to be worked out.
        Layers.ROUTE.getFirst().forEach(world -> Layers.get(world).maps().forEach(Levels::get));
        return true;
    }

    private static void place(ServerPlayer player, ServerLevel level, Site site) {
        Site.Arrival in = site.arrivals.get("in");
        // Side by side, so a party does not arrive inside one another.
        Vec3 at = site.world(in.pos()).add(level.players().size() % 4 - 1.5, 0, 0);
        player.stopRiding();
        player.teleportTo(level, at.x, at.y, at.z, Set.of(), in.yaw(), 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        player.clearFire();
    }

    /** To one of the places on the map ({@link Site#places}). @return true once they are there */
    public static boolean travel(ServerPlayer player, int index) {
        if (!isHub(player.level()) || !player.isAlive()) return false;
        Site site = Levels.at(player.level().dimension(), player.position());
        if (site == null || index < 0 || index >= site.places.size()) return false;
        Site.Place place = site.places.get(index);
        BlockPos feet = site.standNear(place.way());
        if (feet == null) return false;
        Vec3 at = site.world(Vec3.atBottomCenterOf(feet)), look = site.world(place.pos()).subtract(at);
        float yaw = look.horizontalDistance() < 1 ? player.getYRot() : (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        player.stopRiding();
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), yaw, 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 0.4f, 1.3f);
        return true;
    }

    // ---- Ticking --------------------------------------------------------------------------------

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        for (boolean after : new boolean[] {false, true}) {
            ServerLevel level = server.getLevel(HubLayout.LAND.dimension(after));
            if (level == null || level.players().isEmpty()) continue;
            for (ServerPlayer player : List.copyOf(level.players())) tick(player, after, now);
            if (level.players().isEmpty() || !LandWalk.stands(after)) continue;
            if (now % 20 == 0) people(level, HubLayout.LAND, after);
            if (now % 20 == 0) TrainingGround.stock(level);
            if (now % 2 == 0) gate(level, HubLayout.LAND, now);
        }
        if (now % 5 == 0 && gateOpen(server) && !RunManager.busy()) depart(server);
    }

    private static void tick(ServerPlayer player, boolean after, int now) {
        UUID id = player.getUUID();
        Integer win = WINNING.get(id);
        // Not before the other one stands, or the game would freeze for it.
        if (win != null && now >= win && LandWalk.stands(true)) {
            WINNING.remove(id);
            VISITING.put(id, true);
        }
        Boolean wants = VISITING.get(id);
        boolean should = wants != null ? wants : Home.claudeSaved(player.server);
        // Somebody won while this player, or their way back, was still in the old one.
        if (should != after && !(wants == null && Playground.owns(player.server))) {
            if (enter(player, should) && should) welcome(player);
            return;
        }
        // Every tick, so that the bar never even flickers.
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5);
        player.getFoodData().setExhaustion(0);
        if (now % 20 == 0) {
            if (player.getHealth() < player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        }
    }

    private static void welcome(ServerPlayer player) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(20, 70, 30));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("killclaude.hub.welcome.sub")));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("killclaude.hub.welcome")));
        say(player, Component.translatable("killclaude.hub.after.host.saved"));
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.5f, 1);
    }

    /** Whoever should be here and is not. Nobody here is saved with the world. */
    private static void people(ServerLevel level, HubLayout layout, boolean after) {
        Site site = Levels.get(layout.id(after)).join();
        Map<String, ClaudeEntity> here = new HashMap<>();
        List<PracticeDummy> dummies = new ArrayList<>();
        List<Entity> extra = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof ClaudeEntity claude && claude.isAlive() && here.putIfAbsent(claude.role(), claude) != null) extra.add(claude);
            if (entity instanceof PracticeDummy dummy && dummy.isAlive()) dummies.add(dummy);
        }
        extra.forEach(Entity::discard);
        StartingSet[] sets = StartingSet.values();
        for (int i = 0; i < sets.length; i++) {
            if (!here.containsKey(sets[i].id())) spawn(level, sets[i].id(), site.world(layout.teachers().get(i).at()), layout.teachers().get(i).yaw(), sets[i].startingItems().get(0));
        }
        for (HubLayout.Dummy post : layout.dummies()) {
            Vec3 at = layout.world(post.at()), to = layout.world(post.to());
            // Each on its own: the edge of what is loaded can run between them.
            if (!level.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(at)) || dummies.stream().anyMatch(d -> d.standsFor(at))) continue;
            PracticeDummy dummy = DUMMY.get().create(level);
            if (dummy == null) return;
            dummy.post(at, to, post.seconds(), post.yaw());
            level.addFreshEntity(dummy);
        }
    }

    private static void spawn(ServerLevel level, String role, Vec3 at, float yaw, ItemStack holds) {
        ClaudeEntity claude = CLAUDE.get().create(level);
        // Into an unloaded chunk they would be gone again at once.
        if (claude == null || !level.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(at))) return;
        claude.cast(role, role, at, yaw, 0, false);
        claude.setItemSlot(EquipmentSlot.MAINHAND, holds);
        claude.setCustomName(Component.translatable("killclaude.hub.name." + role));
        claude.setCustomNameVisible(true);
        level.addFreshEntity(claude);
    }

    /** A Claude in another world, who only stands there. Whoever asks for them takes them away again. */
    public static @Nullable ClaudeEntity guest(ServerLevel level, String skin, Vec3 at, float yaw) {
        ClaudeEntity claude = CLAUDE.get().create(level);
        if (claude == null) return null;
        claude.cast("guest", skin, at, yaw, 0, false);
        level.addFreshEntity(claude);
        return claude;
    }

    // ---- Talking --------------------------------------------------------------------------------

    /** What a click on somebody in the hub does. */
    public static void talk(ServerPlayer player, ClaudeEntity claude) {
        String role = claude.role();
        claude.getLookControl().setLookAt(player);
        claude.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.2f);
        StartingSet set = StartingSet.byId(role);
        if (set != null) {
            teach(player, claude, set);
            return;
        }
        if (role.equals(HOST)) ask(player, claude, "killclaude.hub." + (isAfter(player.level()) ? "after." : "before.") + role + ".");
    }

    private static void speak(ServerPlayer player, ClaudeEntity claude, Component line) {
        player.sendSystemMessage(Component.translatable("killclaude.hub.says", claude.getDisplayName(), line));
        if (claude instanceof TalkingClaude talking) talking.speak(line);
    }

    private static void say(ServerPlayer player, Component line) {
        player.sendSystemMessage(Says.chat(line, false));
    }

    private static void teach(ServerPlayer player, ClaudeEntity claude, StartingSet set) {
        boolean same = Loadouts.hasChosen(player) && Loadouts.get(player) == set;
        Loadouts.choose(player, set);
        claude.swing(InteractionHand.MAIN_HAND, true);
        speak(player, claude, Component.translatable("killclaude.hub.teach." + set.id() + (same ? ".again" : "")));
        player.sendSystemMessage(Component.translatable("killclaude.hub.class", set.displayName()).withStyle(ChatFormatting.GRAY));
        ((ServerLevel) player.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1, player.getZ(), 12, 0.4, 0.6, 0.4, 0);
    }

    /** "Would you like to play a game?" "Are you sure?" */
    private static void ask(ServerPlayer player, ClaudeEntity claude, String base) {
        int now = player.server.getTickCount();
        if (RunManager.busy()) {
            speak(player, claude, Component.translatable("killclaude.hub.busy"));
            return;
        }
        Asked last = ASKED.get(player.getUUID());
        int step = last == null || now - last.at() > PATIENCE ? 0 : last.step() + 1;
        RunManager.Left left = RunManager.left(player.server);
        if (left != null) {
            if (goOnOrThrowAway(player, claude, left, step, now)) return;
            step = 0;
        }
        if (gateOpen(player.server)) {
            speak(player, claude, Component.translatable("killclaude.hub.gate.open"));
            return;
        }
        if (step == 0 && Study.offer(player)) {
            speak(player, claude, Component.translatable("killclaude.study.offer.said"));
            return;
        }
        if (step < 2) {
            ASKED.put(player.getUUID(), new Asked(step, now));
            speak(player, claude, Component.translatable(base + (step + 1)));
            if (step == 0 && ownsTheGame(player)) askHowHard(player);
            if (step == 0 && !Loadouts.hasChosen(player)) speak(player, claude, Component.translatable("killclaude.hub.no_class", Loadouts.get(player).displayName()));
            return;
        }
        ASKED.remove(player.getUUID());
        gateUntil = now + GATE_OPEN;
        claude.swing(InteractionHand.MAIN_HAND, true);
        giveCard(player);
        for (ServerPlayer p : guests(player.server)) {
            speak(p, claude, Component.translatable(base + "3"));
            p.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 1);
        }
    }

    /**
     * A run was left: the gate opens onto it at once, and asking on throws it away.
     *
     * @return false when it is gone and a new one can be talked about
     */
    private static boolean goOnOrThrowAway(ServerPlayer player, ClaudeEntity claude, RunManager.Left left, int step, int now) {
        MinecraftServer server = player.server;
        if (step == 0) {
            ASKED.put(player.getUUID(), new Asked(step, now));
            Component what = Component.translatable("killclaude.hub.left", left.world().title(),
                    Component.translatable("killclaude.hub.left.wools." + Math.min(left.wools(), 3)), left.minutes());
            boolean open = gateOpen(server);
            gateUntil = now + GATE_OPEN;
            claude.swing(InteractionHand.MAIN_HAND, true);
            for (ServerPlayer p : open ? List.of(player) : guests(server)) {
                speak(p, claude, what);
                if (!open) p.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 1);
            }
            return true;
        }
        if (!ownsTheGame(player)) {
            speak(player, claude, Component.translatable("killclaude.hub.left.host"));
            return true;
        }
        if (step == 1) {
            ASKED.put(player.getUUID(), new Asked(step, now));
            speak(player, claude, Component.translatable("killclaude.hub.left.sure"));
            return true;
        }
        RunManager.forget(server);
        gateUntil = 0;
        for (ServerPlayer p : guests(server)) speak(p, claude, Component.translatable("killclaude.hub.left.gone"));
        return false;
    }

    private static boolean ownsTheGame(ServerPlayer player) {
        return player.server.isDedicatedServer() || player.server.isSingleplayerOwner(player.getGameProfile());
    }

    /** The temperatures as things to click in the chat, until the dial in the workshop stands (docs/HUB.md §2). */
    private static void askHowHard(ServerPlayer player) {
        Temperature now = Temperature.next(player.server);
        Object[] choices = java.util.Arrays.stream(Temperature.values()).map(t -> Component.literal("[")
                .append(Component.translatable("killclaude.temperature.button", t.degrees, t.displayName())).append("]")
                .withStyle(style -> style.withColor(t.colour() & 0xFFFFFF).withBold(t == now)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/killclaude run temperature " + t.id()))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, t.describe())))).toArray();
        player.sendSystemMessage(Component.translatable("killclaude.temperature.ask", choices));
    }

    /** The request, off the wall: what somebody asked Claude to build, and where you are going. */
    private static void giveCard(ServerPlayer player) {
        ItemStack card = new ItemStack(CARD);
        card.set(DataComponents.ITEM_NAME, Component.translatable("killclaude.hub.card.item"));
        card.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
                Component.translatable("killclaude.hub.card.item.lore").withStyle(ChatFormatting.GRAY))));
        card.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, net.minecraft.util.Unit.INSTANCE);
        card.set(DataComponents.MAX_STACK_SIZE, 1);
        takeCard(player);
        player.getInventory().add(card);
    }

    private static void takeCard(ServerPlayer player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(CARD)) inv.setItem(i, ItemStack.EMPTY);
    }

    // ---- The gate -------------------------------------------------------------------------------

    /** Whether a run has been asked for and the party may go. */
    public static boolean gateIsOpen(MinecraftServer server) {
        return gateOpen(server);
    }

    private static boolean gateOpen(MinecraftServer server) {
        return server.getTickCount() < gateUntil;
    }

    private static List<ServerPlayer> guests(MinecraftServer server) {
        return server.getPlayerList().getPlayers().stream().filter(p -> isHub(p.level()) && p.isAlive() && !p.isSpectator()).toList();
    }

    /** A turning disc of light where the way through is. */
    private static void gate(ServerLevel level, HubLayout layout, int now) {
        Vec3 c = layout.world(layout.gateMiddle());
        HubShows.light(level, layout, gateOpen(level.getServer()) ? now - gateUntil + GATE_OPEN : -1);
        if (!gateOpen(level.getServer())) return;
        for (int arm = 0; arm < 5; arm++) {
            for (int i = 1; i <= 6; i++) {
                double r = i / 6.0, a = now * 0.05 + arm * Math.PI * 2 / 5 + i * 0.38;
                level.sendParticles(arm % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON, c.x + Math.cos(a) * r * layout.wide() / 2, c.y + Math.sin(a) * r * layout.tall() / 2, c.z, 1, 0.05, 0.05, 0.05, 0);
            }
        }
        if (now % 60 == 0) level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.2f, 1.2f);
    }

    private static boolean inGate(ServerPlayer player) {
        HubLayout layout = HubLayout.of(player.level());
        return layout.world(layout.gate()).contains(player.position().add(0, 0.1, 0));
    }

    /** Everybody in the hub goes together, once everybody stands in the gate. */
    private static void depart(MinecraftServer server) {
        // Nobody waits for those who only watch, and they come along by themselves.
        guests(server).stream().filter(p -> Watchers.chose(p.getUUID()) && inGate(p)).forEach(p -> p.displayClientMessage(Component.translatable("killclaude.watch.gate"), true));
        List<ServerPlayer> all = Watchers.playing(guests(server)), in = all.stream().filter(p -> inGate(p)).toList();
        if (in.isEmpty()) return;
        if (in.size() < all.size()) {
            in.forEach(p -> p.displayClientMessage(Component.translatable("killclaude.run.waiting", in.size(), all.size()), true));
            return;
        }
        gateUntil = 0;
        in.forEach(Hub::takeCard);
        in.forEach(TrainingGround::giveBack);
        Component problem = RunManager.left(server) != null ? RunManager.resume(server, in) : RunManager.start(server, in, null, null, null);
        if (problem != null) in.forEach(p -> p.sendSystemMessage(problem));
    }

    // ---- House rules ----------------------------------------------------------------------------

    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isHub(player.level())) return;
        event.setCanceled(true);
        player.setHealth(player.getMaxHealth());
        place(player, player.serverLevel(), LandWalk.finish(player.serverLevel(), isAfter(player.level())));
    }

    static void toPlayground(ServerPlayer player) {
        forget(player.getUUID());
        Playground.enter(player);
    }

    /** The furniture is for looking at. What you hold still works. */
    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!isHub(event.getLevel()) || event.getEntity().isCreative()) return;
        if (!(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof DoorBlock)) event.setUseBlock(TriState.FALSE);
    }

    // ---- For the playground ---------------------------------------------------------------------

    /** For the robot: the new land, as the playground's buttons lead there. */
    public static void toLand(ServerPlayer player, boolean after) {
        LandWalk.enter(player, after);
    }

    /** For the robot: whether that version of the game's hub stands already. */
    public static boolean ready(boolean after) {
        return LandWalk.stands(after);
    }

    /** The hub before, and six seconds later the swap, as if a run had just been won. */
    static void showWin(ServerPlayer player) {
        if (!visit(player, false)) return;
        WINNING.put(player.getUUID(), player.server.getTickCount() + 120);
        LandWalk.prepare(true);
    }

    /** A run was won: someone who came from the playground to look at the first version goes back to the second one too. */
    public static void won(ServerPlayer player) {
        VISITING.computeIfPresent(player.getUUID(), (id, after) -> true);
    }
}
