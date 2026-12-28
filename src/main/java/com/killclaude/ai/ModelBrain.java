package com.killclaude.ai;

import com.google.gson.JsonObject;
import com.killclaude.ai.model.Address;
import com.killclaude.ai.model.Model;
import com.killclaude.ai.model.Money;
import com.killclaude.ai.model.Prices;
import com.killclaude.ai.model.Setup;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Function;

/** A real model thinks for him. The only {@link Brain} that costs money. A failed answer carries a {@link Model.Failed}. */
public final class ModelBrain implements Brain {
    /** A little less than {@link Director} waits, so that a slow answer is still counted. */
    private static final Duration PLAN = Duration.ofSeconds(19), TALK = Duration.ofMillis(7500), REMARK = Duration.ofMillis(4500);
    /** Far more than a good answer needs: the larger models think first, and that counts. */
    private static final int PLAN_MOST = 3000, TALK_MOST = 800, REMARK_MOST = 400;

    private final Model model;
    private final String planModel, talkModel;
    private final Function<String, Prices.Price> prices;
    private final Setup setup;
    public final Money money;
    /** What this run's calls came to, by kind. */
    private final Map<Ask.Kind, Tally> tally = new EnumMap<>(Ask.Kind.class);

    /** Tokens as the server counted them. */
    public record Tally(int calls, long read, long cached, long wrote, double dollars) {
        Tally and(Model.Usage u, double cost) {
            return new Tally(calls + 1, read + u.in() + u.cacheWrite(), cached + u.cacheRead(), wrote + u.out(), dollars + cost);
        }

        @Override
        public String toString() {
            return calls + " calls, " + read + " tokens read, " + cached + " from the cache, " + wrote + " written, " + Money.text(dollars);
        }
    }

    public Map<Ask.Kind, Tally> tally() {
        synchronized (tally) {
            return new EnumMap<>(tally);
        }
    }

    private ModelBrain(Model model, Setup setup, Money money) {
        this.model = model;
        this.planModel = setup.planModel();
        this.talkModel = setup.talkModel();
        this.prices = setup::price;
        this.setup = setup;
        this.money = money;
    }

    /** With the host's own choices, key and money. Only if they are {@link Setup#complete}. */
    public static ModelBrain host() {
        Setup setup = Setup.get().copy();
        return new ModelBrain(setup.connect(), setup, Money.host());
    }

    /** With a server that only pretends, and play money. */
    public static ModelBrain pretend(Address address, Setup.Provider style, Money money) {
        Setup setup = Setup.pretend(style);
        return new ModelBrain(Setup.pretend(address, style), setup, money);
    }

    /** Whom the pages go to, in words for the players. */
    public String provider() {
        return setup.provider == Setup.Provider.ANTHROPIC ? "Anthropic" : setup.address.strip();
    }

    @Override
    public String name() {
        return planModel.equals(talkModel) ? planModel : planModel + " and " + talkModel;
    }

    @Override
    public CompletableFuture<Decision> decide(Situation situation, Ask ask) {
        Ask.Kind kind = ask.kind();
        String persona = "WHO YOU ARE\n" + Act.of(situation.layer()).persona(situation.voice()), model = ask.isPlan() ? planModel : talkModel;
        Duration within = switch (kind) {
            case PLAN -> PLAN;
            case TALK -> TALK;
            case REMARK -> REMARK;
        };
        int most = switch (kind) {
            case PLAN -> PLAN_MOST;
            case TALK -> TALK_MOST;
            case REMARK -> REMARK_MOST;
        };
        return send(new Model.Request(model, Instructions.fixed(kind), persona, situation.page(ask), Instructions.schema(kind), most, !ask.isPlan(), within)).thenApply(answer -> {
            if (answer.usage() != null) {
                synchronized (tally) {
                    tally.put(kind, tally.getOrDefault(kind, new Tally(0, 0, 0, 0, 0)).and(answer.usage(), prices.apply(model).of(answer.usage())));
                }
            }
            if (answer.problem() != null) throw new CompletionException(new Model.Failed(answer.problem(), answer.detail()));
            Decision decision = Answers.read(answer.text(), ask);
            if (decision == null) throw new CompletionException(new Model.Failed(Model.Problem.NONSENSE, "no answer in it"));
            return decision;
        });
    }

    /** An answer in the hub. The page holds all there is to know there. */
    CompletableFuture<String> chat(String page) {
        String persona = "WHO YOU ARE\n" + Act.HIMSELF.persona(Act.Voice.CLAUDE);
        return send(new Model.Request(talkModel, Instructions.HUB, persona, page, Instructions.REMARK_SCHEMA, REMARK_MOST, true, TALK)).thenApply(answer -> {
            if (answer.problem() != null) throw new CompletionException(new Model.Failed(answer.problem(), answer.detail()));
            Decision decision = Answers.read(answer.text(), Ask.remark(new Happening(0, Happening.Kind.QUIET, "P1", "", "")));
            if (decision == null || decision.reply() == null) throw new CompletionException(new Model.Failed(Model.Problem.NONSENSE, "no answer in it"));
            return decision.reply().text();
        });
    }

    private CompletableFuture<Model.Answer> send(Model.Request request) {
        return money.ask(model, request, prices.apply(request.model()), setup.capRun, setup.capMonth);
    }

    /**
     * For the Test button: he answers a made-up player, and if another model makes the plans, that one says a word too.
     * Usually costs less than a cent with Anthropic's models.
     */
    public CompletableFuture<String> test() {
        Situation example = Directors.example(1, 1, Act.Voice.CLAUDE);
        Ask ask = new Ask("P1", "Claude, are you there?");
        CompletableFuture<String> line = decide(example, ask).thenApply(raw -> {
            Referee.Checked checked = Referee.check(raw, example, ask);
            if (checked.decision().reply() == null) throw new CompletionException(new Model.Failed(Model.Problem.NONSENSE, String.join(", ", checked.dropped())));
            return example.named(checked.decision().reply().text());
        });
        if (planModel.equals(talkModel)) return line;
        JsonObject schema = Instructions.TALK_SCHEMA;
        return line.thenCompose(said -> send(new Model.Request(planModel, "Answer with one JSON object. Put the word ready in line and leave the rest empty.", "", "Are you there?",
                schema, 1000, false, PLAN)).thenApply(answer -> {
            if (answer.problem() != null) throw new CompletionException(new Model.Failed(answer.problem(), planModel + ": " + answer.detail()));
            return said;
        }));
    }

    /** The reason behind a failed answer. */
    public static Model.Problem problem(Throwable e) {
        while (e instanceof CompletionException && e.getCause() != null) e = e.getCause();
        return e instanceof Model.Failed failed ? failed.problem : Model.Problem.NONSENSE;
    }
}
