package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.credits.Roll;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The credits' own text file (docs/HUD_AND_UI.md §6a). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class CreditsGameTests {
    private CreditsGameTests() {}

    private static Roll roll(boolean saved) {
        try (BufferedReader file = new BufferedReader(new InputStreamReader(CreditsGameTests.class.getResourceAsStream("/assets/killclaude/" + Roll.FILE), StandardCharsets.UTF_8))) {
            return Roll.read(file.lines().toList(), saved, List.of("Alex"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** It can be read, Claude is in it more than anybody has a right to be, and nobody is told how the story ends (STORY §2b). */
    @GameTest(template = "empty")
    public static void creditsCanBeRead(GameTestHelper helper) {
        Roll after = roll(true), before = roll(false);
        List<String> names = after.lines().stream().filter(l -> l instanceof Roll.Job).flatMap(l -> ((Roll.Job) l).names().stream()).toList();
        long claudes = names.stream().filter(Roll::isClaude).count();
        helper.assertTrue(claudes >= 20, "Claude is credited only " + claudes + " times");
        helper.assertTrue(names.contains("DrBiznes") && names.contains("Gemini Neon") && names.contains("Alex"), "somebody is missing from " + names);
        helper.assertTrue(after.toString().contains("Grok"), "Grok is not in the credits after a win");
        helper.assertTrue(!before.toString().contains("Grok"), "the credits name Grok before the last fight");
        helper.assertTrue(!after.toString().contains("{"), "something in the credits was not filled in");
        helper.succeed();
    }
}
