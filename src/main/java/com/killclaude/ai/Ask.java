package com.killclaude.ai;

/**
 * Why he is asked. Either for a plan, or because a player spoke to him.
 *
 * @param who  the speaker's tag, or empty for a plan
 * @param said what they typed: untrusted, already cut and on one line
 */
public record Ask(String who, String said) {
    public static final Ask PLAN = new Ask("", "");

    public boolean isPlan() {
        return who.isEmpty();
    }
}
