package com.killclaude.client.menu;

import com.killclaude.KillClaude;
import com.killclaude.client.hud.HudLayoutScreen;
import com.killclaude.client.hud.KcInventoryScreen;
import com.killclaude.client.menu.workshop.Workshop;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.run.save.SaveFile;
import com.killclaude.sound.client.MenuMusic;
import com.killclaude.world.Home;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.opening.client.OpeningClient;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/** Swaps Minecraft's menus for ours and opens the game's one world ({@link Home}). */
public final class Menus {
    private Menus() {}

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(Menus::onOpening);
        NeoForge.EVENT_BUS.addListener(ClaudeScreen::onOptions);
        NeoForge.EVENT_BUS.addListener(Menus::onOptions);
        Leftovers.init();
        Workshop.init(modBus);
    }

    /** Which look the menus have. Null until first asked. */
    private static @Nullable Boolean saved;

    public static boolean saved() {
        if (saved == null) refresh();
        return saved;
    }

    /** Reads the save again; the main menu does it each time it opens. */
    static void refresh() {
        saved = claudeSaved();
    }

    /** Dev button: look at the other version without winning. Lasts until the menu is opened anew. */
    static void flip() {
        saved = !saved();
        MenuMusic.restart();
    }

    /** Exact classes only: ours extend them, so that whatever looks for a title or pause screen still finds one. */
    private static void onOpening(ScreenEvent.Opening event) {
        Screen next = event.getNewScreen();
        if (next == null) return;
        if (next.getClass() == TitleScreen.class) {
            event.setNewScreen(new MainMenuScreen());
        } else if (next.getClass() == PauseScreen.class && ((PauseScreen) next).showsPauseMenu()) {
            event.setNewScreen(new KcPauseScreen());
        } else if (next.getClass() == InventoryScreen.class && !Minecraft.getInstance().gameMode.hasInfiniteItems()) {
            // In creative it turns into Minecraft's creative inventory by itself.
            event.setNewScreen(new KcInventoryScreen(Minecraft.getInstance().player));
        } else if (next.getClass() == JoinMultiplayerScreen.class) {
            // Vanilla goes to the server list after leaving a friend's game. We have none.
            event.setNewScreen(new MainMenuScreen());
        }
    }

    /** In Minecraft's options, in a world and on the main menu: the way to the HUD's layout stands where Telemetry Data stood, which this game has no use for. */
    private static void onOptions(ScreenEvent.Init.Post event) {
        if (event.getScreen().getClass() != OptionsScreen.class) return;
        for (var listener : List.copyOf(event.getListenersList())) {
            if (!(listener instanceof Button old) || !(old.getMessage().getContents() instanceof TranslatableContents text) || !text.getKey().equals("options.telemetry")) continue;
            event.removeListener(old);
            event.addListener(Button.builder(Component.translatable("killclaude.hud.layout.open"), b -> Minecraft.getInstance().setScreen(new HudLayoutScreen(event.getScreen())))
                    .bounds(old.getX(), old.getY(), old.getWidth(), old.getHeight()).build());
            return;
        }
    }

    /** Opens the save through this door, making it the first time. A new player reads Claude's letter before. */
    static void play(Home.Door door) {
        if (door == Home.Door.CONTINUE) open(door);
        else OpeningClient.before(saved(), () -> open(door));
    }

    private static void open(Home.Door door) {
        Minecraft mc = Minecraft.getInstance();
        Home.setDoor(door);
        if (mc.getLevelSource().levelExists(Home.SAVE_ID)) {
            mc.createWorldOpenFlows().openWorld(Home.SAVE_ID, () -> mc.setScreen(new MainMenuScreen()));
            return;
        }
        KillClaude.LOGGER.info("Creating the game's world '{}'", Home.SAVE_ID);
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_KEEPINVENTORY).set(true, null);
        rules.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, null);
        LevelSettings settings = new LevelSettings("Kill Claude", GameType.ADVENTURE, false, Difficulty.NORMAL, false, rules,
                WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(Home.SAVE_ID, settings, new WorldOptions(0L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(Home.PRESET).value().createWorldDimensions(),
                mc.screen);
    }

    /** Opens the playground's own save, making it the first time. Also what {@code gradlew runPlayground} does. */
    public static void openPlayground() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) return;
        Home.setDoor(Home.Door.HUB);
        if (mc.getLevelSource().levelExists(Playground.WORLD_ID)) {
            KillClaude.LOGGER.info("Opening playground world '{}'", Playground.WORLD_ID);
            mc.createWorldOpenFlows().openWorld(Playground.WORLD_ID, () -> mc.setScreen(new MainMenuScreen()));
            return;
        }
        KillClaude.LOGGER.info("Creating playground world '{}'", Playground.WORLD_ID);
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_KEEPINVENTORY).set(true, null);
        // Creative with cheats on: the world is disposable. The overworld is a plain superflat nobody visits.
        LevelSettings settings = new LevelSettings("Kill Claude Playground", GameType.CREATIVE, false, Difficulty.NORMAL, true, rules,
                WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(Playground.WORLD_ID, settings, new WorldOptions(0L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                mc.screen);
    }

    private static boolean pretendLeft;

    /** For pictures: the menu as it is with a run to go on with. */
    public static void pretendLeft(boolean left) {
        pretendLeft = left;
    }

    /** The run that waits in the save, as one line: the layer and how long it has taken. Null if there is none. */
    static @Nullable Component leftRun() {
        if (pretendLeft) return Component.translatable("killclaude.menu.continue.left", Layers.ALL.getFirst().title(), 23);
        SaveFile.Left left = SaveFile.left(Minecraft.getInstance().getLevelSource().getLevelPath(Home.SAVE_ID).resolve(SaveFile.NAME));
        if (left == null) return null;
        Layer layer = Layers.ofMap(left.map());
        return Component.translatable("killclaude.menu.continue.left", layer == null ? "" : layer.title(), left.ticks() / 1200);
    }

    /** {@link Home#claudeSaved} without a world open. */
    private static boolean claudeSaved() {
        Path file = Minecraft.getInstance().getLevelSource().getLevelPath(Home.SAVE_ID).resolve("data").resolve(Home.DATA_NAME + ".dat");
        if (!Files.exists(file)) return false;
        try {
            return NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getCompound("data").getBoolean(Home.CLAUDE_SAVED);
        } catch (IOException e) {
            KillClaude.LOGGER.warn("Could not read {}", file, e);
            return false;
        }
    }
}
