package com.killclaude.ranch.life;

/** A race and the slide from the hayloft (docs/RANCH.md §9). The windmill's sails are blocks of the level and don't turn, so nobody rides it. */
final class Rides {
    private Rides() {}

    static void init() {
        Ideas.group("with_you", "with you", Race.IT, HaySlide.IT);
    }

    /** What somebody has to do for it, for the playground. */
    static String hint(String idea) {
        return switch (idea) {
            case "race" -> "RACE: stand in the blue lane at the west end before the count ends. Sprint round your flag and back.";
            case "hay_slide" -> "HAYLOFT: climb the ladder in the barn (north wall) and right-click the sack at the top of the chute. Sneak gets off.";
            default -> "";
        };
    }
}
