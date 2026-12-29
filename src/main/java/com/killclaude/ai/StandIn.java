package com.killclaude.ai;

import com.killclaude.run.Says.Face;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Plays his part without a model: the same moments and the same cards, picked from the seed, with lines we wrote ({@code killclaude.director.*},
 * and {@code killclaude.director.copy.*} for the voice that isn't his). He answers by the words he finds in what somebody says, and knows the
 * game's own tips, so asking him for help works without a key as well.
 */
public final class StandIn implements Brain {
    /** What somebody may want, by the words in it. The first that fits counts. */
    private static final Map<String, Pattern> WANTS = new LinkedHashMap<>();

    static {
        want("who", "who are you|are you (real|an? (ai|bot|robot))|what are you|who did|who broke|who ruined|gemini|chatgpt|gpt|grok");
        want("fight", "(help|come|can you|why don.?t you|won.?t you) (me |us |you )?(fight|attack|shoot|kill|hit)|fight with (me|us)|do something");
        want("keeper", "keepers?|guardians?|opus");
        want("pet", "pets?|subagents?|haikus?");
        want("sorry", "sorry|my bad|oops|whoops");
        want("thanks", "thanks?|thank you|thx|ty|cheers");
        want("love", "love (you|u)|best friend|you.?re (great|the best|funny|cute)|good (bot|job|claude)|nice one");
        want("hate", "hate|you suck|stupid|dumb|shut up|bad (bot|claude)|annoying|worst|trash");
        want("joke", "joke|make me laugh|funny");
        want("free", "give me|gimme|free|can i have|more tokens|legendary");
        want("how", "how are you|how.?s it going|you ok|are you okay|what.?s wrong");
        want("bye", "bye|gtg|good night|cya|see you");
        want("laugh", "lol|lmao|haha+|hehe+|rofl");
        want("hello", "hi|hello|hey|yo|sup|good (morning|evening)|there");
    }

    private static final Pattern HELP = words("help|stuck|hint|tip|what (do|should|now)|how (do|to|does|can)|where|which way|lost|explain|what does|what is|what.?s (this|that|the)"),
            SHORT = words("heal|healing|health|food|hungry|ammo|bullets|help");

    /**
     * Somebody who is fed up with a puzzle, or asks for a hint without saying whom. In a puzzle that is meant for him, name or no name:
     * it is answered with our own hint, and nothing of it is sent anywhere.
     */
    private static final Pattern GRUMBLE = words("hints?|help|stuck|(too|so|this is|way too) (hard|difficult|confusing)|confus\\w+|(don.?t|dont|do not|can.?t|cant) (get|understand|figure|solve)\\w*"
            + "|no (idea|clue)|what (do|am|are) (i|we) (do|doing|supposed|meant)\\w*|what now|how (do|does|am|are) (i|we|this|that|it)|impossible|makes? no sense|wtf|give up|what is this puzzle");

    /** Whether this asks for help, in so many words or by complaining. */
    static boolean wantsHelp(String said) {
        return HELP.matcher(said).find() || GRUMBLE.matcher(said).find();
    }

    static boolean grumbles(String said) {
        return GRUMBLE.matcher(said).find();
    }

    private static void want(String key, String words) {
        WANTS.put(key, words(words));
    }

    private static Pattern words(String words) {
        return Pattern.compile("\\b(" + words + ")\\b", Pattern.CASE_INSENSITIVE);
    }

    private int asked;
    /** Keys of the lines he has used, so that nothing comes twice before everything has come once. */
    private final Set<String> used = new HashSet<>();

    @Override
    public String name() {
        return "stand-in";
    }

    @Override
    public CompletableFuture<Decision> decide(Situation s, Ask ask) {
        Random random = new Random((s.seed() + 1) * 0x9E3779B97F4A7C15L + asked++ * 0x5DEECE66DL);
        return CompletableFuture.completedFuture(switch (ask.kind()) {
            case PLAN -> plan(s, random);
            case TALK -> answer(s, ask, random);
            case REMARK -> remark(s, ask, random);
        });
    }

    private Decision plan(Situation s, Random random) {
        List<Decision.Play> plays = new ArrayList<>();
        List<Card> cards = new ArrayList<>(s.hand());
        Collections.shuffle(cards, random);
        // Whoever is short of something comes first.
        cards.sort(java.util.Comparator.comparing(c -> !(c == Card.DELIVERY && s.legal().stream().anyMatch(l -> l.card() == c && l.now()))));
        for (Card card : cards) {
            if (plays.size() >= Referee.PLAYS || s.playsLeft() <= plays.size()) break;
            List<Legal> choices = s.legal().stream().filter(l -> l.card() == card).toList();
            if (choices.isEmpty()) continue;
            List<Legal> now = choices.stream().filter(Legal::now).toList();
            Legal legal = pick(now.isEmpty() ? choices : now, random);
            List<Opening> openings = card.openings.stream().filter(o -> o != Opening.NOW && o != Opening.ARRIVE).toList();
            Opening opening = card == Card.DELIVERY ? Opening.LOW : pick(openings, random);
            String line = fresh(s.voice(), "card." + card.id(), name(s, legal.who()), random);
            if (line != null) plays.add(new Decision.Play(opening, card, legal.option(), legal.who(), line));
        }
        return new Decision("", plays, null);
    }

    private Decision answer(Situation s, Ask ask, Random random) {
        String said = ask.said();
        List<Decision.Play> plays = List.of();
        if (SHORT.matcher(said).find()) {
            Legal help = s.legal().stream().filter(l -> l.card() == Card.DELIVERY && l.now() && l.who().equals(ask.who())).findFirst().orElse(null);
            String line = help == null ? null : fresh(s.voice(), "card." + Card.DELIVERY.id(), name(s, ask.who()), random);
            if (line != null) plays = List.of(new Decision.Play(Opening.NOW, Card.DELIVERY, help.option(), help.who(), line));
        }
        String text = null, key = "talk";
        if (wantsHelp(said) && !WANTS.get("fight").matcher(said).find()) {
            // About something they named, or else where they are: the puzzle's hint first, unless a fight has a tip of its own.
            List<String> facts = Facts.about(said);
            Situation.Hint hint = s.hint();
            boolean boss = !s.help().isEmpty() && s.help().getFirst().startsWith("The boss they fight now: ");
            if (hint != null && !boss && (facts.isEmpty() || facts.getFirst().equals(Facts.branch(hint.place())))) facts = List.of(hint.text());
            if (facts.isEmpty()) facts = s.help();
            // Whoever speaks: what he says about the game is right.
            text = facts.isEmpty() ? null : Referee.line(whole(facts.getFirst().replaceFirst("^The boss they fight now: ", "")));
            key = "goal." + (s.bell() ? "bell" : s.wools() >= 2 ? "bell" : s.open().isEmpty() ? "place" : "wool");
        } else {
            for (Map.Entry<String, Pattern> want : WANTS.entrySet()) {
                if (!want.getValue().matcher(said.replaceAll("(?i)claude", "")).find()) continue;
                key = "talk." + want.getKey();
                break;
            }
            if (key.equals("talk") && said.strip().endsWith("?")) key = "talk.question";
        }
        if (text == null) text = fresh(s.voice(), key, name(s, ask.who()), random);
        return new Decision("", plays, text == null ? null : new Decision.Reply(text, face(s, key), Gesture.NONE));
    }

    private Decision remark(Situation s, Ask ask, Random random) {
        Happening.Kind kind = ask.about();
        String text = null;
        // Every other time about this world of his.
        if (kind != null && random.nextBoolean()) text = fresh(s.voice(), "on." + kind.id() + "." + s.map(), name(s, ask.who()), random);
        if (kind != null && text == null) text = fresh(s.voice(), "on." + kind.id(), name(s, ask.who()), random);
        if (text == null) return Decision.NOTHING;
        Gesture gesture = s.voice() == Act.Voice.COPY ? Gesture.NONE : switch (kind) {
            case WOOL, UNHURT, BET_WON -> Gesture.CHEER;
            case BOWED -> Gesture.COOKIE;
            case QUIET -> random.nextInt(3) == 0 ? Gesture.POINT : Gesture.NONE;
            default -> Gesture.NONE;
        };
        return new Decision("", List.of(), new Decision.Reply(text, face(s, kind.id()), gesture));
    }

    private static Face face(Situation s, String about) {
        if (s.voice() == Act.Voice.COPY) return Face.SMUG;
        return switch (about) {
            case "low", "spared", "stuck", "left", "mountain" -> Face.WORRIED;
            case "down", "wiped", "talk.hate", "talk.bye", "let_go" -> Face.SAD;
            case "wool", "won", "back", "unhurt", "streak", "bell", "bet_won", "rival_down", "bowed", "talk.love", "talk.thanks", "talk.laugh", "talk.joke" -> Face.DELIGHTED;
            case "bet_lost" -> Face.SMUG;
            default -> Face.SMILE;
        };
    }

    private static String name(Situation s, String tag) {
        return s.people().stream().filter(p -> p.tag().equals(tag)).map(Situation.Person::name).findFirst().orElse("everybody");
    }

    private static String base(Act.Voice voice, String key) {
        return "killclaude.director." + (voice == Act.Voice.COPY ? "copy." : "") + key + ".";
    }

    private static List<String> keys(Act.Voice voice, String key) {
        List<String> out = new ArrayList<>();
        while (Language.getInstance().has(base(voice, key) + (out.size() + 1))) out.add(base(voice, key) + (out.size() + 1));
        return out;
    }

    /** One of the lines numbered from 1 under this key, or null if there are none. */
    static @Nullable String say(Act.Voice voice, String key, String name, Random random) {
        List<String> all = keys(voice, key);
        return all.isEmpty() ? null : Component.translatable(pick(all, random), name).getString();
    }

    /** The same, but one he hasn't used yet while there is one. */
    @Nullable String fresh(Act.Voice voice, String key, String name, Random random) {
        List<String> all = keys(voice, key);
        if (all.isEmpty()) return null;
        List<String> left = all.stream().filter(k -> !used.contains(k)).toList();
        if (left.isEmpty()) {
            all.forEach(used::remove);
            left = all;
        }
        String chosen = pick(left, random);
        used.add(chosen);
        return Component.translatable(chosen, name).getString();
    }

    private static <T> T pick(List<T> list, Random random) {
        return list.get(random.nextInt(list.size()));
    }

    /** What he says in the hub, where there is no run to speak of. */
    @Nullable String chat(String said, String name) {
        Random random = new Random(asked++ * 0x5DEECE66DL + said.hashCode());
        List<String> facts = Facts.about(said);
        if (!facts.isEmpty()) {
            String line = Referee.line(whole(facts.getFirst()));
            if (line != null) return line;
        }
        String key = said.strip().endsWith("?") ? "talk.question" : "talk";
        for (Map.Entry<String, Pattern> want : WANTS.entrySet()) {
            if (!want.getValue().matcher(said.replaceAll("(?i)claude", "")).find()) continue;
            key = "talk." + want.getKey();
            break;
        }
        return fresh(Act.Voice.CLAUDE, key, name, random);
    }

    /** As many whole sentences as fit in a line. */
    static String whole(String text) {
        int end = text.length() <= Referee.LINE ? -1 : Math.max(text.lastIndexOf(". ", Referee.LINE - 1), text.lastIndexOf("! ", Referee.LINE - 1));
        return end < 0 ? text : text.substring(0, end + 1);
    }
}
