package com.killclaude.combat.melee.kit;

import java.util.Map;
import java.util.function.BiFunction;
import org.jetbrains.annotations.Nullable;

/**
 * The drawings of the weapons that are older than the kit and have no {@link MeleeWeapon} to hold them (docs/m1b/melee/restyle.md).
 * Effects name them "<weapon id>:<drawing>".
 */
public final class OldArt {
    private OldArt() {}

    private static final Map<String, PixelArt> ART = Map.ofEntries(
            Map.entry("singularity:maw", maw(56)),
            Map.entry("singularity:sun", sun(31)),
            Map.entry("singularity:blade", new PixelArt(
                    "....c....", "...cbc...", "...cbc...", "..cbkbc..", "..cbkbc..", "..cbkbc..", "..cbkbc..", "..cbkbc..",
                    "..cbkbc..", "..cbkbc..", "..cbkbc..", "..cbkbc..", "..cbkbc..", "..cbkbc..", "..cbkbc..", "..cbkbc..",
                    "cccbkbccc", "cbbkkkbbc", "k..kbk..k", "...kbk...", "...kbk...", "...cbc...", "....c....")),
            Map.entry("hard_fork:tine", new PixelArt(
                    "..c.....c.....c..", ".cbc...cwc...cbc.", ".cbc...cbc...cbc.", ".ebe...cbc...ebe.", ".ebe...cbc...ebe.",
                    ".ebe...cbc...ebe.", ".ebe...cbc...ebe.", ".ebbe..cbc..ebbe.", "..ebbe.cbc.ebbe..", "...ebbecbcebbe...",
                    "....ebbcwcbbe....", ".....eecwcee.....", ".......cbc.......", ".......ebe.......", ".......cbc.......",
                    ".......ebe.......", ".......ebe.......", ".......cbc.......", ".......ebe.......", ".......ebe.......",
                    ".......ebe.......", "........e........")),
            Map.entry("reply_all:mail", new PixelArt(
                    "eeeeeeeeeee", "eewwwwwwwee", "ewewwwwwewe", "ewwewwwewwe", "ewwweeewwwe", "ewwbwwwbwwe", "ewbwwwwwbwe", "eeeeeeeeeee")),
            Map.entry("reply_all:at", at(48)),
            Map.entry("git_pull:hook", new PixelArt(
                    "....cc...", "....bb...", "....bb...", "....bb...", "....bbe..", "c...bbe..", "cb..bbe..", ".bbbbee..", "..eeee...")),
            Map.entry("force_quit:window", new PixelArt(
                    "eeeeeeeeeeeeeee", "ebbbbbbbbbbcece", "ebbbbbbbbbbecee", "ebbbbbbbbbbcece", "ekkkkkkkkkkkkke",
                    "ekkwkkkkkkkwkke", "ekkkwkkkkkwkkke", "ekkkkwkkkwkkkke", "ekkkkkwkwkkkkke", "ekkkkkkwkkkkkke",
                    "ekkkkkwkwkkkkke", "ekkkkwkkkwkkkke", "ekkkwkkkkkwkkke", "ekkwkkkkkkkwkke", "eeeeeeeeeeeeeee")),
            Map.entry("ping:ping", new PixelArt(
                    "..ccccccccc..", ".cbbbbbbbbbc.", "cb.........bc", "....ccccc....", "...cbbbbbc...", "..cb.....bc..",
                    ".....ccc.....", "....cbbbc....", ".............", "......w......", ".....wcw.....", "......w......")),
            Map.entry("brute_force:glint", new PixelArt(
                    "....c....", "....b....", "....b....", "...cwc...", "cbbwwwbbc", "...cwc...", "....b....", "....b....", "....c....")),
            // Ban Hammer: the gavel that falls, its head at the foot, and the sign over whoever is banned.
            Map.entry("ban_hammer:gavel", new PixelArt(
                    "......eccce......", ".....ecbbbce.....", "......ekbke......", "......ebcbe......", "......ekbke......", "......ebcbe......",
                    "......ekbke......", "......ebbbe......", "......ebcbe......", "......ebbbe......", ".....ecccce......", ".eee.eeeeee.eee..",
                    "ecceecccccccceecce", "ebbecbbbbbbbbcebbe", "ebbecbbekkebbcebbe", "ebbecbekbbkebcebbe", "ebbecbkbbkbkbcebbe", "ebbecbekkbkebcebbe",
                    "ebbecbbekkebbcebbe", "ebbecbbbbbbbbcebbe", "ekkekkkkkkkkkkekke", ".eee.eeeeeeee.eee.")),
            Map.entry("ban_hammer:banned", new PixelArt(
                    "...eeeee...", "..ebbbbbe..", ".ebbeeebbe.", "ebbbe..ebbe", "ebebbe..ebe", "ebe.ebbe.be", "ebe..ebbebe", "ebbe..ebbbe",
                    ".ebbeeebbe.", "..ebbbbbe..", "...eeeee...")),
            // Legacy Code: the broken old stones that come up out of the floor, their code still lit in the cracks, and the letters that come off them.
            Map.entry("legacy_code:tablet_a", new PixelArt(
                    "....dd.....",
                    "...dggd....",
                    "..dgggdd...",
                    ".dggggggdd.",
                    ".dgcbbgggd.",
                    ".dgbggggd..",
                    ".dgbggdgggd",
                    "ddgbbggdggd",
                    "dggbggcbdgd",
                    "dggbggbgggd",
                    "dggbcgbbggd",
                    ".dgggggbggd",
                    ".dggbbbcgdd",
                    "ddegggggegd",
                    "deebeggeeed",
                    "ddddddddddd")),
            Map.entry("legacy_code:tablet_b", new PixelArt(
                    ".dd........",
                    ".dggd...dd.",
                    ".dgggd.dggd",
                    ".dggggddggd",
                    "..dgcbggggd",
                    "..dggcbgggd",
                    ".dgggcbggd.",
                    ".dggcbggggd",
                    ".dgcbggdggd",
                    "ddggcbgdggd",
                    "dgdggcbggdd",
                    "dggdggcbggd",
                    "dggggggdggd",
                    "degeggggeed",
                    "deeebeebeed",
                    "ddddddddddd")),
            Map.entry("legacy_code:brace", new PixelArt("..cc.", ".cbe.", ".cb..", ".cb..", "cbe..", ".cb..", ".cb..", ".cbe.", "..cc.")),
            Map.entry("legacy_code:zero", new PixelArt(".ccc.", "cbebc", "cbebc", "cbebc", "cbebc", ".ccc.")),
            Map.entry("legacy_code:one", new PixelArt("..c..", ".cb..", "..b..", "..b..", "..b..", ".ccc.")));

    public static @Nullable PixelArt get(String weapon, String name) {
        return ART.get(weapon + ":" + name);
    }

    private static PixelArt draw(int size, BiFunction<Double, Double, Character> at) {
        String[] rows = new String[size];
        for (int y = 0; y < size; y++) {
            StringBuilder row = new StringBuilder(size);
            for (int x = 0; x < size; x++) row.append((char) at.apply((x + 0.5) / size * 2 - 1, (y + 0.5) / size * 2 - 1));
            rows[y] = row.toString();
        }
        return new PixelArt(rows);
    }

    /** Arms that wind into a black middle. Mostly gaps, so it is never a filled circle. */
    private static PixelArt maw(int size) {
        return draw(size, (x, y) -> {
            double r = Math.hypot(x, y), a = Math.atan2(y, x) / (Math.PI * 2);
            if (r < 0.1) return 'k';
            if (r < 0.14) return 'c';
            double arm = a * 6 + r * 2.4, v = arm - Math.floor(arm);
            if (r > 0.82 + 0.18 * Math.abs(Math.sin(Math.floor(arm) * 2.7 + a * 9))) return '.';
            double thick = 0.34 * (1.1 - r);
            if (v < thick) return 'e';
            if (v < thick + 0.09) return 'b';
            if (v > 0.96) return 'c';
            // Splinters on the way in.
            return ((int) (r * 23) + (int) (a * 61)) % 17 == 0 ? 'b' : '.';
        });
    }

    /** A black star with a silver rim and long points. */
    private static PixelArt sun(int size) {
        return draw(size, (x, y) -> {
            double r = Math.hypot(x, y), a = Math.atan2(y, x);
            if (r < 0.46) return 'k';
            if (r < 0.54) return 'c';
            if (r < 0.60) return 'b';
            double point = Math.abs(Math.sin(a * 4));
            return r < 0.62 + 0.38 * Math.pow(1 - point, 3) ? (r < 0.78 ? 'b' : 'e') : '.';
        });
    }

    /** The sign of an address, big: who it goes to is everyone. */
    private static PixelArt at(int size) {
        return draw(size, (x, y) -> {
            double r = Math.hypot(x, y), a = Math.atan2(y, x), inner = Math.hypot(x + 0.04, y);
            boolean outer = r > 0.78 && r < 0.98 && !(a > 0.25 && a < 1.0);
            boolean loop = inner > 0.22 && inner < 0.42;
            boolean stem = x > 0.24 && x < 0.42 && y > -0.42 && y < 0.42 || x >= 0.42 && x < 0.86 && y > 0.3 && y < 0.48 && r > 0.6;
            if (outer) return r < 0.83 ? 'c' : r < 0.93 ? 'b' : 'e';
            if (loop || stem) return inner < 0.27 || x > 0.36 && stem ? 'e' : inner < 0.36 ? 'c' : 'b';
            return '.';
        });
    }
}
