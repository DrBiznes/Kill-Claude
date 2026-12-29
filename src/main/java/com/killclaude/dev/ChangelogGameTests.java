package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.changelog.Changelog;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The main menu's "What's new" (docs/HUD_AND_UI.md §6c): what it makes of docs/CHANGELOG.md. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class ChangelogGameTests {
    private ChangelogGameTests() {}

    /** The real file is in the jar, has its versions, and shows a player nothing of ours: no Markdown, commit or doc. */
    @GameTest(template = "empty")
    public static void changelogCanBeRead(GameTestHelper helper) {
        Changelog notes;
        try (BufferedReader file = new BufferedReader(new InputStreamReader(ChangelogGameTests.class.getResourceAsStream("/assets/killclaude/" + Changelog.FILE), StandardCharsets.UTF_8))) {
            notes = Changelog.read(file.lines().toList());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        helper.assertTrue(notes.versions().size() >= 4, "only " + notes.versions().size() + " versions");
        helper.assertTrue(notes.versions().stream().anyMatch(v -> v.name().equals("0.1.0") && !v.blocks().isEmpty()), "0.1.0 is missing or empty");
        helper.assertTrue(notes.versions().stream().allMatch(v -> v.name().matches("\\d+\\.\\d+\\.\\d+(-\\w+)?")), "a version's name is no version: " + notes.versions().stream().map(Changelog.Version::name).toList());
        String words = notes.words();
        for (String ours : new String[] {"**", "`", "](", ".md", "(fix)", "PLAYTESTS", "#"}) helper.assertTrue(!words.contains(ours), "a player would read '" + ours + "'");
        helper.assertTrue(!words.matches("(?s).*\\b[0-9a-f]{8}\\b.*"), "a commit is in the notes");
        helper.succeed();
    }

    /** Every shape the file has had so far. */
    @GameTest(template = "empty")
    public static void changelogMarkdown(GameTestHelper helper) {
        Changelog notes = Changelog.read(List.of(
                "# For us", "", "Not for players, see [PLAYTESTS.md](PLAYTESTS.md).", "",
                "## After 1.2.0, being made", "", "- A **new** thing.", "",
                "## 1.2.0, 2026-12-28 (`2586b395`)", "",
                "**Its second build, 1.2.0-b2** (the first one is `7f25afa2`)",
                "- **Boats:** they float, and one sentence goes on", "  over a second line. **(fix)**",
                "  - A change inside it, see [HUB.md](HUB.md) and [the site](https://example.com).",
                "", "- **(fix)** Mended.", "", "Said outright.", "## 1.1.0"));
        helper.assertTrue(notes.versions().size() == 3, "versions: " + notes.versions());
        Changelog.Version next = notes.versions().get(0), full = notes.versions().get(1);
        helper.assertTrue(next.wip() && next.name().equals("1.2.0"), "being made: " + next);
        helper.assertTrue(next.blocks().equals(List.of(new Changelog.Item(0, false, List.of(new Changelog.Run("A ", false), new Changelog.Run("new", true), new Changelog.Run(" thing.", false))))), "bold: " + next.blocks());
        helper.assertTrue(!full.wip() && full.name().equals("1.2.0") && full.date().equals("2026-12-28"), "name and day: " + full);
        helper.assertTrue(full.blocks().size() == 5, "blocks: " + full.blocks());
        helper.assertTrue(full.blocks().get(0).equals(new Changelog.Heading("Its second build, 1.2.0-b2")), "heading: " + full.blocks().get(0));
        helper.assertTrue(full.blocks().get(1) instanceof Changelog.Item boats && boats.fix() && boats.depth() == 0
                && boats.text().equals(List.of(new Changelog.Run("Boats:", true), new Changelog.Run(" they float, and one sentence goes on over a second line.", false))), "a sentence over two lines: " + full.blocks().get(1));
        helper.assertTrue(full.blocks().get(2) instanceof Changelog.Item inside && inside.depth() == 1
                && inside.text().equals(List.of(new Changelog.Run("A change inside it, see and the site.", false))), "links: " + full.blocks().get(2));
        helper.assertTrue(full.blocks().get(3).equals(new Changelog.Item(0, true, List.of(new Changelog.Run("Mended.", false)))), "a fix: " + full.blocks().get(3));
        helper.assertTrue(full.blocks().get(4).equals(new Changelog.Text(List.of(new Changelog.Run("Said outright.", false)))), "a paragraph: " + full.blocks().get(4));
        helper.assertTrue(notes.versions().get(2).name().equals("1.1.0") && notes.versions().get(2).blocks().isEmpty(), "a bare version: " + notes.versions().get(2));
        helper.succeed();
    }
}
