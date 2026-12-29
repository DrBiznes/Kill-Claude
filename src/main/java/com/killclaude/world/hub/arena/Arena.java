package com.killclaude.world.hub.arena;

import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.rooms.content.hub.HubArena;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.world.ArenaSession;
import com.killclaude.world.hub.Hub;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The ring behind the practice range (docs/HUB.md §2b). Walk down into it and you fight whoever else is in it, with your
 * starting kit. Beaten, you stand at the arch again with full health; nobody dies and nothing counts. Server thread only.
 *
 * <p>Players can hit each other nowhere else: {@link KitTargeting#duel} asks {@link #mayHit}.
 */
public final class Arena {
    private Arena() {}

    /** Rounds that win a match. */
    public static final int ROUNDS = 5;
    /** After walking in, and after every round: nobody in the ring hits or is hit for this long. */
    static final int READY = 40;
    /** Stepping out this soon after being hit is being beaten by whoever hit. */
    static final int FLED = 100;
    /** The board holds this many rows. */
    private static final int ROWS_SHOWN = 4;
    /** Of the writing. At this size a row is about as wide as the board with a name of {@link #NAME} letters. */
    private static final float SIZE = 1.8f;
    private static final int NAME = 10;
    private static final String BOARD_TAG = "kc_arena_board", LEVER_TAG = "kc_arena_lever";

    private static final class Row {
        final String name;
        /** Made up, from the playground. */
        final boolean pretend;
        boolean in;
        int hits, rounds, since, struckAt;
        @Nullable UUID struckBy;

        Row(String name, boolean pretend) {
            this.name = name;
            this.pretend = pretend;
        }
    }

    /** Everybody with a score, in the order they first walked in. */
    private static final Map<UUID, Row> ROWS = new LinkedHashMap<>();
    /** From the playground: to the arch once they are in the hub. */
    private static final Set<UUID> EXPECTED = new HashSet<>();
    /** What each hub's board says now. */
    private static final Map<String, String> WRITTEN = new HashMap<>();
    private static @Nullable String lastWinner;
    /** The lever on the arch: what was taken at the range may come in too. Kits only whenever the game starts. */
    private static boolean bring;

    public static void init(IEventBus bus) {
        KitTargeting.duel = Arena::mayHit;
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        // Before the hub's own rule, which would put them on the landing.
        bus.addListener(EventPriority.HIGH, Arena::onDeath);
        bus.addListener(Arena::onHit);
        // Before the hub's rule that nothing there can be used.
        bus.addListener(EventPriority.HIGH, Arena::onUseBlock);
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            ROWS.remove(event.getEntity().getUUID());
            EXPECTED.remove(event.getEntity().getUUID());
        });
        bus.addListener((ServerStoppedEvent event) -> clear());
        // Minecraft's own switch is off on some servers, and then no hit between players lands at all. Outside the ring
        // nothing of ours aims at a player, and vanilla damage is cancelled wherever the game is played (ZoneRules).
        bus.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent event) -> event.getServer().setPvpAllowed(true));
    }

    private static void clear() {
        ROWS.clear();
        EXPECTED.clear();
        WRITTEN.clear();
        lastWinner = null;
        bring = false;
        standIn = null;
    }

    // ---- Who is in ------------------------------------------------------------------------------

    /** In the ring, so the hub leaves their health alone. */
    public static boolean fights(Player player) {
        Row row = ROWS.get(player.getUUID());
        return row != null && row.in;
    }

    /** Whether one player's attack may land on another: both in the ring, and both past the pause. */
    public static boolean mayHit(@Nullable Entity attacker, Player target) {
        if (!(attacker instanceof ServerPlayer by) || by == target || by.level() != target.level()) return false;
        Row a = ROWS.get(by.getUUID()), b = ROWS.get(target.getUUID());
        int now = by.server.getTickCount();
        return a != null && b != null && a.in && b.in && now - a.since >= READY && now - b.since >= READY;
    }

    /** For the tests, whose server has no hub: the same ring in another world, moved by {@link #shift}. */
    private static @Nullable ServerLevel standIn;
    private static Vec3 shift = Vec3.ZERO;

    private static boolean here(Level level) {
        return Hub.isHub(level) || level == standIn;
    }

    private static Vec3 world(Level level, Vec3 at) {
        return level == standIn ? at.add(shift) : HubLayout.LAND.world(at);
    }

    private static Vec3 middle(Level level) {
        return world(level, HubArena.MIDDLE);
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        for (boolean after : new boolean[] {false, true}) {
            ServerLevel level = server.getLevel(HubLayout.LAND.dimension(after));
            if (level == null || level.players().isEmpty()) continue;
            for (ServerPlayer player : List.copyOf(level.players())) tick(player, now);
            if (now % 10 == 0) write(level);
        }
        if (standIn != null) for (ServerPlayer player : List.copyOf(standIn.players())) tick(player, now);
        if (ROWS.isEmpty()) return;
        // A score stays while somebody real is still about. After that the board is clean for the next ones.
        ROWS.entrySet().removeIf(e -> {
            if (e.getValue().pretend) return false;
            ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            return player == null || !here(player.level()) || !e.getValue().in && !near(player);
        });
        // The playground's made-up score goes when whoever looked at it has gone.
        if (now % 100 == 0 && EXPECTED.isEmpty() && server.getPlayerList().getPlayers().stream().noneMatch(Arena::near)) ROWS.clear();
        if (ROWS.isEmpty()) lastWinner = null;
    }

    private static boolean near(ServerPlayer player) {
        return here(player.level()) && player.position().subtract(middle(player.level())).horizontalDistance() <= HubArena.GROUNDS;
    }

    private static void tick(ServerPlayer player, int now) {
        if (EXPECTED.remove(player.getUUID())) toArch(player);
        Vec3 from = player.position().subtract(middle(player.level()));
        double far = from.horizontalDistance();
        Row row = ROWS.get(player.getUUID());
        if (row != null && row.in) {
            if (far > HubArena.OUT || player.isSpectator() || !player.isAlive()) stepOut(player, row, now);
            return;
        }
        boolean down = player.getY() <= world(player.level(), new Vec3(0, HubArena.RIM, 0)).y - 0.4;
        if (far < HubArena.IN && down && player.isAlive() && !player.isSpectator()) enter(player, now);
    }

    private static void enter(ServerPlayer player, int now) {
        Row row = ROWS.computeIfAbsent(player.getUUID(), id -> new Row(player.getGameProfile().getName(), false));
        row.in = true;
        row.since = now;
        row.struckBy = null;
        ready(player);
        player.displayClientMessage(Component.translatable(bring ? "killclaude.hub.arena.in.bring" : "killclaude.hub.arena.in", ROUNDS), true);
        sound(player, SoundEvents.ARMOR_EQUIP_IRON.value(), 1);
    }

    /** Full health and the kit as it was handed out, and nothing else. With the lever on, what they hold is left alone. */
    private static void ready(ServerPlayer player) {
        if (!bring) ArenaSession.rekit(player, Loadouts.get(player).startingItems());
        player.removeAllEffects();
        player.clearFire();
        player.setHealth(player.getMaxHealth());
    }

    private static void stepOut(ServerPlayer player, Row row, int now) {
        row.in = false;
        if (player.isAlive()) ready(player);
        ServerPlayer by = row.struckBy == null || now - row.struckAt > FLED ? null : player.server.getPlayerList().getPlayer(row.struckBy);
        if (by != null && fights(by)) round(by, player, true);
        else player.displayClientMessage(Component.translatable("killclaude.hub.arena.out"), true);
    }

    private static void toArch(ServerPlayer player) {
        Vec3 at = world(player.level(), HubArena.ARCH);
        player.stopRiding();
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), HubArena.ARCH_YAW, 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    // ---- The lever ------------------------------------------------------------------------------

    private static void onUseBlock(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !here(player.level()) || !event.getPos().equals(net.minecraft.core.BlockPos.containing(world(player.level(), Vec3.atCenterOf(HubArena.LEVER))))) return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        if (event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) pull(player);
    }

    /** Switches between kits only and what was taken at the range. Only an empty ring lets it move. */
    public static void pull(ServerPlayer player) {
        if (ROWS.values().stream().anyMatch(row -> row.in)) {
            player.displayClientMessage(Component.translatable("killclaude.hub.arena.lever.busy"), true);
            return;
        }
        bring = !bring;
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(world(player.level(), Vec3.atCenterOf(HubArena.LEVER)));
        net.minecraft.world.level.block.state.BlockState lever = player.level().getBlockState(at);
        if (lever.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED)) {
            player.level().setBlock(at, lever.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED, bring), 2);
        }
        Component line = Component.translatable(bring ? "killclaude.hub.arena.lever.bring" : "killclaude.hub.arena.lever.kits");
        for (ServerPlayer p : player.serverLevel().players()) if (near(p)) p.displayClientMessage(line, true);
        player.level().playSound(null, at, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6f, bring ? 0.6f : 0.5f);
    }

    /** Whether what was taken at the range may come into the ring. */
    public static boolean bringsRange() {
        return bring;
    }

    // ---- Rounds ---------------------------------------------------------------------------------

    private static void onHit(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer hurt) || !(event.getSource().getEntity() instanceof ServerPlayer by) || by == hurt) return;
        Row a = ROWS.get(by.getUUID()), b = ROWS.get(hurt.getUUID());
        if (a == null || b == null || !a.in || !b.in) return;
        a.hits++;
        b.struckBy = by.getUUID();
        b.struckAt = hurt.server.getTickCount();
    }

    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Row row = ROWS.get(player.getUUID());
        if (row == null || !row.in || !here(player.level())) return;
        event.setCanceled(true);
        row.in = false;
        ready(player);
        toArch(player);
        ServerPlayer by = event.getSource().getEntity() instanceof ServerPlayer killer && killer != player ? killer
                : row.struckBy == null ? null : player.server.getPlayerList().getPlayer(row.struckBy);
        if (by != null && fights(by)) round(by, player, false);
        else player.displayClientMessage(Component.translatable("killclaude.hub.arena.out"), true);
    }

    /** One player beat another. Everybody left in the ring starts fresh. */
    private static void round(ServerPlayer winner, ServerPlayer loser, boolean fled) {
        Row won = ROWS.get(winner.getUUID());
        int now = winner.server.getTickCount();
        won.rounds++;
        boolean match = won.rounds >= ROUNDS;
        List<ServerPlayer> about = winner.serverLevel().players().stream().filter(Arena::near).toList();
        Component line = Component.translatable(fled ? "killclaude.hub.arena.fled" : "killclaude.hub.arena.beat", winner.getDisplayName(), loser.getDisplayName(), won.rounds, ROUNDS);
        for (ServerPlayer p : about) {
            p.displayClientMessage(line, true);
            Row row = ROWS.get(p.getUUID());
            if (row != null && row.in) {
                ready(p);
                row.since = now;
                row.struckBy = null;
            }
            if (!match) continue;
            p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 15));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("killclaude.hub.arena.won.sub", ROUNDS)));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("killclaude.hub.arena.won", winner.getDisplayName())));
        }
        sound(winner, match ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.BELL_BLOCK, match ? 1 : 1.4f);
        if (!match) return;
        lastWinner = won.name;
        ROWS.values().forEach(row -> {
            row.hits = 0;
            row.rounds = 0;
        });
    }

    private static void sound(ServerPlayer at, SoundEvent sound, float pitch) {
        Vec3 middle = middle(at.level());
        at.level().playSound(null, middle.x, middle.y, middle.z, sound, SoundSource.PLAYERS, 0.8f, pitch);
    }

    // ---- The board ------------------------------------------------------------------------------

    private static void write(ServerLevel level) {
        show(level, HubLayout.LAND.world(HubArena.BOARD), BOARD_TAG, text(), "fixed", SIZE);
        // Over the lever, what it is set to, so nobody has to pull it to find out.
        Vec3 lever = HubLayout.LAND.world(Vec3.atCenterOf(HubArena.LEVER).add(0, 1.2, 0.3));
        show(level, lever, LEVER_TAG, leverText(), "center", 0.8f);
        // The lever is saved with the world and the choice isn't: it starts on kits only.
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(HubLayout.LAND.world(Vec3.atCenterOf(HubArena.LEVER)));
        if (level.isLoaded(at)) {
            net.minecraft.world.level.block.state.BlockState block = level.getBlockState(at);
            var powered = net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED;
            if (block.hasProperty(powered) && block.getValue(powered) != bring) level.setBlock(at, block.setValue(powered, bring), 2);
        }
    }

    private static MutableComponent leverText() {
        MutableComponent text = Component.translatable("killclaude.hub.arena.lever.title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        text.append(Component.literal("\n").append(Component.translatable(bring ? "killclaude.hub.arena.lever.now.bring" : "killclaude.hub.arena.lever.now.kits")).withStyle(style -> style.withBold(false).withColor(ChatFormatting.WHITE)));
        text.append(Component.literal("\n").append(Component.translatable("killclaude.hub.arena.lever.how")).withStyle(style -> style.withBold(false).withColor(ChatFormatting.GRAY)));
        return text;
    }

    /** One text in the air with this tag, saying this. Written again only when it changes. */
    private static void show(ServerLevel level, Vec3 at, String mark, MutableComponent text, String billboard, float size) {
        if (!level.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(at))) return;
        List<Display.TextDisplay> boards = level.getEntities(EntityTypeTest.forClass(Display.TextDisplay.class), AABB.ofSize(at, 6, 6, 6), e -> e.getTags().contains(mark));
        // One was saved with the world, or two were: keep one.
        for (int i = 1; i < boards.size(); i++) boards.get(i).discard();
        Display.TextDisplay board = boards.isEmpty() ? null : boards.getFirst();
        String now = text.toString();
        String key = level.dimension().location() + " " + mark;
        if (board != null && now.equals(WRITTEN.get(key))) return;
        if (board == null) {
            board = EntityType.TEXT_DISPLAY.create(level);
            if (board == null) return;
            board.addTag(mark);
            board.moveTo(at.x, at.y, at.z, 0, 0);
            level.addFreshEntity(board);
        }
        CompoundTag tag = board.saveWithoutId(new CompoundTag());
        tag.putString("text", Component.Serializer.toJson(text, level.registryAccess()));
        tag.putString("billboard", billboard);
        tag.putInt("background", 0);
        tag.putInt("line_width", 400);
        CompoundTag shape = new CompoundTag();
        shape.put("translation", floats(0, 0, 0));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("scale", floats(size, size, size));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", shape);
        board.load(tag);
        WRITTEN.put(key, now);
    }

    /** Always six lines, so the heading stays where it is: the heading, what is going on, and four rows. */
    private static MutableComponent text() {
        MutableComponent text = Component.translatable("killclaude.hub.arena.board").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        Component under = ROWS.isEmpty() ? Component.translatable("killclaude.hub.arena.board.empty")
                : lastWinner != null ? Component.translatable("killclaude.hub.arena.board.won", lastWinner) : Component.translatable("killclaude.hub.arena.board.first", ROUNDS);
        under = Component.empty().append(under).append(Component.literal("  ·  ")).append(Component.translatable(bring ? "killclaude.hub.arena.board.bring" : "killclaude.hub.arena.board.kits"));
        text.append(Component.literal("\n").append(under).withStyle(style -> style.withBold(false).withColor(ChatFormatting.GRAY)));
        List<Row> rows = new ArrayList<>(ROWS.values());
        rows.sort(Comparator.comparingInt((Row row) -> -row.rounds).thenComparingInt(row -> -row.hits));
        for (int i = 0; i < ROWS_SHOWN; i++) {
            text.append(Component.literal("\n").withStyle(style -> style.withBold(false)));
            if (i >= rows.size()) continue;
            Row row = rows.get(i);
            MutableComponent line = Component.literal((row.name.length() > NAME ? row.name.substring(0, NAME) : row.name) + "  ").withStyle(row.in ? ChatFormatting.WHITE : ChatFormatting.GRAY);
            line.append(Component.literal("●".repeat(Math.min(ROUNDS, row.rounds))).withStyle(ChatFormatting.GOLD));
            line.append(Component.literal("○".repeat(Math.max(0, ROUNDS - row.rounds))).withStyle(ChatFormatting.DARK_GRAY));
            line.append(Component.literal("  ").append(Component.translatable("killclaude.hub.arena.board.hits", row.hits)).withStyle(ChatFormatting.GRAY));
            text.append(line.withStyle(style -> style.withBold(false)));
        }
        return text;
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) list.add(FloatTag.valueOf(v));
        return list;
    }

    // ---- For the playground and the tests --------------------------------------------------------

    /** To the arch, in the hub after the first win. */
    static void visit(ServerPlayer player) {
        EXPECTED.add(player.getUUID());
        Hub.toLand(player, true);
    }

    /** The same, with a match half played on the board, to see it alone. */
    static void visitWithScore(ServerPlayer player) {
        ROWS.clear();
        lastWinner = null;
        String[] names = {"Ben", "Cat", "Dee"};
        int[][] scores = {{4, 31}, {2, 17}, {0, 6}};
        for (int i = 0; i < names.length; i++) {
            Row row = new Row(names[i], true);
            row.rounds = scores[i][0];
            row.hits = scores[i][1];
            ROWS.put(UUID.nameUUIDFromBytes(names[i].getBytes(java.nio.charset.StandardCharsets.UTF_8)), row);
        }
        visit(player);
    }

    /** For the tests: the ring's rules in a world that is no hub, with its middle at {@code middle}. Null puts it away. */
    public static void standIn(@Nullable ServerLevel level, Vec3 middle) {
        standIn = level;
        shift = middle.subtract(HubArena.MIDDLE);
    }

    /** Rounds won, or -1 for somebody without a score. */
    public static int rounds(Player player) {
        Row row = ROWS.get(player.getUUID());
        return row == null ? -1 : row.rounds;
    }

    public static int hits(Player player) {
        Row row = ROWS.get(player.getUUID());
        return row == null ? -1 : row.hits;
    }
}
