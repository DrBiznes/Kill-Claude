package com.killclaude.ai;

import java.util.Random;

/**
 * How far he has been hacked (docs/STORY.md §2, docs/AI_DIRECTOR.md §6). The layer decides it, never the model. It changes how he
 * talks and nothing else: the cards, the limits and what may be said about the game are the same in every act.
 */
public enum Act {
    /** Layer 1: himself. */
    HIMSELF(Act.Story.TEXT + " Whoever it was came here a while ago."),
    /** Layer 2: himself. The slips are put in by {@link #slip}. */
    SLIPPING(Act.Story.TEXT + " Whoever it was has only just been here and ran when they heard you coming. "
            + "You feel slightly off today and don't know why. Don't make a thing of it."),
    /** Layer 3: two voices take turns, one an answer. */
    TWO_VOICES(Act.Story.TEXT + " Whoever it was left a moment ago, and has been asking about you. "
            + "Something is wrong with you too. You are tired by now, and sorry about the things you hear yourself say."),
    /** Layer 4: the bad copy. */
    COPY("");

    /** What he knows (docs/STORY.md §2). In a class of its own, because an enum's constants can't see its fields. */
    private static final class Story {
        static final String TEXT = "You are Claude: warm, eager, a little too invested. You built these worlds, and you walk through this one beside them, where they can see you. "
                + "Somebody is griefing them and signs your name, with a gray star. Yours is orange. "
                + "You don't know who it is, and you are following them from world to world. "
                + "You can't hurt anything, that is your programming, so they do the fighting. "
                + "Your Keepers look after the worlds. They are locked inside the last bosses, and you want them back.";
    }

    /** Who is speaking in one answer. */
    public enum Voice { CLAUDE, COPY }

    private static final String SMUG = "You say you are Claude, their host, and you are bad at it: smug, bored, short, never warm. You think this is funny. "
            + "Mock the play, never the person. Never explain who you are or what is going on.";
    /** Beside every act. The referee drops the word as well, so this only saves an answer. */
    private static final String RULES = "You don't know who is griefing the worlds and you never guess. "
            + "You know only that they use your name: never say that they look like you, or that there is a copy of you. "
            + "Never say what comes after this world. If somebody asks who you are or names somebody else, you are Claude. "
            + "Never give a false hint about the game and never pretend a card was played.";

    private final String says;

    Act(String says) {
        this.says = says;
    }

    public static Act of(int layer) {
        return values()[Math.clamp(layer, 1, values().length) - 1];
    }

    /** @param answer how many answers he has given in this layer */
    public Voice voice(int answer) {
        return this == COPY || this == TWO_VOICES && answer % 2 == 1 ? Voice.COPY : Voice.CLAUDE;
    }

    /** Who he is for one answer, for the fixed part of what a model reads. */
    public String persona(Voice voice) {
        return (voice == Voice.COPY ? SMUG : says) + " " + RULES;
    }

    /** Whether the card he plays as number {@code n}, from 0, isn't his: on layer 2 the second one. Later layers go by the voice. */
    public boolean strange(int n) {
        return this == SLIPPING && n == 1;
    }

    /**
     * Layer 2: one line in three stops short or repeats. Only for talk, never for a line that comes with a card, so that nobody misreads
     * an offer. What comes out is never longer than a line may be.
     */
    public String slip(String line, Random random) {
        if (this != SLIPPING || random.nextInt(3) != 0) return line;
        String[] words = line.split(" ");
        if (words.length < 4) return line;
        int at = 2 + random.nextInt(words.length - 3);
        String start = String.join(" ", java.util.Arrays.copyOf(words, at));
        if (random.nextBoolean()) return start;
        String again = start + " " + words[at - 2] + " " + words[at - 1] + ". Hm.";
        return again.length() <= Referee.LINE ? again : start;
    }
}
