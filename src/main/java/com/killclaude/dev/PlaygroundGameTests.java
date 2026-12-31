package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.BoardLayout;
import com.killclaude.playground.Stations;
import com.killclaude.playground.lab.EnemyTypes;
import com.killclaude.playground.stations.WorldStation;
import com.killclaude.rooms.sets.Layouts;
import com.killclaude.rooms.sets.RoomSet;
import com.killclaude.subagent.SubagentKind;
import com.mojang.brigadier.ParseResults;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The playground's menu stays readable: every word fits, every button does something, and it opens on the page of the place you are in. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class PlaygroundGameTests {
    private PlaygroundGameTests() {}

    @GameTest(template = "empty")
    public static void playgroundLayout(GameTestHelper helper) {
        BoardLayout layout = BoardLayout.of(Stations.all());
        List<String> problems = layout.check();
        // The runner's summary only names the test.
        problems.forEach(p -> KillClaude.LOGGER.error("[playground] {}", p));
        if (!problems.isEmpty()) helper.fail("The playground's boards: " + String.join("; ", problems));
        // A station that breaks while it is made is only logged in the game.
        if (layout.boards().size() < 18) helper.fail("Only " + layout.boards().size() + " boards: a station was not found");
        var dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();
        CommandSourceStack source = helper.getLevel().getServer().createCommandSourceStack();
        for (PlacedButton button : layout.buttons()) {
            String command = button.command();
            ParseResults<CommandSourceStack> parsed = dispatcher.parse(command, source);
            // Sable's own jenga command only exists where Sable's dev commands do.
            if (!command.contains("sable") && (parsed.getReader().canRead() || parsed.getContext().getCommand() == null)) {
                helper.fail(button.key() + " runs a command that doesn't exist: " + button.command());
            }
        }
        helper.succeed();
    }

    /** What fills itself holds everything it should. */
    @GameTest(template = "empty")
    public static void playgroundFillsItself(GameTestHelper helper) {
        Set<String> keys = BoardLayout.of(Stations.all()).buttons().stream().map(PlacedButton::key).collect(Collectors.toSet());
        for (String enemy : List.of("token", "cursor", "spinner", "ping", "pop_up", "scraper", "linter", "uploader", "speculator", "daemon", "legacy")) if (!keys.contains("enemies/" + enemy)) helper.fail("No button for the enemy " + enemy);
        if (EnemyTypes.all().stream().noneMatch(EnemyTypes.Entry::boss)) helper.fail("No bosses found for the line-up");
        for (WeaponLoot.Entry entry : WeaponLoot.all()) {
            if (List.of("guns", "rare_guns", "magic", "melee", "melee_uncommon", "melee_rare", "melee_legendary").stream().noneMatch(board -> keys.contains(board + "/" + entry.id()))) helper.fail("No button for the weapon " + entry.id());
        }
        for (Layer layer : Layers.ALL) {
            if (Stations.all().stream().noneMatch(station -> station instanceof WorldStation world && world.layer() == layer)) helper.fail("No board for the world " + layer.id());
            for (Wings.Wing wing : layer.branches()) {
                if (!keys.contains(layer.id() + "_branches/" + wing.id()) || !keys.contains(layer.id() + "_branches/" + wing.id() + "_boss")) helper.fail("The branch " + wing.id() + " has no buttons");
                if (wing.boss() != null && !keys.contains("bosses/" + wing.boss().getPath())) helper.fail("No button for the boss " + wing.boss());
            }
        }
        for (RoomSet set : Layouts.SETS) if (!keys.contains(set.id() + "/new")) helper.fail("No page for the set " + set.id());
        for (SubagentKind kind : SubagentKind.values()) if (!keys.contains("subagents/" + kind.id())) helper.fail("No button for the Subagent " + kind.id());
        // Whatever is registered, now or later, is somewhere in the menu.
        Set<String> buttons = keys.stream().map(key -> key.substring(key.indexOf('/') + 1)).collect(Collectors.toSet());
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) if (id.getNamespace().equals(KillClaude.MODID) && !buttons.contains(id.getPath())) helper.fail("No button for the item " + id);
        for (ResourceLocation id : BuiltInRegistries.BLOCK.keySet()) if (id.getNamespace().equals(KillClaude.MODID) && !buttons.contains(id.getPath())) helper.fail("No button for the block " + id);
        helper.succeed();
    }
}
