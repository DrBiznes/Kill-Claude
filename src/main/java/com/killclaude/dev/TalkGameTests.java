package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.talk.BubbleLayout;
import com.killclaude.talk.BubbleLayout.Box;
import com.killclaude.talk.Talk;
import java.util.List;
import java.util.Random;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Conversations in boxes (docs/HUD_AND_UI.md §2y). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class TalkGameTests {
    private TalkGameTests() {}

    /** A screen of 16 to 9 at Minecraft's field of view. */
    private static final float WIDE = 1.24f, HIGH = 0.7f;

    /** No two boxes cover each other, the newest stays where its speaker is, and a pair stays on the screen. */
    @GameTest(template = "empty")
    public static void boxesMakeRoom(GameTestHelper helper) {
        Random random = new Random(7);
        for (int i = 0; i < 2000; i++) {
            List<Box> boxes = new java.util.ArrayList<>();
            int people = 2 + i % 3;
            for (int n = 0; n < people; n++) {
                float halfWide = 0.15f + random.nextFloat() * 0.25f, high = 0.15f + random.nextFloat() * 0.2f;
                boxes.add(new Box(random.nextFloat() * 1.2f - 0.6f, random.nextFloat() * 0.5f - 0.2f, halfWide, high, n * 50));
            }
            List<Box> placed = BubbleLayout.place(boxes, List.of(), WIDE, HIGH);
            for (int a = 0; a < people; a++) for (int b = a + 1; b < people; b++) helper.assertTrue(!placed.get(a).meets(placed.get(b)), placed.get(a) + " covers " + placed.get(b));
            helper.assertTrue(Math.abs(placed.getLast().x() - boxes.getLast().x()) < 1e-4, "the newest line is moved away from its speaker");
            if (people == 2) for (Box box : placed)
                helper.assertTrue(box.y() + box.high() <= HIGH + 1e-4 && Math.abs(box.x()) + box.halfWide() <= WIDE + 1e-4, box + " hangs out of the picture");
        }
        helper.succeed();
    }

    /** Seen from behind, nobody's line is hidden by the player's own back. */
    @GameTest(template = "empty")
    public static void boxesClearThePlayer(GameTestHelper helper) {
        Box player = new Box(-0.28f, -0.75f, 0.13f, 0.7f, 0);
        for (float x = -0.9f; x < 0.9f; x += 0.01f) for (float y = -0.4f; y < 0.2f; y += 0.05f) {
            List<Box> placed = BubbleLayout.place(List.of(new Box(x, y, 0.35f, 0.25f, 1), new Box(x + 0.3f, y, 0.3f, 0.2f, 2)), List.of(player), WIDE, HIGH);
            for (Box box : placed) helper.assertTrue(!box.meets(player), box + " is behind the player");
            helper.assertTrue(!placed.get(0).meets(placed.get(1)), "two cover each other beside the player");
        }
        helper.succeed();
    }

    /** A line is written and read before the next one begins, and stays while that one is written. */
    @GameTest(template = "empty")
    public static void linesCanBeRead(GameTestHelper helper) {
        for (int letters : new int[] {1, 20, 60, 130, 200}) {
            int takes = Talk.takes(Component.literal("x".repeat(letters)));
            helper.assertTrue(takes > letters / 2.2 + 30 && takes < 20 * 13, letters + " letters have " + takes + " ticks");
        }
        helper.assertTrue(Talk.LINGERS >= 40, "a line is gone as soon as somebody answers");
        helper.succeed();
    }
}
