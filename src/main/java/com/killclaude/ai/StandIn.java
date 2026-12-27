package com.killclaude.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Plays his part without a model: the same cards, picked from the seed, with lines we wrote ({@code killclaude.director.*},
 * and {@code killclaude.director.copy.*} for the voice that isn't his). */
public final class StandIn implements Brain {
    private int asked;

    @Override
    public String name() {
        return "stand-in";
    }

    @Override
    public CompletableFuture<Decision> decide(Situation s, Ask ask) {
        Random random = new Random((s.seed() + 1) * 0x9E3779B97F4A7C15L + asked++ * 0x5DEECE66DL);
        return CompletableFuture.completedFuture(ask.isPlan() ? plan(s, random) : answer(s, ask, random));
    }

    private static Decision plan(Situation s, Random random) {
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
            String line = say(s.voice(), "card." + card.id(), name(s, legal.who()), random);
            if (line != null) plays.add(new Decision.Play(opening, card, legal.option(), legal.who(), line));
        }
        List<Decision.Line> lines = new ArrayList<>();
        for (Happening.Kind kind : List.of(Happening.Kind.FIGHT_WON, Happening.Kind.WOOL, Happening.Kind.BELL, Happening.Kind.WON)) line(lines, s, kind, "", random);
        for (Situation.Person p : s.people()) {
            line(lines, s, Happening.Kind.LOW, p.tag(), random);
            line(lines, s, Happening.Kind.DOWN, p.tag(), random);
        }
        return new Decision("", plays, lines, null);
    }

    private static Decision answer(Situation s, Ask ask, Random random) {
        String said = ask.said().toLowerCase(Locale.ROOT);
        List<Decision.Play> plays = List.of();
        if (said.contains("help") || said.contains("heal") || said.contains("food") || said.contains("ammo") || said.contains("bullets")) {
            Legal help = s.legal().stream().filter(l -> l.card() == Card.DELIVERY && l.now() && l.who().equals(ask.who())).findFirst().orElse(null);
            String line = help == null ? null : say(s.voice(), "card." + Card.DELIVERY.id(), name(s, ask.who()), random);
            if (line != null) plays = List.of(new Decision.Play(Opening.NOW, Card.DELIVERY, help.option(), help.who(), line));
        }
        String text = say(s.voice(), "talk", name(s, ask.who()), random);
        return new Decision("", plays, List.of(), text == null ? null : new Decision.Reply(text, Decision.Face.SMILE));
    }

    private static void line(List<Decision.Line> out, Situation s, Happening.Kind kind, String who, Random random) {
        String text = say(s.voice(), "on." + kind.id(), name(s, who), random);
        if (text != null) out.add(new Decision.Line(kind, who, text));
    }

    private static String name(Situation s, String tag) {
        return s.people().stream().filter(p -> p.tag().equals(tag)).map(Situation.Person::name).findFirst().orElse("everybody");
    }

    /** One of the lines numbered from 1 under this key, or null if there are none. */
    static @Nullable String say(Act.Voice voice, String key, String name, Random random) {
        String base = "killclaude.director." + (voice == Act.Voice.COPY ? "copy." : "") + key + ".";
        int count = 0;
        while (Language.getInstance().has(base + (count + 1))) count++;
        return count == 0 ? null : Component.translatable(base + (1 + random.nextInt(count)), name).getString();
    }

    private static <T> T pick(List<T> list, Random random) {
        return list.get(random.nextInt(list.size()));
    }
}
