package com.killclaude.ai;

import com.killclaude.KillClaude;
import com.killclaude.ai.model.Paid;
import com.killclaude.ai.model.Setup;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.follower.WalkingClaude;
import com.killclaude.net.KcNetwork;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvents;
import com.killclaude.run.RunManager;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.opening.FirstTimes;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Gives every run its {@link Director}, and says who thinks for him. */
public final class Directors {
    private Directors() {}

    /**
     * As the host chose on the Claude page, unless the playground or the robot says otherwise. Until his cards do something (harness §8, D3),
     * a host who hasn't woken him up gets nobody rather than the stand-in.
     */
    public enum Mode {
        PAGE, OFF, STAND_IN, CHAOS, PRETEND;

        public String label() {
            return switch (this) {
                case PAGE -> real() ? "the real one" : "stand-in";
                case PRETEND -> "pretend Claude";
                case OFF -> "off";
                case STAND_IN -> "stand-in";
                case CHAOS -> "nonsense";
            };
        }
    }

    private static Mode mode = start(System.getProperty("killclaude.dev.director", ""));
    /** Whose act he plays, or 0 for the one that belongs to the layer they are on. Only the playground and the robot say otherwise. */
    private static final int LAYER = Math.clamp(Integer.getInteger("killclaude.dev.director.layer", 0), 0, Act.values().length);
    private static int layer = LAYER;
    /** The one card the next run is for, or null. */
    private static @Nullable Card rehearse;
    /** The robot's: every run is for this card. */
    private static final @Nullable Card ALWAYS = Card.byId(System.getProperty("killclaude.dev.director.card", ""));
    private static @Nullable Run run;
    private static @Nullable Director director;

    private static Mode start(String name) {
        for (Mode m : Mode.values()) if (m.name().equalsIgnoreCase(name)) return m;
        return Mode.PAGE;
    }

    /** A utility item did its job: he hears of it. */
    public static void used(ServerPlayer player, String id) {
        if (director != null && run != null && run.has(player)) director.used(player, id);
    }

    public static void init() {
        HubChat.init();
        WalkingClaude.listen((of, event) -> of == run && director != null && director.noticed(event));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> Paid.world(Playground.owns(event.getServer())));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            Paid.world(false);
            rehearse = null;
            layer = LAYER;
            // What the playground's board chose ends with that world.
            mode = start(System.getProperty("killclaude.dev.director", ""));
            run = null;
            director = null;
        });
        NeoForge.EVENT_BUS.addListener((ServerChatEvent event) -> chat(event.getPlayer(), event.getRawText()));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (director == null || !(event.getEntity() instanceof ServerPlayer player) || !director.table.isNote(event.getTarget())) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            director.table.use(player);
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post event) -> {
            if (director != null && event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0) director.hurt(player);
        });
        RunEvents.listen((of, event) -> {
            if (of == run && director != null) director.told(event);
        });
        KcNetwork.onOfferAnswer = (payload, player) -> {
            if (director != null && run != null && run.has(player)) director.answer(player, payload.yes());
        };
        Combat.api().registerTrigger(TriggerType.ON_HIT, ctx -> {
            if (director != null && ctx.owner() instanceof ServerPlayer) director.table.hit(ctx);
        });
        Combat.api().registerTrigger(TriggerType.ON_KILL, ctx -> {
            if (director != null && ctx.owner() instanceof ServerPlayer player && ctx.other() instanceof KcEnemy) director.killed(player, ctx);
        });
    }

    private static void tick() {
        Run now = RunManager.current();
        if (now != run) {
            if (director != null && run != null) director.end();
            run = now;
            // The last one stays readable until the next run starts.
            if (now != null) {
                Card card = ALWAYS != null ? ALWAYS : rehearse;
                Brain brain = card != null ? new StandIn() : brain(now);
                String why = brain instanceof StandIn ? card != null ? "board" : why(mode, Setup.get().on, Setup.get().complete(), Paid.allowed()) : null;
                KillClaude.LOGGER.info("[director] {} directs this run{}", brain == null ? "nobody" : brain.name(), why == null ? "" : " (" + why + ")");
                director = new Director(now, brain, layer > 0 ? layer : now.layer(), card, why);
                rehearse = null;
            }
        }
        if (run != null && director != null) director.tick();
        offers();
    }

    /** Who has his offer in their HUD right now. */
    private static final java.util.Set<java.util.UUID> OFFERED = new java.util.HashSet<>();

    /** Twice a second: the note that waits for a player's answer, for the box in their HUD. One last word when it is gone. */
    private static void offers() {
        if (run == null || director == null) {
            OFFERED.clear();
            return;
        }
        if (run.ticks() % 10 != 0) return;
        for (ServerPlayer player : run.party()) {
            var offer = director.offer(player);
            if (offer != null) {
                OFFERED.add(player.getUUID());
                KcNetwork.sendToPlayer(player, offer);
                FirstTimes.consider(player, FirstTimes.Card.OFFER);
            } else if (OFFERED.remove(player.getUUID())) {
                KcNetwork.sendToPlayer(player, com.killclaude.net.OfferPayload.NONE);
                FirstTimes.dismiss(player, FirstTimes.Card.OFFER);
            }
        }
    }

    /** The next run is for trying out this card: he plays it as often as he can, with our lines. */
    public static void rehearse(Card card) {
        rehearse = card;
    }

    /**
     * Why the stand-in directs, as the end of {@code killclaude.director.stand_in}, or null for a host who never set the real one up:
     * they know no other. In playtest five nobody could tell why he wasn't there.
     */
    static @Nullable String why(Mode mode, boolean on, boolean complete, boolean allowed) {
        if (mode != Mode.PAGE) return "board";
        if (!on) return complete ? "off" : null;
        return !complete ? "not_ready" : allowed ? null : "playground";
    }

    /** Whether a run that starts now asks the host's real model. */
    public static boolean real() {
        return Setup.get().on && Setup.get().complete() && Paid.allowed();
    }

    private static @Nullable Brain brain(Run run) {
        return switch (mode) {
            case PAGE -> real() ? ModelBrain.host() : new StandIn();
            case OFF -> null;
            case STAND_IN -> new StandIn();
            case CHAOS -> new Chaos(run.seed());
            case PRETEND -> Pretend.brain();
        };
    }

    private static void chat(ServerPlayer player, String text) {
        if (run == null || director == null || !run.has(player) || !director.meant(player, text)) return;
        Director to = director;
        player.server.execute(() -> {
            if (director == to && run != null) to.said(player, text);
        });
    }

    public static Mode mode() {
        return mode;
    }

    /** Counts from the next run on. */
    public static void mode(Mode next) {
        mode = next;
    }

    /** Counts from the next run on. */
    public static void nextLayer() {
        layer = (layer + 1) % (Act.values().length + 1);
    }

    /** 0 for whichever layer the run is on. */
    public static int layer() {
        return layer;
    }

    /** The director of this run or the last one, or null. */
    public static @Nullable Director last() {
        return director;
    }

    public static Ask exampleMoment() {
        return Ask.remark(new Happening(14_000, Happening.Kind.LOW, "P2", "greenhouse", ""));
    }

    /** A made-up moment, to try a brain on without playing. */
    public static Situation example(long seed, int layer, Act.Voice voice) {
        Situation.Person one = new Situation.Person("P1", "Alex", 14, 20, 38, List.of("Hot Path", "Blade"), List.of("Air Gap x2", "Headroom"), "70% shots, mostly in the air",
                List.of(), 0, false, Watcher.MAIN_AREA, 2, 1, "Fish Stew (one more Hotfix charge)");
        Situation.Person two = new Situation.Person("P2", "Sam", 6, 20, 12, List.of("Spark Wand", "Frost Wand"), List.of("Warm Cache"), "", List.of("health"), 1, false, Watcher.MAIN_AREA, 0, 0, "");
        List<Legal> legal = List.of(
                new Legal(Card.DARE, "unhurt", "P1", true, 20, "Win the next fight without being hurt, for 20 Tokens."),
                new Legal(Card.DARE, "hurry", "P2", true, 10, "Win the next fight within 45 seconds, for 10 Tokens."),
                new Legal(Card.DELIVERY, "health", "P1", false, 0, "Something that heals."),
                new Legal(Card.DELIVERY, "health", "P2", true, 0, "Something that heals."),
                new Legal(Card.SWAP, "warm_cache_for_stack_trace", "P2", true, 0, "One Warm Cache for Stack Trace, both common."));
        return new Situation(layer, voice, "terraces", seed, 700, 1.3, 1, false, List.of("drop_tower", "load_test"), List.of("greenhouse"), List.of(one, two),
                List.of("P2 went down in greenhouse", "the fight was won (the boss) in greenhouse", "the wool was taken in greenhouse"),
                List.of(Card.DARE, Card.SWAP, Card.DELIVERY), 3, "", legal, "", List.of("you: P2, the Greenhouse bites back.", "P2: i noticed"), List.of(), null);
    }
}
