package com.killclaude.talk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Where the boxes of people who talk at the same time hang on the screen. The newest line is over its speaker's head; an older
 * one makes room: upwards, as in a chat, or to the side where the screen ends. No Minecraft in here, so it can be tested.
 */
public final class BubbleLayout {
    private BubbleLayout() {}

    /** Free space between two boxes. */
    private static final float GAP = 0.02f;
    /** How much of half its width a box goes aside at most to get past the player: so far its point still reaches the speaker. */
    private static final float ASIDE = 0.8f;

    /**
     * In shares of the distance to the screen, as a field of view is measured: x to the right and y up from the middle.
     *
     * @param x     the box's middle
     * @param y     its lower edge
     * @param began when its line began: the later, the newer
     */
    public record Box(float x, float y, float halfWide, float high, double began) {
        Box at(float x, float y) {
            return new Box(x, y, halfWide, high, began);
        }

        public boolean meets(Box o) {
            return Math.abs(x - o.x) < halfWide + o.halfWide && y < o.y + o.high && o.y < y + high;
        }
    }

    /**
     * @param fixed    what nobody may cover or be covered by and never moves: the player, seen from behind
     * @param halfWide how far the screen reaches from its middle to the side
     * @param halfHigh and up
     * @return the same boxes in the same order, where they should hang
     */
    public static List<Box> place(List<Box> boxes, List<Box> fixed, float halfWide, float halfHigh) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < boxes.size(); i++) order.add(i);
        order.sort(Comparator.comparingDouble(i -> -boxes.get(i).began()));
        List<Box> out = new ArrayList<>(boxes), placed = new ArrayList<>(fixed);
        for (int i : order) {
            Box box = past(onScreen(boxes.get(i), halfWide, halfHigh), fixed, halfWide), best = free(box, placed, 0);
            if (best.y + best.high > halfHigh) {
                Box left = free(box, placed, -1), right = free(box, placed, 1);
                boolean leftFits = left.x - left.halfWide >= -halfWide, rightFits = right.x + right.halfWide <= halfWide;
                if (leftFits && (!rightFits || box.x - left.x <= right.x - box.x)) best = left;
                else if (rightFits) best = right;
            }
            placed.add(best);
            out.set(i, best);
        }
        return out;
    }

    /** For somebody close by, whose head is near the edge of the picture. Whoever isn't in it at all keeps their box where it is. */
    private static Box onScreen(Box box, float halfWide, float halfHigh) {
        if (Math.abs(box.x) > halfWide || Math.abs(box.y) > halfHigh) return box;
        float x = box.halfWide > halfWide ? 0 : Math.clamp(box.x, box.halfWide - halfWide, halfWide - box.halfWide);
        return box.at(x, Math.max(-halfHigh, Math.min(box.y, halfHigh - box.high)));
    }

    /** The shortest way out from behind the player: a little aside, or over their head. */
    private static Box past(Box box, List<Box> fixed, float halfWide) {
        Box best = free(box, fixed, 0);
        for (int side : new int[] {-1, 1}) {
            Box aside = free(box, fixed, side);
            float far = Math.abs(aside.x - box.x);
            if (far <= box.halfWide * ASIDE && Math.abs(aside.x) + box.halfWide <= halfWide && far < Math.abs(best.x - box.x) + best.y - box.y) best = aside;
        }
        return best;
    }

    /** As far as it takes to touch nobody. @param side -1 to the left, 1 to the right, 0 up */
    private static Box free(Box box, List<Box> placed, int side) {
        // Every step clears one of them for good.
        for (int i = 0; i < placed.size(); i++) {
            Box now = box;
            Box in = placed.stream().filter(now::meets).findFirst().orElse(null);
            if (in == null) break;
            box = side == 0 ? box.at(box.x, in.y + in.high + GAP) : box.at(in.x + side * (in.halfWide + box.halfWide + GAP), box.y);
        }
        return box;
    }
}
