package com.killclaude.ai;

import org.jetbrains.annotations.Nullable;

/**
 * Why he is asked: for a plan, because a player spoke to him, or because something just happened that is worth a word.
 *
 * @param who  the speaker's tag, or empty
 * @param said what they typed: untrusted, already cut and on one line. For a remark, what happened, in our words
 * @param about what kind of moment a remark is about, otherwise null
 */
public record Ask(Kind kind, String who, String said, Happening.@Nullable Kind about) {
    public enum Kind { PLAN, TALK, REMARK }

    public static final Ask PLAN = new Ask(Kind.PLAN, "", "", null);

    /** A player said this to him. */
    public Ask(String who, String said) {
        this(Kind.TALK, who, said, null);
    }

    static Ask remark(Happening now) {
        return new Ask(Kind.REMARK, now.who(), now.text(), now.kind());
    }

    public boolean isPlan() {
        return kind == Kind.PLAN;
    }

    public boolean isTalk() {
        return kind == Kind.TALK;
    }
}
