package com.killclaude.ranch.life;

/** What they play with people: fetch, a toss, and the bodies of Sable to play with (docs/RANCH.md §9). */
final class Games {
    private Games() {}

    static void init() {
        Ideas.group("with_you", "with you", Fetch.IT, new Toss(null), Fling.IT, Swing.Ride.IT, new CrateTower());
    }

    /** What somebody has to do for it, for the playground. */
    static String hint(String idea) {
        return switch (idea) {
            case "fetch" -> "FETCH: right-click the ball to pick it up, right-click again to throw it. Look up a little and it goes farther.";
            case "toss" -> "TOSS: sneak and right-click one of your own pets twice, quickly. It rides over your head. Right-click again and it flies.";
            case "fling" -> "SEESAW: stand on one end of it and wait for the three. It is at the north side of the meadow.";
            case "swing" -> "SWING: walk onto its seat beside them, W swings higher, a jump lets go. They push you too.";
            case "crate_tower" -> "CRATES: walk into the tower, hit it, or throw the ball at it.";
            default -> Rides.hint(idea);
        };
    }
}
