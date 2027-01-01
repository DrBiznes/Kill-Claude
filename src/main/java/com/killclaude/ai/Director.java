package com.killclaude.ai;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.killclaude.KillClaude;
import com.killclaude.ai.model.Model;
import com.killclaude.ai.model.Money;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import com.killclaude.rooms.level.Site;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.SayPayload;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.Says;
import com.killclaude.run.save.NotSaved;
import com.killclaude.run.save.SavePart;
import com.killclaude.run.save.Saved;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * He, during one run: says something about what happens, answers whoever talks to him, and plays the cards he chose when the openings
 * come. Never waits for an answer. What a card does once it is played is the {@link Table}'s. Server thread only.
 */
public final class Director implements SavePart {
    /** His part of a saved run. Never the key, and nothing about the connection. */
    static final String PART = "director";
    private static final Gson GSON = new Gson();
    private static final String AGAIN = "he gets a new chance after coming back", BRIEF = "only matters for a few seconds", OWN = "made anew";

    /** How long an answer may take before the stand-in does it. */
    private static final long PLAN_NANOS = 20_000_000_000L, TALK_NANOS = 8_000_000_000L, REMARK_NANOS = 5_000_000_000L;
    /** Failures in a row before he rests, and for how long. */
    private static final int FAILURES = 3;
    private static final long REST_NANOS = 300_000_000_000L;
    /** Between two answers for one player, and how often a model may be asked in a layer, whatever the money says. */
    private static final int TALK_GAP = 3 * 20, TALKS = 60, REMARKS = 70, PLANS = 5;
    /** Before he plans again without a wool, how long they must have done nothing for a quiet moment, and how long after a wool he waits for the next thing. */
    private static final int REPLAN = 6 * 60 * 20, QUIET = 40 * 20, SETTLE = 4 * 20;
    /** Silence before he says something for no reason, and how long he waits for an answer to a question of his. */
    private static final int SILENCE = 95 * 20, LISTENS = 20 * 20;
    /** Ticks each line of a talk with a Keeper keeps the corner quiet, and how long a line in the corner is still being read. */
    private static final int KEEPER = 110, BUBBLE = 60;
    /** What is kept of the talk. */
    private static final int TALK = 12;
    private static final java.util.regex.Pattern YES = java.util.regex.Pattern.compile("(?i)\\b(yes|yeah|yep|yup|ye|y|sure|ok|okay|deal|do it|bring it|lets go|let's go|fine|i'm in|im in)\\b"),
            NO = java.util.regex.Pattern.compile("(?i)\\b(no|nope|nah|n|no thanks|not now|never|pass|skip)\\b");
    /** An event is an opening for this long: they may still be in the air when it happens. */
    private static final int FRESH = 10 * 20;
    private static final int HICCUP = 6 * 20, ASIDE = 50;
    private static final double NEAR = 8, TOGETHER = 32;

    private record Pending(Ask ask, Situation situation, CompletableFuture<Decision> answer, long started, boolean fallback) {}

    @Saved(PART)
    public final Watcher watcher;
    @Saved(PART)
    final Table table;
    /** The one card this run is for, or null. */
    @NotSaved("a run for trying out one card goes on as an ordinary one that only has that card")
    private final @Nullable Card rehearsal;
    @NotSaved("found out again")
    private final @Nullable String why;
    @NotSaved("the run itself")
    private final Run run;
    @NotSaved("given when the run is opened")
    private final int layer;
    @NotSaved("follows from the layer")
    private final Act act;
    @NotSaved("which slip comes next doesn't matter")
    private final java.util.Random slips;
    @NotSaved("the host's choice at the moment")
    private final Brain brain;
    @NotSaved(OWN)
    private final StandIn standIn;
    @NotSaved(BRIEF)
    private final Moments moments = new Moments();
    @Saved(PART)
    private Purse purse;
    /** Null when he only watches. */
    @NotSaved("a file of its own, a new one each time")
    private final @Nullable DirectorLog log;
    @Saved(PART)
    private Decision plan = Decision.NOTHING;
    @Saved(PART)
    private String note = "";
    /** Who made the plan. The same one signs the cards. */
    @Saved(PART)
    private Act.Voice planned = Act.Voice.CLAUDE;
    /** A plan that is still on its way is asked for again. */
    @NotSaved("an answer finds nobody once the run is left")
    private @Nullable Pending planning, talking, remarking;
    @Saved(PART)
    private int plannedAt, lastLine, plans, remarks, talks, played, asked, hiccup;
    /** When to ask for the next plan, or 0. */
    @NotSaved("he plans again when he comes back")
    private int planAt;
    @NotSaved(BRIEF)
    private int aside, lastNews;
    @NotSaved(AGAIN)
    private int failures;
    @NotSaved(AGAIN)
    private long restUntil;
    @NotSaved(AGAIN)
    private boolean resting;
    /** No key, or no money: he doesn't come back until the run is opened again. */
    @NotSaved(AGAIN)
    private boolean gone;
    /** Whether there has been a plan. */
    @Saved(PART)
    private boolean arrived;
    @NotSaved("whoever comes back is told again")
    private boolean noticed;
    /** He and a Keeper are talking until then. */
    @NotSaved("over in seconds")
    private int keeperUntil;
    @Saved(PART)
    private int answers, missed;
    /** What this run had cost when it was left. Only kept in case the model is off for a while. */
    @Saved(PART)
    private double spentBefore;
    /** The run goes on from a save. */
    @NotSaved("true again as soon as he is loaded")
    private boolean loaded;
    @NotSaved(BRIEF)
    private final Map<Opening, Integer> events = new EnumMap<>(Opening.class);
    @NotSaved(BRIEF)
    private final Map<String, Integer> spoke = new HashMap<>();
    /** Whom he asked something, and when: what they say next is for him. */
    @NotSaved(BRIEF)
    private final Map<String, Integer> listens = new HashMap<>();
    /** The last things said, by him and to him. */
    @NotSaved(BRIEF)
    private final List<String> talk = new ArrayList<>();
    /** From when on he may make each gesture again. */
    @NotSaved(BRIEF)
    private final Map<Gesture, Integer> rested = new EnumMap<>(Gesture.class);
    @Saved(PART)
    private final Map<Happening.Kind, Integer> counts = new EnumMap<>(Happening.Kind.class);
    /** Who was given something to trade. */
    @Saved(PART)
    private final Set<UUID> prepared = new TreeSet<>();
    @NotSaved("for the playground's board")
    private List<String> lastPage = List.of();

    /**
     * @param brain null to only watch
     * @param layer whose act he plays
     * @param rehearsal to play this card and no other, as often as possible
     * @param why       what the host hears about why the stand-in directs ({@link Directors#why}), or null
     */
    Director(Run run, @Nullable Brain brain, int layer, @Nullable Card rehearsal, @Nullable String why) {
        this.why = why;
        this.run = run;
        this.layer = layer;
        this.act = Act.of(layer);
        this.slips = new java.util.Random(run.seed() ^ 0x511B5L);
        this.watcher = new Watcher(run);
        this.brain = brain;
        this.standIn = brain instanceof StandIn he ? he : new StandIn();
        this.rehearsal = rehearsal;
        this.purse = rehearsal == null ? new Purse(run.seed()) : new Purse(rehearsal);
        this.table = new Table(run, this::ended);
        this.log = brain == null ? null : new DirectorLog(run.map(), run.seed());
        if (log != null) {
            JsonObject start = DirectorLog.entry("start", 0);
            start.addProperty("map", run.map());
            start.addProperty("seed", run.seed());
            start.addProperty("brain", brain.name());
            log.write(start);
        }
        run.keep(this);
        if (brain != null) run.hears(this::written);
        // After that: a new count would wipe out what a run that goes on, or crosses into its next layer, has already cost.
        if (money() != null && !loaded && run.layer() == 1) money().newRun(run.seed());
    }

    // ---- Leaving a run and coming back -----------------------------------------------------------

    /** The numbers and small things, next to the plan, the purse and what he has seen. */
    record State(int plannedAt, int lastLine, int plans, int remarks, int talks, int played, int asked, int hiccup, boolean arrived, int answers, int missed, String note, @Nullable Act.Voice planned, double spent,
            Map<Happening.Kind, Integer> counts, Set<UUID> prepared) {}

    @Override
    public String id() {
        return PART;
    }

    @Override
    public CompoundTag save(HolderLookup.Provider registries) {
        // An opening he planned for the arrival is over by the time anyone comes back.
        return pack(new State(planning != null ? 0 : plannedAt, lastLine, plans, remarks, talks, played, asked, hiccup, arrived, answers, missed, note, planned, money() == null ? spentBefore : money().run(),
                new EnumMap<>(counts), new TreeSet<>(prepared)), later(plan), purse.saved(table.open()), table.saved(), watcher.saved());
    }

    static CompoundTag pack(State state, Decision plan, Purse.State purse, @Nullable Table.State table, Watcher.State seen) {
        CompoundTag tag = new CompoundTag();
        tag.putString("State", GSON.toJson(state));
        tag.putString("Purse", GSON.toJson(purse));
        if (table != null) tag.putString("Bet", GSON.toJson(table));
        tag.put("Plays", list(plan.plays()));
        // One by one: a long run has more of them than fit in one text.
        tag.put("Happened", list(seen.all()));
        tag.putString("Seen", GSON.toJson(new Watcher.State(seen.players(), seen.taken(), List.of(), seen.wools(), seen.mountains(), seen.bell())));
        return tag;
    }

    private static ListTag list(List<?> things) {
        ListTag out = new ListTag();
        for (Object thing : things) out.add(StringTag.valueOf(GSON.toJson(thing)));
        return out;
    }

    private static <T> List<T> list(CompoundTag tag, String key, Class<T> of) {
        List<T> out = new ArrayList<>();
        for (Tag one : tag.getList(key, Tag.TAG_STRING)) out.add(read(one.getAsString(), of));
        return out;
    }

    private static <T> T read(String json, Class<T> of) {
        return java.util.Objects.requireNonNull(GSON.fromJson(json, of), of.getSimpleName());
    }

    @Override
    public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
        State state = read(tag.getString("State"), State.class);
        Purse newPurse = new Purse(read(tag.getString("Purse"), Purse.State.class));
        Table.State bet = tag.contains("Bet") ? read(tag.getString("Bet"), Table.State.class) : null;
        // What is no longer in the game reads as null.
        List<Decision.Play> plays = list(tag, "Plays", Decision.Play.class).stream().filter(p -> p.card() != null && p.opening() != null).toList();
        Watcher.State s = read(tag.getString("Seen"), Watcher.State.class);
        Watcher.State seen = new Watcher.State(List.copyOf(s.players()), Set.copyOf(s.taken()), list(tag, "Happened", Happening.class), s.wools(), s.mountains(), s.bell());
        Map<Happening.Kind, Integer> newCounts = new EnumMap<>(Happening.Kind.class);
        state.counts.forEach((kind, n) -> {
            if (kind != null) newCounts.put(kind, n);
        });
        Set<UUID> newPrepared = new TreeSet<>(state.prepared);

        watcher.load(seen);
        purse = newPurse;
        table.load(bet);
        plan = new Decision("", plays, null);
        note = String.valueOf(state.note);
        planned = state.planned == null ? Act.Voice.CLAUDE : state.planned;
        plannedAt = state.plannedAt;
        lastLine = state.lastLine;
        plans = state.plans;
        remarks = state.remarks;
        talks = state.talks;
        played = state.played;
        asked = state.asked;
        hiccup = state.hiccup;
        arrived = state.arrived;
        answers = state.answers;
        missed = state.missed;
        counts.putAll(newCounts);
        prepared.addAll(newPrepared);
        spentBefore = state.spent;
        if (money() != null) money().goOn(run.seed(), state.spent);
        loaded = true;
        write("goes on", "from a save");
    }

    /** Everybody hears once where their words go, and the host why it isn't the real one they set up. */
    private void notice() {
        if (why != null) tellHost(Component.translatable("killclaude.director.stand_in." + why));
        // In the ending he is gone, so nothing is sent.
        if (run.stage() || !(brain instanceof ModelBrain model)) return;
        Component text = Component.translatable("killclaude.director.notice", model.provider()).withStyle(ChatFormatting.GRAY);
        run.audience().forEach(p -> p.sendSystemMessage(text));
    }

    /** Only whoever opened the world hears about keys and money. */
    private void tellHost(Component text) {
        // Not the party: nobody is left in it when the run is over.
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (server.isSingleplayerOwner(p.getGameProfile())) p.sendSystemMessage(text.copy().withStyle(ChatFormatting.GRAY));
        }
    }

    /** How many answers came, and how many the stand-in had to give. */
    public int answers() {
        return answers;
    }

    public int missed() {
        return missed;
    }

    public @Nullable Money money() {
        return brain instanceof ModelBrain model ? model.money : null;
    }

    private boolean opening() {
        return run.outcome() == null && run.party().stream().anyMatch(com.killclaude.world.hub.opening.Opening::running);
    }

    /**
     * He is about to say one of his written lines over his head (docs/FOLLOWER.md). Those are free, so he says them whenever nothing
     * better is on its way, and the corner keeps quiet for as long.
     *
     * @return whether he had better not
     */
    boolean noticed(String event) {
        if (run.stage() || brain == null) return false;
        // The talk with a Keeper is theirs, all of it.
        if (event.startsWith("keeper.")) {
            keeperUntil = run.ticks() + KEEPER;
            return false;
        }
        if (opening() || event.equals("after_fight") && (talking != null || remarking != null)) return true;
        if (run.ticks() - lastLine >= BUBBLE) lastLine = run.ticks();
        return false;
    }

    /** What he would read now. */
    public Situation situation() {
        return watcher.situation(layer, act.voice(asked), purse, Moves.find(watcher, purse), note, talk);
    }

    /** The last page he was asked with and what came of it, or empty. */
    public List<String> lastPage() {
        return lastPage;
    }

    public int played() {
        return played;
    }

    void tick() {
        List<Happening> news = watcher.tick();
        if (brain == null) return;
        int now = run.ticks();
        if (planning != null) planning = poll(planning, PLAN_NANOS);
        if (talking != null) talking = poll(talking, TALK_NANOS);
        if (remarking != null) remarking = poll(remarking, REMARK_NANOS);
        table.tick();
        if (!noticed && watcher.knowsEverybody()) {
            noticed = true;
            notice();
        }
        for (Happening happening : news) {
            write("happened", happening.text());
            lastNews = now;
            switch (happening.kind()) {
                case FIGHT_WON -> events.put(Opening.AFTER_FIGHT, now);
                case WOOL -> {
                    events.put(Opening.AFTER_BRANCH, now);
                    planAt = now + SETTLE;
                }
                default -> {}
            }
            moments.add(happening);
            // Layer 1: the only sign that anything is wrong with him.
            if (happening.kind() == Happening.Kind.BELL && act == Act.HIMSELF) hiccup = now + HICCUP;
        }
        // The ending is written, every word of it. It begins with the win of the last layer: he runs ahead then.
        if (run.stage() || run.outcome() != null && run.homeNext()) return;
        // Somebody's first arrival has words of its own. He plans meanwhile, and what he had for the arrival waits.
        if (opening()) {
            events.computeIfPresent(Opening.ARRIVE, (opening, at) -> now);
            think(now);
            return;
        }
        speak(now);
        if (run.outcome() != null) return;
        if (hiccup > 0 && now >= hiccup) {
            hiccup = 0;
            if (!run.finaleStarted()) ours(Act.Voice.CLAUDE, "hiccup", "", Says.Face.WORRIED);
        }
        if (aside > 0 && now >= aside) {
            aside = 0;
            ours(Act.Voice.COPY, "aside", "", Says.Face.SMUG);
        }
        think(now);
        if (now % 20 == 0) {
            if (rehearsal == null) openings();
            else rehearse();
        }
    }

    /** A plan is the dearest thing he asks for: at the start, after each wool, and later only once he has nothing left to play. */
    private void think(int now) {
        // Not before he has seen who is there.
        if (plannedAt == 0 && watcher.knowsEverybody()) planAt = now;
        if (planAt == 0 && plan.plays().isEmpty() && now - plannedAt >= REPLAN && !watcher.fighting() && everyoneOutside()) planAt = now;
        if (planAt == 0 || now < planAt || planning != null) return;
        planAt = 0;
        plannedAt = Math.max(1, now);
        if (run.finaleStarted() || purse.left() <= 0 || plans >= PLANS) return;
        plans++;
        planning = ask(Ask.PLAN);
    }

    /** About the one thing that is worth a word now, if there is one. */
    private void speak(int now) {
        if (talking != null || remarking != null || now < keeperUntil) return;
        boolean over = run.outcome() != null, boss = !over && watcher.fightingABoss();
        if (!over && !boss && !watcher.fighting() && now - Math.max(lastLine, lastNews) >= SILENCE && watcher.knowsEverybody()) {
            lastNews = now;
            moments.add(new Happening(now, Happening.Kind.QUIET, "", "", ""));
        }
        Happening best = moments.next(now, lastLine, boss);
        if (best == null) return;
        Ask ask = Ask.remark(best);
        if (remarks >= REMARKS) {
            remarking = ask(ask, standIn);
            return;
        }
        remarks++;
        remarking = ask(ask);
    }

    void killed(ServerPlayer player, TriggerContext ctx) {
        watcher.killed(player, ctx);
    }

    void hurt(ServerPlayer player) {
        watcher.hurt(player);
        table.hurt(player);
    }

    void used(ServerPlayer player, String id) {
        watcher.used(player, id);
    }

    void told(RunEvent event) {
        watcher.told(event);
    }

    /**
     * Whether this is for him: his name is in it, nobody else is here, or he has just asked this player something. Nothing else that is
     * said in the chat is looked at or kept.
     */
    public boolean meant(ServerPlayer player, String text) {
        String who = watcher.tag(player);
        if (brain == null || who == null || run.stage() || run.claudeGone()) return false;
        return text.toLowerCase(java.util.Locale.ROOT).contains("claude") || run.party().size() == 1 || run.ticks() - listens.getOrDefault(who, -LISTENS) < LISTENS
                || table.note(player) != null && brief(text) && (YES.matcher(text).find() || NO.matcher(text).find()) || grumble(player, text);
    }

    /** Whether they are fed up with the puzzle they stand in, or ask for a hint there. He hears that without his name. */
    private boolean grumble(ServerPlayer player, String text) {
        return StandIn.grumbles(text) && watcher.puzzle(player) != null;
    }

    private boolean named(String who, String text) {
        return text.toLowerCase(java.util.Locale.ROOT).contains("claude") || run.party().size() == 1 || run.ticks() - listens.getOrDefault(who, -LISTENS) < LISTENS;
    }

    private static boolean brief(String text) {
        return text.strip().length() <= 24;
    }

    /** Somebody said something to him. */
    void said(ServerPlayer player, String text) {
        String who = watcher.tag(player);
        int now = run.ticks();
        if (who == null || run.outcome() != null) return;
        // A yes to the note in front of them is as good as using it.
        if (table.note(player) != null && brief(text)) {
            boolean yes = YES.matcher(text).find(), no = NO.matcher(text).find();
            if (yes != no) {
                if (yes) table.use(player);
                else table.refuse(player);
                return;
            }
        }
        if (talking != null || now - spoke.getOrDefault(who, -TALK_GAP) < TALK_GAP) return;
        spoke.put(who, now);
        // Only what is said to him is sent or kept. A grumble that didn't name him gets our own hint, and the page never holds it.
        boolean unnamed = !named(who, text);
        listens.remove(who);
        Ask ask = new Ask(who, Referee.plain(text, Referee.SAID));
        if (ask.said().isEmpty()) return;
        watcher.asks(who, StandIn.wantsHelp(ask.said()));
        if (unnamed) {
            talking = ask(ask, standIn);
            remember(who + ": asked for a hint");
            return;
        }
        if (talks++ < TALKS) {
            talking = ask(ask);
            if (!talking.fallback) {
                SayPayload thinks = SayPayload.thinking(talking.situation.voice() == Act.Voice.COPY);
                run.party().forEach(p -> KcNetwork.sendToPlayer(p, thinks));
            }
        } else talking = ask(ask, standIn);
        remember(who + ": " + ask.said());
    }

    /** The run is over. An answer that is still on its way finds nobody. */
    void end() {
        table.clear();
        planning = null;
        talking = null;
        remarking = null;
        plan = Decision.NOTHING;
        write("end", String.valueOf(run.outcome()));
        Money money = money();
        if (money == null) return;
        ((ModelBrain) brain).tally().forEach((kind, tally) -> write("tokens", kind.name().toLowerCase(java.util.Locale.ROOT) + ": " + tally));
        write("cost", Money.text(money.run()) + ", " + missed + " of " + answers + " answers from the stand-in");
        // Once, when the run is over. Each layer is a run of its own in here, and the count goes on into the next one.
        if (answers > 0 && run.outcome() != Run.Outcome.NEXT) tellHost(Component.translatable("killclaude.director.cost", Money.text(money.run()), answers, missed));
    }

    // ---- Asking ----------------------------------------------------------------------------------

    private Pending ask(Ask ask) {
        if (resting && !gone && System.nanoTime() - restUntil >= 0) {
            resting = false;
            failures = 0;
        }
        return ask(ask, resting ? standIn : brain);
    }

    private Pending ask(Ask ask, Brain who) {
        Situation situation = situation();
        // The stand-in jumping in for a failed answer is still the same turn.
        if (who == brain || resting) asked++;
        CompletableFuture<Decision> answer;
        try {
            answer = who.decide(situation, ask);
        } catch (RuntimeException e) {
            answer = CompletableFuture.failedFuture(e);
        }
        if (log != null) {
            JsonObject entry = DirectorLog.entry(ask.kind().name().toLowerCase(java.util.Locale.ROOT), run.ticks());
            entry.addProperty("brain", who.name());
            entry.add("page", DirectorLog.array(situation.lines(ask)));
            log.write(entry);
        }
        return new Pending(ask, situation, answer, System.nanoTime(), who == standIn);
    }

    /** @return what is still being waited for, or null */
    private @Nullable Pending poll(Pending p, long limit) {
        if (!p.answer.isDone()) {
            if (System.nanoTime() - p.started < limit) return p;
            return failed(p, "too slow", Model.Problem.SLOW);
        }
        // Hold a completed chat reply until the Keeper is done. Unfinished calls still time out above.
        if (p == talking && run.ticks() < keeperUntil && !p.answer.isCompletedExceptionally()) return p;
        Decision raw;
        try {
            raw = p.answer.join();
        } catch (RuntimeException e) {
            return failed(p, String.valueOf(e.getCause() == null ? e : e.getCause()), ModelBrain.problem(e));
        }
        Referee.Checked checked = Referee.check(raw, p.situation, p.ask);
        Decision d = checked.decision();
        boolean empty = d.plays().isEmpty() && d.reply() == null;
        if (empty && !checked.dropped().isEmpty()) return failed(p, "nothing usable: " + checked.dropped().getFirst(), Model.Problem.NONSENSE);
        if (!p.fallback) {
            failures = 0;
            answers++;
        }
        remember(p, checked);
        if (p.ask.isPlan()) {
            // The first plan is made while they arrive, so that moment lasts until he is done. Later it can't come again.
            if (!arrived) events.put(Opening.ARRIVE, run.ticks());
            plan = arrived ? later(d) : d;
            arrived = true;
            note = d.note();
            planned = p.situation.voice();
        } else {
            answer(d, p);
        }
        return null;
    }

    private static Decision later(Decision d) {
        List<Decision.Play> plays = d.plays().stream().map(p -> p.opening() != Opening.ARRIVE ? p
                : new Decision.Play(Opening.OUTSIDE, p.card(), p.option(), p.who(), p.line())).toList();
        return new Decision(d.note(), plays, d.reply());
    }

    /** This moment goes to the stand-in, which answers at once. */
    private @Nullable Pending failed(Pending p, String why, Model.Problem problem) {
        write("failed", why);
        if (p.fallback) return null;
        answers++;
        missed++;
        failures++;
        if (!resting && (failures >= FAILURES || problem.lasting())) {
            resting = true;
            gone = problem.lasting();
            restUntil = System.nanoTime() + REST_NANOS;
            KillClaude.LOGGER.warn("[director] {} rests after {} failures: {}", brain.name(), failures, why);
            if (brain instanceof ModelBrain) tellHost(Component.translatable("killclaude.director.rests", Component.translatable(problem.key())));
            if (problem == Model.Problem.CAP) ours(act.voice(asked), "tired", "", Says.Face.SAD);
        }
        return ask(p.ask, standIn);
    }

    private void remember(Pending p, Referee.Checked checked) {
        List<String> page = new ArrayList<>(p.situation.lines(p.ask));
        List<String> answer = describe(checked);
        page.addAll(answer);
        lastPage = List.copyOf(page);
        if (log == null) return;
        JsonObject entry = DirectorLog.entry("answer", run.ticks());
        entry.addProperty("millis", (System.nanoTime() - p.started) / 1_000_000);
        entry.add("answer", DirectorLog.array(answer));
        log.write(entry);
    }

    /** An answer in words, and what the referee threw out. */
    public static List<String> describe(Referee.Checked checked) {
        List<String> out = new ArrayList<>();
        out.add("ANSWER");
        Decision d = checked.decision();
        for (Decision.Play play : d.plays()) out.add("  at " + play.opening().id() + ": " + play.card().id() + " " + play.option() + " " + play.who() + ", \"" + play.line() + "\"");
        if (d.reply() != null) out.add("  says: \"" + d.reply().text() + "\"" + (d.reply().gesture() == Gesture.NONE ? "" : ", " + d.reply().gesture().id()));
        for (String why : checked.dropped()) out.add("  DROPPED " + why);
        return out;
    }

    // ---- Speaking --------------------------------------------------------------------------------

    private void answer(Decision d, Pending p) {
        // A passing remark can go stale during the scene. Player replies wait in poll instead.
        if (run.ticks() < keeperUntil) return;
        Ask ask = p.ask;
        Act.Voice voice = p.situation.voice();
        Decision.Reply reply = d.reply();
        if (!d.plays().isEmpty()) {
            Decision.Play play = d.plays().getFirst();
            if (play(play, voice)) return;
            // His words may promise the card that didn't come, so they go too.
            reply = standIn.decide(p.situation, new Ask(ask.who(), "")).join().reply();
        }
        if (reply == null) return;
        boolean copy = voice == Act.Voice.COPY;
        String line = act.slip(reply.text(), slips);
        say(line, reply.face(), copy);
        if (!ask.who().isEmpty() && line.endsWith("?")) listens.put(ask.who(), run.ticks());
        ServerPlayer player = ask.who().isEmpty() ? run.party().stream().filter(q -> !q.isSpectator()).findFirst().orElse(null) : watcher.player(ask.who());
        if (player != null && run.ticks() >= rested.getOrDefault(reply.gesture(), 0) && reply.gesture().make(run, watcher, player)) {
            rested.put(reply.gesture(), run.ticks() + reply.gesture().rest);
            write("gesture", reply.gesture().id() + " " + ask.who());
        }
    }

    /** One of our own lines. */
    private void ours(Act.Voice voice, String key, String name, Says.Face face) {
        String line = standIn.fresh(voice, key, name, slips);
        if (line != null) say(line, face, voice == Act.Voice.COPY);
    }

    /** A line that belongs to a place or a boss was said. He doesn't talk over it, but on layer 3 the other one can't always hold back. */
    private void written(Says says) {
        lastLine = run.ticks();
        remember("you: " + says.text().getString());
        if (act == Act.TWO_VOICES && !says.tip() && !run.stage() && slips.nextInt(3) == 0) aside = run.ticks() + ASIDE;
    }

    private void remember(String said) {
        talk.add(said);
        if (talk.size() > TALK) talk.removeFirst();
    }

    private void say(String line, Says.Face face, boolean copy) {
        lastLine = run.ticks();
        String text = situation().named(line);
        run.say(new Says(Component.literal(text), face, false, copy));
        remember("you: " + text);
        write("said", text);
    }

    // ---- Cards -----------------------------------------------------------------------------------

    private boolean everyoneOutside() {
        return run.building() == null && run.party().stream().allMatch(p -> run.siteOf(p) == run.hub());
    }

    private void openings() {
        if (plan.plays().isEmpty() || !purse.ready(run.ticks()) || watcher.fighting()) return;
        Set<Opening> open = open();
        for (Decision.Play play : plan.plays()) {
            if (open.contains(play.opening()) && play(play, planned)) return;
        }
    }

    private Set<Opening> open() {
        int now = run.ticks();
        Set<Opening> out = EnumSet.noneOf(Opening.class);
        events.forEach((opening, at) -> {
            if (now - at <= FRESH) out.add(opening);
        });
        Happening last = watcher.last();
        if (everyoneOutside() && last != null && now - last.tick() >= QUIET) out.add(Opening.OUTSIDE);
        if (watcher.bellReady()) out.add(Opening.BELL);
        for (ServerPlayer player : run.party()) {
            if (player.isSpectator()) continue;
            if (!Watcher.needs(player).isEmpty()) out.add(Opening.LOW);
            if (run.siteOf(player) != run.hub()) continue;
            if (Moves.chestFor(watcher, player, NEAR, 0) != null) out.add(Opening.CHEST);
            for (Map.Entry<String, String> slot : run.dealt().entrySet()) {
                Site.Arrival gate = run.hub().site.arrivals.get("gate_" + slot.getKey());
                if (gate != null && !run.woolTaken(slot.getValue()) && player.position().closerThan(run.hub().site.world(gate.pos()), NEAR)) out.add(Opening.DOOR);
            }
        }
        return out;
    }

    /** Nobody it touches is in the air, in a fight, or in the middle of a branch's puzzles. */
    private boolean calm(Decision.Play play) {
        if (watcher.fighting()) return false;
        boolean between = play.opening() == Opening.AFTER_FIGHT || play.opening() == Opening.AFTER_BRANCH || play.card() == Card.DELIVERY || rehearsal != null;
        for (ServerPlayer player : run.party()) {
            if (!play.who().equals(Legal.ALL) && !play.who().equals(watcher.tag(player)) || player.isSpectator()) continue;
            if (!player.onGround() || !between && run.siteOf(player) != run.hub()) return false;
        }
        // What everybody is asked, they are asked together.
        if (play.who().equals(Legal.ALL)) {
            List<ServerPlayer> all = run.party().stream().filter(p -> !p.isSpectator()).toList();
            return !all.isEmpty() && all.stream().allMatch(p -> run.siteOf(p) == run.siteOf(all.getFirst()) && p.closerThan(all.getFirst(), TOGETHER));
        }
        return true;
    }

    private String called(String tag) {
        String name = watcher.name(tag);
        return name.isEmpty() ? "everybody" : name;
    }

    /** Puts a card on the table if that is still right. */
    private boolean play(Decision.Play play, Act.Voice voice) {
        if (!purse.ready(run.ticks()) || !calm(play)) return false;
        Legal legal = Referee.still(play, Moves.find(watcher, purse));
        if (legal == null) return false;
        boolean all = legal.who().equals(Legal.ALL);
        List<ServerPlayer> beside = all ? run.party().stream().filter(p -> !p.isSpectator()).toList() : run.party().stream().filter(p -> legal.who().equals(watcher.tag(p))).toList();
        // First, because a crate is done as soon as it is on its way.
        purse.play(legal, run.ticks());
        if (beside.stream().noneMatch(p -> table.put(legal, p))) {
            purse.takeBack();
            return false;
        }
        boolean strange = act.strange(played++);
        List<Decision.Play> rest = new ArrayList<>(plan.plays());
        rest.remove(play);
        plan = new Decision(plan.note(), List.copyOf(rest), null);
        write("played", legal.card().id() + " " + legal.option() + " " + legal.who());
        String other = strange ? standIn.fresh(Act.Voice.COPY, "card." + legal.card().id(), called(legal.who()), slips) : null;
        if (other == null) say(play.line(), voice == Act.Voice.COPY ? Says.Face.SMUG : Says.Face.DELIGHTED, voice == Act.Voice.COPY);
        else {
            say(other, Says.Face.SMUG, true);
            ours(Act.Voice.CLAUDE, "not_mine", "", Says.Face.WORRIED);
        }
        return true;
    }

    /** For the playground: this card, to anyone it can be played to. */
    private void rehearse() {
        if (!purse.ready(run.ticks()) || watcher.fighting()) return;
        run.party().forEach(this::prepare);
        for (Legal legal : Moves.find(watcher, purse)) {
            if (!legal.now() || slips.nextInt(3) == 0) continue;
            Act.Voice voice = act.voice(played);
            String line = standIn.fresh(voice, "card." + legal.card().id(), called(legal.who()), slips);
            if (line != null && play(new Decision.Play(Opening.NOW, legal.card(), legal.option(), legal.who(), line), voice)) return;
        }
    }

    /** Something to trade, or a reason to send a crate. It is all the run's own, so it goes when the run does. */
    private void prepare(ServerPlayer player) {
        if (player.isSpectator()) return;
        if (rehearsal == Card.DELIVERY && Watcher.needs(player).isEmpty()) player.setHealth(player.getMaxHealth() * 0.35f);
        if (rehearsal != Card.SWAP || !prepared.add(player.getUUID())) return;
        for (Passive passive : List.of(Passive.WARM_CACHE, Passive.STACK_TRACE, Passive.AIR_GAP)) player.getInventory().add(new ItemStack(ItemModule.item(passive)));
        WeaponLoot.all().stream().filter(e -> e.tier() == Tier.COMMON && e.kind() == WeaponLoot.Kind.MAGIC).findFirst().ifPresent(e -> player.getInventory().add(e.stack().get()));
    }

    private void ended(Legal card, Table.End how) {
        purse.done(how == Table.End.WON, run.ticks());
        write("ended", card.card().id() + " " + card.option() + " " + card.who() + " " + how);
        Happening.Kind kind = switch (how) {
            case WON -> card.card() == Card.RIVAL ? Happening.Kind.RIVAL_DOWN : card.card() == Card.HOUSE_RULE ? Happening.Kind.RULES_DONE : Happening.Kind.BET_WON;
            case LOST -> Happening.Kind.BET_LOST;
            case LEFT -> Happening.Kind.LET_GO;
            case DONE -> card.card() == Card.SWAP ? Happening.Kind.TRADED : null;
            case OFF -> null;
        };
        if (kind == null) return;
        counts.merge(kind, 1, Integer::sum);
        moments.add(watcher.card(kind, card.who().equals(Legal.ALL) ? "" : card.who(), card.option().replace('_', ' ')));
    }

    /** How often a card has ended this way. */
    public int count(Happening.Kind kind) {
        return counts.getOrDefault(kind, 0);
    }

    /** The card that waits for this player's answer, for their HUD, or null. */
    com.killclaude.net.@Nullable OfferPayload offer(ServerPlayer player) {
        return run.outcome() != null ? null : table.offer(player);
    }

    /** The key for yes or for no, as good as using the note or walking away from it. */
    void answer(ServerPlayer player, boolean yes) {
        if (run.outcome() != null || table.note(player) == null) return;
        if (yes) table.use(player);
        else table.refuse(player);
    }

    /** What this player can click to say yes to a card, or null. */
    public net.minecraft.world.entity.@Nullable Entity note(ServerPlayer player) {
        return table.note(player);
    }

    private void write(String what, String text) {
        if (log == null) return;
        JsonObject entry = DirectorLog.entry(what, run.ticks());
        entry.addProperty("text", text);
        log.write(entry);
    }
}
