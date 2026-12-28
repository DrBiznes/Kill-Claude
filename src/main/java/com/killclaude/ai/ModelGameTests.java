package com.killclaude.ai;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.killclaude.KillClaude;
import com.killclaude.ai.model.Address;
import com.killclaude.ai.model.Keys;
import com.killclaude.ai.model.Model.Problem;
import com.killclaude.ai.model.Money;
import com.killclaude.ai.model.Paid;
import com.killclaude.ai.model.PretendServer;
import com.killclaude.ai.model.PretendServer.Manner;
import com.killclaude.ai.model.Setup;
import com.killclaude.run.Says;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** The way to a model and back, against {@link PretendServer}: free, and on this machine only. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class ModelGameTests {
    private ModelGameTests() {}

    private static final String BATCH = "model";
    private static final Ask TALK = new Ask("P2", "claude help, says Alex");

    /** In the playground the real wallet stays shut until the switch is pressed, and it is shut again next time. Play money still works. */
    @GameTest(template = "empty", batch = BATCH)
    public static void modelIsOffInThePlayground(GameTestHelper helper) {
        // No prices and no cap in the way, and never a real server.
        int[] sent = {0};
        com.killclaude.ai.model.Model counts = request -> {
            sent[0]++;
            return CompletableFuture.completedFuture(new com.killclaude.ai.model.Model.Answer("{}", null, null, false, ""));
        };
        var request = new com.killclaude.ai.model.Model.Request("test", "", "", "", new JsonObject(), 1, true, java.time.Duration.ofSeconds(1));
        var free = new com.killclaude.ai.model.Prices.Price(0, 0, 0, 0);
        try {
            Paid.world(true);
            helper.assertTrue(Money.host().ask(counts, request, free, 1, 1).join().problem() == Problem.PLAYGROUND && sent[0] == 0, "a call got out of the playground");
            helper.assertTrue(!Directors.real(), "a run would ask the real one");
            Paid.inPlayground();
            helper.assertTrue(Money.host().ask(counts, request, free, 1, 1).join().problem() == Problem.PLAYGROUND && sent[0] == 0, "coming in opened it");
            Money.pretend().ask(counts, request, free, 1, 1).join();
            helper.assertTrue(sent[0] == 1, "the pretend server is shut too");
            Paid.allow(true);
            helper.assertTrue(Paid.allowed(), "the switch does nothing");
            Paid.world(true);
            helper.assertTrue(!Paid.allowed(), "it was still on the next time");
        } finally {
            Paid.world(false);
        }
        helper.assertTrue(Paid.allowed(), "the game itself can't ask");
        helper.succeed();
    }

    /** @param problem null if an answer should come through */
    private static @Nullable Problem expected(Manner manner, Setup.Provider style) {
        return switch (manner) {
            case NORMAL, CHATTY, NO_USAGE, LIMIT_ONCE, OLD -> null;
            case NO_JSON -> Problem.NONSENSE;
            case SLOW -> Problem.SLOW;
            case WRONG_KEY -> Problem.KEY;
            case NO_MONEY -> Problem.BILL;
            case OVERLOADED -> Problem.OVERLOADED;
            case DECLINES -> Problem.DECLINED;
            case CUT_OFF -> Problem.CUT_OFF;
            case WRONG_SHAPE -> style == Setup.Provider.ANTHROPIC ? Problem.CUT_OFF : Problem.DECLINED;
            case REDIRECTS -> Problem.REFUSED;
            case ENDLESS -> Problem.UNREACHABLE;
        };
    }

    private record Try(Manner manner, PretendServer server, Money money, CompletableFuture<Decision> answer) {}

    /** Everything that can go wrong, with both kinds of API at once: the right reason, the right money, and never the key. */
    @GameTest(template = "empty", batch = BATCH)
    public static void modelGoesWrong(GameTestHelper helper) throws IOException {
        Situation s = Directors.example(1, 1, Act.Voice.CLAUDE);
        // All of them ask before anybody is waited for: the slow ones take as long as he is given to answer.
        Map<Setup.Provider, List<Try>> all = new EnumMap<>(Setup.Provider.class);
        for (Setup.Provider style : Setup.Provider.values()) {
            List<Try> tries = new ArrayList<>();
            for (Manner manner : Manner.values()) {
                PretendServer server = new PretendServer(Pretend::answer);
                server.manner = manner;
                Money money = Money.pretend();
                tries.add(new Try(manner, server, money, ModelBrain.pretend(server.address(), style, money).decide(s, TALK)));
            }
            all.put(style, tries);
        }
        for (Setup.Provider style : Setup.Provider.values()) {
            Map<Manner, Double> cost = new EnumMap<>(Manner.class);
            for (Try t : all.get(style)) {
                String what = style + " " + t.manner();
                Problem problem = null;
                try {
                    Decision d = t.answer().join();
                    helper.assertTrue(d.reply() != null && d.reply().text().contains("P2") && d.reply().face() == Says.Face.SMUG, what + " answered " + d);
                } catch (RuntimeException e) {
                    problem = ModelBrain.problem(e);
                    helper.assertTrue(!e.toString().contains("MARKED") && !String.valueOf(e.getCause()).contains("MARKED"), what + " gives the key away");
                }
                helper.assertTrue(problem == expected(t.manner(), style), what + " ended as " + problem);
                if (t.manner() == Manner.REDIRECTS) helper.assertTrue(t.server().got.size() == 1, "the key went where the server pointed");
                cost.put(t.manner(), t.money().run());
                t.server().close();
            }
            // Counted by the server, not counted, and nothing done.
            helper.assertTrue(cost.get(Manner.NORMAL) > 0 && cost.get(Manner.CUT_OFF).equals(cost.get(Manner.NORMAL)), style + " costs " + cost);
            helper.assertTrue(cost.get(Manner.NO_USAGE) > cost.get(Manner.NORMAL) && cost.get(Manner.SLOW).equals(cost.get(Manner.NO_USAGE)), style + " costs " + cost);
            helper.assertTrue(cost.get(Manner.WRONG_KEY) == 0 && cost.get(Manner.OVERLOADED) == 0 && cost.get(Manner.NO_MONEY) == 0, style + " costs " + cost);
        }
        helper.succeed();
    }

    /** What is sent: the fixed part never changes, nobody's name is in it, and nothing the real API would refuse. */
    @GameTest(template = "empty", batch = BATCH)
    public static void modelRequests(GameTestHelper helper) throws IOException {
        try (PretendServer server = new PretendServer(Pretend::answer)) {
            Money money = Money.pretend();
            ModelBrain brain = ModelBrain.pretend(server.address(), Setup.Provider.ANTHROPIC, money);
            Situation one = Directors.example(1, 3, Act.Voice.CLAUDE), two = Directors.example(2, 3, Act.Voice.COPY);
            Decision plan = brain.decide(one, Ask.PLAN).join();
            brain.decide(two, Ask.PLAN).join();
            brain.decide(two, TALK).join();
            Referee.Checked checked = Referee.check(plan, one, Ask.PLAN);
            helper.assertTrue(checked.dropped().isEmpty() && checked.decision().plays().size() == 2, "the plan lost " + checked.dropped());
            JsonObject a = server.got.get(0), b = server.got.get(1), talk = server.got.get(2);
            JsonArray system = a.getAsJsonArray("system");
            helper.assertTrue(system.get(0).equals(b.getAsJsonArray("system").get(0)), "the cached part changes");
            helper.assertTrue(!system.get(1).equals(b.getAsJsonArray("system").get(1)), "both voices are the same");
            helper.assertTrue(system.get(0).getAsJsonObject().getAsJsonObject("cache_control").get("ttl").getAsString().equals("1h"), "nothing is cached");
            helper.assertTrue(a.getAsJsonObject("output_config").equals(b.getAsJsonObject("output_config")), "the schema changes");
            helper.assertTrue(!a.has("thinking") && talk.has("thinking"), "thinking");
            for (JsonObject body : server.got) {
                String all = body.toString();
                helper.assertTrue(!all.contains("Alex") && !all.contains("\"Sam") && !all.toLowerCase(java.util.Locale.ROOT).contains("grok"), "a name was sent");
            }
            // 1000 in, 5000 from the cache, 100 out, twice on Sonnet and once on Haiku.
            double want = 2 * (1000 * 2 + 5000 * 0.1 + 100 * 10) / 1e6 + (1000 * 0.1 + 5000 * 0.01 + 100 * 0.5) / 1e6;
            helper.assertTrue(Math.abs(money.run() - want) < 1e-9 && Math.abs(money.month() - want) < 1e-9, "counted " + money.run() + " instead of " + want);
            helper.assertTrue(one.named("P1, watch p2. P12?").equals("Alex, watch Sam. P12?"), "names: " + one.named("P1, watch p2. P12?"));
        }
        helper.succeed();
    }

    /**
     * He is meant to speak often, so what one word of his costs is held down here. A plan is dear and rare, a remark cheap and frequent.
     * Letters, about four to a token.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void modelPagesStayShort(GameTestHelper helper) throws IOException {
        try (PretendServer server = new PretendServer(Pretend::answer)) {
            server.counts = true;
            ModelBrain brain = ModelBrain.pretend(server.address(), Setup.Provider.ANTHROPIC, Money.pretend());
            Situation s = Directors.example(1, 1, Act.Voice.CLAUDE);
            Map<Ask, Integer> most = Map.of(Ask.PLAN, 7500, TALK, 6000, Directors.exampleMoment(), 4000);
            most.forEach((ask, letters) -> {
                Decision d = brain.decide(s, ask).join();
                Referee.Checked checked = Referee.check(d, s, ask);
                helper.assertTrue(checked.dropped().isEmpty() && (ask.isPlan() || d.reply() != null), ask + " came to " + checked);
                int sent = server.got.getLast().toString().length();
                com.killclaude.KillClaude.LOGGER.info("[director] {}: {} letters sent", ask.kind(), sent);
                helper.assertTrue(sent < letters, ask.kind() + " sends " + sent + " letters");
            });
            com.killclaude.KillClaude.LOGGER.info("[director] costs {}", brain.tally());
            helper.assertTrue(brain.tally().size() == 3 && brain.tally().get(Ask.Kind.REMARK).dollars() * 20 < brain.tally().get(Ask.Kind.PLAN).dollars(), "a remark is no longer cheap: " + brain.tally());
        }
        helper.succeed();
    }

    /** In the hub: one short page, no plan, and an answer that fits over his head. */
    @GameTest(template = "empty", batch = BATCH)
    public static void modelChatsInTheHub(GameTestHelper helper) throws IOException {
        try (PretendServer server = new PretendServer(Pretend::answer)) {
            for (Setup.Provider style : Setup.Provider.values()) {
                ModelBrain brain = ModelBrain.pretend(server.address(), style, Money.pretend());
                String line = brain.chat(HubChat.page("fishing", false, List.of("P1: hi", "you: Hello!"), "what are you doing?")).join();
                helper.assertTrue(line.equals(Referee.line(line)) && line.contains("P1"), style + " came to " + line);
                int sent = server.got.getLast().toString().length();
                helper.assertTrue(sent < 5000, "a word in the hub sends " + sent + " letters");
            }
        }
        for (String said : List.of("hi claude", "who are you?", "asdf", "what now?")) {
            String line = new StandIn().chat(said, "Alex");
            helper.assertTrue(line != null && line.length() <= Referee.LINE, "the stand-in says " + line + " to " + said);
        }
        helper.succeed();
    }

    /** He stops before the cap, also when the answers are still on their way. */
    @GameTest(template = "empty", batch = BATCH)
    public static void modelCap(GameTestHelper helper) throws IOException {
        try (PretendServer server = new PretendServer(Pretend::answer)) {
            // Nobody counts, so every answer costs its worst case.
            server.manner = Manner.NO_USAGE;
            Money money = Money.pretend();
            ModelBrain brain = ModelBrain.pretend(server.address(), Setup.Provider.ANTHROPIC, money);
            Situation s = Directors.example(1, 1, Act.Voice.CLAUDE);
            List<CompletableFuture<Decision>> all = new ArrayList<>();
            for (int i = 0; i < 40; i++) all.add(brain.decide(s, Ask.PLAN));
            int stopped = 0;
            for (CompletableFuture<Decision> f : all) {
                try {
                    f.join();
                } catch (RuntimeException e) {
                    helper.assertTrue(ModelBrain.problem(e) == Problem.CAP, "ended as " + ModelBrain.problem(e));
                    stopped++;
                }
            }
            helper.assertTrue(stopped > 0 && stopped < 40 && server.got.size() == 40 - stopped, stopped + " of 40 stopped, " + server.got.size() + " sent");
            helper.assertTrue(money.run() <= 1 && money.run() > 0.5, "spent " + money.run());
            // Leaving in the middle and coming back is no way round the cap, whatever the save still knows.
            double spent = money.run();
            money.newRun(1);
            helper.assertTrue(money.run() == 0 && money.month() > 0.5, "a new run starts with nothing spent, the month doesn't");
            money.goOn(2, spent);
            helper.assertTrue(money.run() == spent, "a run that goes on forgot what it had spent");
            money.goOn(2, 0);
            helper.assertTrue(money.run() == spent, "an old save made him cheaper");
        }
        helper.succeed();
    }

    /** Models wrap, forget and invent. What can be read is read. */
    @GameTest(template = "empty", batch = BATCH)
    public static void modelAnswersAreReadKindly(GameTestHelper helper) {
        for (String none : new String[] {"", "Hello!", "{", "{}", "{\"a\": 1}", "[1, 2]", "{\"line\": ", "{".repeat(50_000)}) {
            helper.assertTrue(Answers.read(none, TALK) == null && Answers.read(none, Ask.PLAN) == null, "found an answer in " + none.substring(0, Math.min(20, none.length())));
        }
        Decision d = Answers.read("Sure {thing}: {\"line\": \"A } in a \\\"line\\\"\", \"face\": \"SMUG\", \"card\": \"none\", \"who\": 7}", TALK);
        helper.assertTrue(d != null && d.reply().text().equals("A } in a \"line\"") && d.reply().face() == Says.Face.SMUG && d.plays().isEmpty(), "read " + d);
        d = Answers.read("{\"plays\": [{\"card\": \"Dare\", \"opening\": \"door\", \"option\": \"unhurt\", \"who\": \"p1\", \"line\": \"Hi.\"}, 5, null, {}], \"lines\": {\"no\": 1}, \"note\": [1]}", Ask.PLAN);
        helper.assertTrue(d != null && d.plays().size() == 2 && d.note().isEmpty(), "read " + d);
        Referee.Checked checked = Referee.check(d, Directors.example(1, 1, Act.Voice.CLAUDE), Ask.PLAN);
        helper.assertTrue(checked.decision().plays().size() == 1 && checked.dropped().size() == 1, "kept " + checked);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void modelKeysStayHome(GameTestHelper helper) throws IOException {
        String home = System.getProperty("killclaude.dev.home", "");
        helper.assertTrue(!home.isEmpty(), "a test would touch the real key");
        for (String no : new String[] {"", "api.example.com", "http://api.example.com/v1", "http://8.8.8.8/v1", "http://localhost.example.com", "http://10.evil.com", "https://me:pw@example.com",
                "file:///etc/passwd", "ftp://127.0.0.1", "https://example.com/v1?key=1", "http://172.32.0.1", "http://127.evil.com"}) {
            helper.assertTrue(Address.of(no) == null, "would send a key to " + no);
        }
        for (String yes : new String[] {"https://api.example.com/v1/", "http://localhost:11434/v1", "http://127.0.0.1:1234", "http://192.168.1.20:8080/v1", "http://[::1]:80/v1"}) {
            helper.assertTrue(Address.of(yes) != null, "refused " + yes);
        }
        Address one = Address.of("https://one.example.com/v1/chat/completions"), two = Address.of("https://two.example.com/v1");
        helper.assertTrue(one.toString().equals("https://one.example.com/v1") && !one.thisMachine() && Address.of("http://localhost:1").thisMachine(), "address " + one);
        helper.assertTrue(Keys.set(one, " " + PretendServer.KEY + "\n"), "the key wasn't saved");
        helper.assertTrue(Keys.of(one) != null && Keys.of(two) == null && Keys.of(Address.ANTHROPIC) == null, "a key for one server was given to another");
        helper.assertTrue(!Keys.of(one).toString().contains("MARKED") && Keys.of(one).lastFour().equals("…6789"), "shown as " + Keys.of(one).lastFour());
        var file = java.nio.file.Path.of(home, "keys.json");
        helper.assertTrue(java.nio.file.Files.readString(file).contains(PretendServer.KEY), "not in its file");
        if (java.nio.file.Files.getFileStore(file).supportsFileAttributeView("posix")) {
            helper.assertTrue(java.nio.file.attribute.PosixFilePermissions.toString(java.nio.file.Files.getPosixFilePermissions(file)).equals("rw-------"), "others can read it");
        }
        Keys.set(one, "");
        helper.assertTrue(Keys.of(one) == null && !java.nio.file.Files.readString(file).contains("MARKED"), "the key wasn't forgotten");
        helper.succeed();
    }

    /** What the graphs are drawn from: a run that was left is still one run, and one without him leaves nothing. */
    @GameTest(template = "empty", batch = BATCH)
    public static void modelLedger(GameTestHelper helper) {
        com.killclaude.ai.model.LedgerCheck.run(problem -> helper.fail(problem));
        helper.succeed();
    }
}
