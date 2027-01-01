package com.killclaude.playground.stations;

import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.net.BuildsPayload;
import com.killclaude.net.HudPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.OfferPayload;
import com.killclaude.net.ProcPayload;
import com.killclaude.net.RunScreenPayload;
import com.killclaude.net.RunStatusPayload;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.level.Hints;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.text.FloatingTextEntity;
import com.killclaude.rooms.text.TextModule;
import com.killclaude.run.HudFeed;
import com.killclaude.run.Run;
import com.killclaude.run.Temperature;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Every part of the HUD with made-up numbers, for looking at it alone. */
@PlaygroundStation
public final class HudStation extends BasicStation {
    public HudStation() {
        super("hud", "HUD", District.MOVES, 90, Blocks.BROWN_CONCRETE);
    }

    private static final int BOSS_TICKS = 24 * 20, WAVE_TICKS = 30, WAVE_SIZE = 9, WAVES = 3;
    /** One button press on the difficulty: a good part of a mood, so that the filling shows as well. */
    private static final double STEP = 0.17, MAX = 2.5;
    private static final UUID[] FRIENDS = {new UUID(7, 1), new UUID(7, 2), new UUID(7, 3)};

    private static @Nullable ServerBossEvent boss, wave;
    private static final List<BlockPos> TEXTS = new ArrayList<>();
    private static @Nullable ServerLevel textLevel;
    private static int bossAge, waveAge, partyAge;
    /** The goal lines of all branches, and which of them the line under the minimap shows; -1 for none. */
    private static final List<Component> GOALS = new ArrayList<>();
    private static int goalAt = -1;
    /** What a full build sets off in a fight: ticks left of it, who sees it, and every how many ticks each goes off. */
    private static final int FLOOD_TICKS = 15 * 20;
    private static int flood;
    private static @Nullable UUID flooded;
    private static final Map<Passive, Integer> FLOOD = new EnumMap<>(Map.ofEntries(
            Map.entry(Passive.BLAST_RADIUS, 5), Map.entry(Passive.CRITICAL_PATH, 7), Map.entry(Passive.BROADCAST_STORM, 10), Map.entry(Passive.AUTOCOMPLETE, 13),
            Map.entry(Passive.ATTENTION_HEAD, 10), Map.entry(Passive.WEBHOOK, 17), Map.entry(Passive.FAN_OUT, 13), Map.entry(Passive.CHAIN_OF_THOUGHT, 16),
            Map.entry(Passive.MEMORY_LEAK, 19), Map.entry(Passive.SEGFAULT, 11), Map.entry(Passive.POSITIVE_FEEDBACK, 11), Map.entry(Passive.LUCKY_SEED, 23),
            Map.entry(Passive.HIGH_CONFIDENCE, 29), Map.entry(Passive.STACK_TRACE, 31), Map.entry(Passive.CASCADING_FAILURE, 37), Map.entry(Passive.BURN_RATE, 37),
            Map.entry(Passive.ORPHAN_PROCESS, 37), Map.entry(Passive.WARM_CACHE, 37), Map.entry(Passive.RETRY, 26), Map.entry(Passive.ROUNDING_RING, 70)));

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> clear());
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("party", "Party", "3, hold Tab", player -> party(false)),
                StationButton.action("down", "One down", "of the party", player -> party(true)),
                StationButton.action("boss", "Boss bar", "3 rounds, 24 s", player -> {
                    drop(boss);
                    boss = bar(player, Component.translatable("entity.killclaude.tutorial"), BossEvent.BossBarOverlay.NOTCHED_6);
                    bossAge = 0;
                }),
                StationButton.action("wave", "Waves", "3 of them", player -> {
                    drop(wave);
                    wave = bar(player, Component.translatable("killclaude.run.wave", 1, WAVES), BossEvent.BossBarOverlay.PROGRESS);
                    waveAge = 0;
                }),
                StationButton.action("difficulty", "Difficulty", "a step up", player -> {
                    HudFeed.extraClock = true;
                    HudFeed.extraDifficulty = HudFeed.extraDifficulty == 0 || HudFeed.extraDifficulty >= MAX ? 1.05 : Math.min(MAX, HudFeed.extraDifficulty + STEP);
                }),
                StationButton.toggle("clock", "Clock", () -> HudFeed.extraClock ? "running" : "stopped", player -> {
                    if (HudFeed.extraDifficulty == 0) HudFeed.extraDifficulty = 1.05;
                    HudFeed.extraClock = !HudFeed.extraClock;
                }),
                StationButton.toggle("pause", "Pause screen", () -> HudFeed.extraStatus == null ? "no run" : "in a run", player -> HudFeed.extraStatus = HudFeed.extraStatus == null ? status() : null),
                StationButton.toggle("goals", "Goal lines", () -> goalAt < 0 ? "every branch step" : (goalAt + 1) + " of " + goals().size() + ", again for the next", player -> {
                    goalAt = (goalAt + 1) % goals().size();
                    HudFeed.extraStatus = status(goals().get(goalAt));
                }),
                StationButton.action("procs", "Item procs", "3 of them", player -> {
                    for (Passive passive : List.of(Passive.AUTOCOMPLETE, Passive.GRADIENT_DESCENT, Passive.ZERO_SHOT)) proc(player, passive);
                    proc(player, Passive.AUTOCOMPLETE);
                }),
                StationButton.toggle("flood", "Late in a run", () -> flood > 0 ? "going off" : "20 item procs", player -> {
                    flood = flood > 0 ? 0 : FLOOD_TICKS;
                    flooded = player.getUUID();
                }),
                StationButton.action("first_shop", "First-run shop card", "show the shop hint", player -> com.killclaude.world.hub.opening.FirstTimes.preview(player, com.killclaude.world.hub.opening.FirstTimes.Card.SHOP)),
                StationButton.action("first_offer", "First-run offer card", "show next to the offer", player -> {
                    offered = player.getUUID();
                    offerLeft = OFFER_TICKS;
                    com.killclaude.world.hub.opening.FirstTimes.preview(player, com.killclaude.world.hub.opening.FirstTimes.Card.OFFER);
                }),
                StationButton.action("first_wool", "First-run wool card", "show the first wool hint", player -> com.killclaude.world.hub.opening.FirstTimes.preview(player, com.killclaude.world.hub.opening.FirstTimes.Card.WOOL)),
                StationButton.action("offer", "Claude's offer", "30 s, Y or N", player -> {
                    offered = player.getUUID();
                    offerLeft = OFFER_TICKS;
                }),
                StationButton.action("keycaps", "Keycaps", "your bindings, in chat", player -> {
                    Component line = Component.empty();
                    for (String key : List.of("attack", "use", "pickItem", "forward", "jump", "sneak", "sprint", "inventory", "drop")) {
                        line = line.copy().append(Component.keybind("key." + key)).append(" " + key + "  ");
                    }
                    player.sendSystemMessage(line);
                }),
                StationButton.action("lost", "Game over", "then the page", player -> over(player, Run.Outcome.WIPED)),
                StationButton.action("won", "Victory", "then the page", player -> over(player, Run.Outcome.WON)),
                StationButton.action("branch_passed", "Branch passed", "2 s at the top", player -> {
                    List<com.killclaude.layout.Wings.Wing> wings = List.copyOf(com.killclaude.layout.Wings.all());
                    com.killclaude.layout.Wings.Wing wing = wings.get((int) (player.level().getGameTime() / 20 % wings.size()));
                    KcNetwork.sendToPlayer(player, new RunScreenPayload(RunScreenPayload.Kind.PASSED, wing.color(), wing.title(), List.of()));
                }),
                StationButton.action("passed", "Layer passed", "3 s at the top", player -> {
                    KcNetwork.sendToPlayer(player, new RunScreenPayload(RunScreenPayload.Kind.OVER, Run.Outcome.NEXT.ordinal(),
                            Component.translatable("killclaude.run.passed.layer", Layers.get("terraces").title()), List.of(Component.translatable("killclaude.run.end.next.sub"))));
                    player.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, net.minecraft.sounds.SoundSource.PLAYERS, 0.5f, 1f);
                }),
                StationButton.action("title", "Any title", "as the game sends them", player -> {
                    // Minecraft's own title packets: ours takes them over on the client (client/hud/Titles).
                    player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(10, 60, 10));
                    player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.translatable("killclaude.gate.top.waiting", "james, and somebody with a very long name indeed")));
                    player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.translatable("killclaude.gate.top.leaving")));
                }),
                StationButton.toggle("ghost", "Down", () -> ghost != null ? "you are a ghost" : "as a ghost", HudStation::ghost),
                StationButton.action("chat", "Chat", "seven lines", HudStation::chat),
                StationButton.action("text", "Text in the air", "and two chats", HudStation::text),
                StationButton.action("clear", "Clear", "all of it", player -> clear()));
    }

    /** One of each kind a few steps ahead: an answer Claude never wrote, what the game explains, and one of his own. */
    /** What the chat has to show: a friend's line through the real way in, Claude's, a tip, the copy, one that wraps and one to click. */
    private static void chat(ServerPlayer player) {
        var friend = net.minecraft.network.chat.PlayerChatMessage.unsigned(player.getUUID(), "anyone got a spare Hotfix? I'm at half a heart");
        player.server.getPlayerList().broadcastChatMessage(friend, player, net.minecraft.network.chat.ChatType.bind(net.minecraft.network.chat.ChatType.CHAT, player));
        player.sendSystemMessage(com.killclaude.run.Says.chat(Component.literal("I heard that. The chest behind the carousel is not a trap. Probably."), false));
        player.sendSystemMessage(com.killclaude.run.Says.chat(Component.literal("Stand on the plate to open the gate."), false).copy().withColor(0xFFC83D));
        player.sendSystemMessage(com.killclaude.run.Says.chat(Component.literal("He is lying to you."), true));
        player.sendSystemMessage(Component.literal("A long line, to see where it breaks: the run took 14 minutes and 32 seconds, three wools, eleven rooms, 212 enemies and four chests, and nobody went down."));
        player.sendSystemMessage(Component.literal("Something to click: ").append(Component.literal("the invite link").withStyle(style -> style.withUnderlined(true).withColor(0xF0A283)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.COPY_TO_CLIPBOARD, "killclaude.example"))
                .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("Click to copy"))))));
        player.sendSystemMessage(Component.literal("Press Enter to type, / for a command. The wheel scrolls.").withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    private static void text(ServerPlayer player) {
        clearTexts();
        Direction ahead = player.getDirection(), right = ahead.getClockWise();
        for (int side = -1; side <= 1; side++) {
            BlockPos at = player.blockPosition().relative(ahead, 5).relative(right, side * 3).above();
            if (!player.serverLevel().getBlockState(at).isAir()) continue;
            player.serverLevel().setBlockAndUpdate(at, TextModule.BLOCK.get().defaultBlockState());
            if (player.serverLevel().getBlockEntity(at) instanceof FloatingTextEntity entity) {
                entity.loadWithComponents(side == 0 ? FloatingTextEntity.text("killclaude.sign.plate", 4) : side < 0 ? FloatingTextEntity.chat("killclaude.sign.order.flowers", true) : FloatingTextEntity.chat("killclaude.sign.request", false), player.registryAccess());
                entity.setChanged();
                player.serverLevel().sendBlockUpdated(at, entity.getBlockState(), entity.getBlockState(), 3);
            }
            TEXTS.add(at);
        }
        textLevel = player.serverLevel();
    }

    private static final int OFFER_TICKS = 600, PAGE_AFTER = 80;
    private static @Nullable UUID offered, ended, ghost;
    private static int offerLeft, endedFor;
    private static boolean cleared;
    private static Run.Outcome endedHow = Run.Outcome.WIPED;

    /** The banner now and the page a few seconds later, as at the end of a run. */
    private static void over(ServerPlayer player, Run.Outcome how) {
        String key = "killclaude.run.end." + how.name().toLowerCase(java.util.Locale.ROOT);
        KcNetwork.sendToPlayer(player, new RunScreenPayload(RunScreenPayload.Kind.OVER, how.ordinal(), Component.translatable(key),
                List.of(how == Run.Outcome.WIPED ? Component.translatable("killclaude.run.killed.by", EnemyEntities.KEEPER.get().getDescription())
                        : Component.translatable(key + ".sub"))));
        ended = player.getUUID();
        endedFor = PAGE_AFTER;
        endedHow = how;
    }

    private static void page(ServerPlayer player) {
        Component title = Component.translatable("killclaude.results.title", Component.translatable("killclaude.results." + endedHow.name().toLowerCase(java.util.Locale.ROOT)), Component.translatable("killclaude.map.terraces"));
        KcNetwork.sendToPlayer(player, new RunScreenPayload(RunScreenPayload.Kind.RESULTS, endedHow.ordinal(), title, List.of(
                Component.translatable("killclaude.results.line", "23:41", 2, 14, 187, 9), Component.translatable("killclaude.results.seed", "1234"))));
    }

    /** Into a ghost and back. In a run only going down does it. */
    private static void ghost(ServerPlayer player) {
        if (ghost != null) {
            ghost = null;
            player.setGameMode(GameType.CREATIVE);
            HudFeed.EXTRA_PARTY.removeIf(member -> member.id().equals(player.getUUID()));
            return;
        }
        ghost = player.getUUID();
        if (HudFeed.EXTRA_PARTY.isEmpty()) members(false);
        HudFeed.EXTRA_PARTY.add(new HudPayload.Member(player.getUUID(), player.getGameProfile().getName(), 0, 20, true));
        player.setGameMode(GameType.SPECTATOR);
        KcNetwork.sendToPlayer(player, new RunScreenPayload(RunScreenPayload.Kind.DOWN, 0, Component.translatable("killclaude.run.ghost"), List.of(Component.translatable("killclaude.run.ghost.sub"))));
    }

    private static void clearTexts() {
        for (BlockPos at : TEXTS) if (textLevel.getBlockState(at).is(TextModule.BLOCK.get())) textLevel.removeBlock(at, false);
        TEXTS.clear();
        textLevel = null;
    }

    private static void proc(ServerPlayer player, Passive passive) {
        KcNetwork.sendToPlayer(player, new ProcPayload(passive.ordinal()));
    }

    private static ServerBossEvent bar(ServerPlayer player, Component name, BossEvent.BossBarOverlay overlay) {
        ServerBossEvent bar = new ServerBossEvent(name, BossEvent.BossBarColor.WHITE, overlay);
        bar.addPlayer(player);
        return bar;
    }

    /** Press Escape to see it. With the button Party it is the one for friends. */
    private static RunStatusPayload status() {
        goalAt = -1;
        return status(Component.translatable("killclaude.pause.next.monument"));
    }

    /**
     * Every goal a branch has written for its steps, in the order they are played (docs/HUD_AND_UI.md §2u). Building the levels to read
     * their steps takes a moment the first time.
     */
    private static List<Component> goals() {
        if (GOALS.isEmpty()) {
            List<Site> sites = new ArrayList<>();
            for (String id : Layers.maps()) sites.add(Levels.get(id).join());
            for (Wings.Wing wing : Wings.all()) if (wing.level() != null && !wing.made()) sites.add(wing.level().get());
            for (Site site : sites) for (Hints hints : site.hints.values()) for (Hints.Step step : hints.steps()) {
                String key = Hints.goalKey(hints.place, step.id());
                if (Language.getInstance().has(key)) GOALS.add(Component.translatable(key, "2"));
            }
            if (GOALS.isEmpty()) GOALS.add(Component.translatable("killclaude.pause.next.wool"));
        }
        return GOALS;
    }

    private static RunStatusPayload status(Component next) {
        RunStatusPayload.Wool[] wools = {RunStatusPayload.Wool.PLACED, RunStatusPayload.Wool.YOURS, RunStatusPayload.Wool.THERE};
        List<Wings.Wing> wings = Layers.get("terraces").branches();
        List<RunStatusPayload.Branch> branches = new ArrayList<>();
        for (int i = 0; i < wools.length; i++) branches.add(new RunStatusPayload.Branch(wings.get(i).title(), wools[i]));
        return new RunStatusPayload(Layers.get("terraces").title(), 1, Temperature.WARM.brief(), List.of(com.killclaude.run.RunModifier.GREED.id()), 14 * 60 * 20, branches, Optional.of(next));
    }

    private static void drop(@Nullable ServerBossEvent bar) {
        if (bar != null) bar.removeAllPlayers();
    }

    private static void party(boolean down) {
        HudFeed.EXTRA_PARTY.clear();
        HudFeed.EXTRA_BUILDS.clear();
        partyAge = 0;
        members(down);
        HudFeed.EXTRA_BUILDS.add(build(0, 57, List.of(KitRegistry.BLADE.get()), Passive.LOW_LATENCY, 3, Passive.AUTOCOMPLETE, 2, Passive.LAZY_LOADING, 2,
                Passive.ZERO_SHOT, 1, Passive.CHECKSUM_RING, 1, Passive.AIR_GAP, 2));
        HudFeed.EXTRA_BUILDS.add(build(1, 12, List.of(ItemModule.HOOKSHOT.get()), Passive.STACK_TRACE, 4, Passive.HEADROOM, 2, Passive.WARM_CACHE, 1,
                Passive.GRADIENT_DESCENT, 1));
        HudFeed.EXTRA_BUILDS.add(build(2, 31, List.of(), Passive.HEARTBEAT_PENDANT, 1, Passive.FINE_TUNE, 2));
    }

    private static boolean thirdDown;

    private static void members(boolean down) {
        thirdDown = down;
        // The second one's health goes up and down, to see the bar turn red.
        float health = 11 + 9 * (float) Math.sin(partyAge / 30.0);
        HudFeed.EXTRA_PARTY.clear();
        HudFeed.EXTRA_PARTY.add(new HudPayload.Member(FRIENDS[0], "mira", 16, 20, false));
        HudFeed.EXTRA_PARTY.add(new HudPayload.Member(FRIENDS[1], "tobes", Math.max(1, Math.round(health)), 24, false));
        HudFeed.EXTRA_PARTY.add(new HudPayload.Member(FRIENDS[2], "junowithalongname", down ? 0 : 20, 20, down));
        if (ghost != null) HudFeed.EXTRA_PARTY.add(new HudPayload.Member(ghost, "you", 0, 20, true));
    }

    /** @param passives each followed by how many */
    private static BuildsPayload.Build build(int friend, int tokens, List<Item> gear, Object... passives) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < passives.length; i += 2) stacks.add(new ItemStack(ItemModule.item((Passive) passives[i]), (Integer) passives[i + 1]));
        return new BuildsPayload.Build(FRIENDS[friend], tokens, gear.stream().map(ItemStack::new).toList(), stacks);
    }

    private static void clear() {
        clearTexts();
        drop(boss);
        drop(wave);
        boss = wave = null;
        flood = 0;
        flooded = null;
        goalAt = -1;
        offerLeft = endedFor = 0;
        // The banner goes with the next tick, and the ghost stands up.
        cleared = true;
        HudFeed.clearExtras();
    }

    private static void tick(ServerTickEvent.Post event) {
        if (!HudFeed.EXTRA_PARTY.isEmpty() && ++partyAge % 5 == 0) members(thirdDown);
        if (offerLeft > 0 && event.getServer().getPlayerList().getPlayer(offered) instanceof ServerPlayer player) {
            offerLeft -= 1;
            if (offerLeft % 10 == 0) KcNetwork.sendToPlayer(player, offerLeft == 0 ? OfferPayload.NONE : new OfferPayload(true, Component.translatable("killclaude.director.note.last_bet.head"),
                    Component.translatable("killclaude.director.note.last_bet"), offerLeft, OFFER_TICKS, 1, 3));
        }
        if (cleared) {
            cleared = false;
            if (event.getServer().getPlayerList().getPlayer(ended) instanceof ServerPlayer player) {
                KcNetwork.sendToPlayer(player, new RunScreenPayload(RunScreenPayload.Kind.RESULTS, Run.Outcome.LEFT.ordinal(), Component.empty(), List.of()));
                KcNetwork.sendToPlayer(player, OfferPayload.NONE);
            }
            if (ghost != null && event.getServer().getPlayerList().getPlayer(ghost) instanceof ServerPlayer player) ghost(player);
            ended = null;
        }
        if (endedFor > 0 && --endedFor == 0 && event.getServer().getPlayerList().getPlayer(ended) instanceof ServerPlayer player) page(player);
        if (flood > 0) flood--;
        if (flood > 0 && event.getServer().getPlayerList().getPlayer(flooded) instanceof ServerPlayer player) {
            FLOOD.forEach((passive, every) -> {
                if (flood % every == 0) proc(player, passive);
            });
        }
        if (boss != null) {
            float left = 1 - ++bossAge / (float) BOSS_TICKS;
            if (left < 0) {
                drop(boss);
                boss = null;
            } else {
                boss.setProgress(left);
                HudFeed.fight(event.getServer(), new HudPayload.Fight(boss.getId(), true, 1, 3, 0, 0));
            }
        }
        if (wave != null) {
            int step = ++waveAge / WAVE_TICKS, round = step / WAVE_SIZE + 1;
            if (round > WAVES) {
                drop(wave);
                wave = null;
            } else {
                wave.setName(Component.translatable("killclaude.run.wave", round, WAVES));
                HudFeed.fight(event.getServer(), new HudPayload.Fight(wave.getId(), false, round, WAVES, WAVE_SIZE - step % WAVE_SIZE, WAVE_SIZE));
            }
        }
    }
}
