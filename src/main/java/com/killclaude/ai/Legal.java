package com.killclaude.ai;

/**
 * One thing he may do, worked out by {@link Moves}. He picks by {@code card}, {@code option} and {@code who}; nothing else he says counts.
 *
 * @param who  a player's tag such as P1, or {@link #ALL}
 * @param now  could happen this second; otherwise only if it comes to that, such as a delivery to someone who is still fine
 * @param pays Tokens it can cost the house, against a limit per player
 * @param says one short sentence for the page and for players
 */
public record Legal(Card card, String option, String who, boolean now, int pays, String says) {
    public static final String ALL = "all";

    boolean is(Decision.Play play) {
        return card == play.card() && option.equals(play.option()) && who.equals(play.who());
    }
}
