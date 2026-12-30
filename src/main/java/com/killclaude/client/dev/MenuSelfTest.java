package com.killclaude.client.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.ai.Pretend;
import com.killclaude.changelog.client.ChangelogScreen;
import com.killclaude.changelog.client.News;
import com.killclaude.ai.model.Money;
import com.killclaude.ai.model.PretendServer;
import com.killclaude.ai.model.Setup;
import com.killclaude.client.menu.ClaudeScreen;
import com.killclaude.client.menu.MainMenuScreen;
import com.killclaude.credits.CreditsStation;
import com.killclaude.credits.client.CreditsScreen;
import com.killclaude.sound.client.GameMusic;
import com.killclaude.sound.client.MenuMusic;
import com.killclaude.lobby.client.InviteLink;
import com.killclaude.lobby.client.LobbyClient;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.sound.Tracks;
import com.killclaude.world.Home;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.HubStation;
import com.killclaude.world.hub.opening.client.LetterScreen;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * {@code gradlew runMenuSelfTest}: goes through the main menu as a player would. Opens the playground and wins a run there,
 * which must change nothing in the game. Then makes the game's save with Play, lands in the hub, wins a run (the exam is handed to us), quits from the pause menu, checks that the menu's look and music
 * have changed, and opens the save again through Multiplayer. Screenshots go to {@code build/selftest/menu/screenshots}; look for {@code [menuTest] PASS}.
 * It tests a first launch: Gradle deletes {@code build/selftest/menu/saves} beforehand.
 */
public final class MenuSelfTest {
    private MenuSelfTest() {}

    private static final int TIMEOUT = 20 * 180;

    private record Step(String name, BooleanSupplier until, int settle, Runnable then) {}

    private static final Queue<Step> STEPS = new ArrayDeque<>();
    private static int waited, settled;
    private static boolean failed;
    private static SoundInstance carried;

    public static void init() {
        if (!Boolean.getBoolean("killclaude.dev.menuSelfTest")) return;
        MusicCheck.init();
        watchLoading();
        script();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    private static final java.util.Set<String> LOADING = new java.util.HashSet<>();
    /** When the screen that waits for the land was last drawn. */
    private static long landing;

    /** A picture of each wait between the menu and a world, and of the light opening onto the land. None of them may be Minecraft's own screen. */
    private static void watchLoading() {
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ScreenEvent.Render.Post event) -> {
            Screen screen = event.getScreen();
            String name = screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen ? "landing"
                    : screen instanceof net.minecraft.client.gui.screens.LevelLoadingScreen ? "starting"
                    : screen instanceof net.minecraft.client.gui.screens.GenericMessageScreen ? "reading" : null;
            if (name == null) return;
            if (name.equals("landing")) landing = net.minecraft.Util.getMillis();
            if (!LOADING.add(screen.getClass().getName())) return;
            check(!screen.getClass().getName().startsWith("net.minecraft."), "Minecraft's own loading screen showed: " + screen.getClass().getSimpleName());
            if (LOADING.add(name)) shot("loading_" + name);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) -> {
            if (landing != 0 && Minecraft.getInstance().screen == null && net.minecraft.Util.getMillis() - landing > 400 && LOADING.add("opening")) shot("loading_opening");
        });
    }

    /** Where the mouse was put on the lobby's screen. */
    private static double pointedX;

    private static void script() {
        Minecraft mc = Minecraft.getInstance();
        if (System.getProperty("killclaude.dev.menuSelfTest.only", "").equals("photos")) {
            photos();
            return;
        }
        if (System.getProperty("killclaude.dev.menuSelfTest.only", "").equals("lobby")) {
            lobby();
            return;
        }
        if (System.getProperty("killclaude.dev.menuSelfTest.only", "").equals("join")) {
            join();
            return;
        }
        step("the lamp is off", MenuSelfTest::atMenu, 40, () -> {
            shot("menu_dark");
            check(widgets().noneMatch(w -> w.visible), "buttons in the dark");
            mc.screen.keyPressed(InputConstants.KEY_SPACE, 0, 0);
        });
        step("menu", MenuSelfTest::atMenu, 60, () -> {
            check(widgets().allMatch(w -> w.visible), "no buttons in the light");
            shot("menu_before");
            playing(MenuMusic.BEFORE);
            // What the game does when headphones are plugged in.
            mc.getSoundManager().reload();
        });
        step("another sound device", MenuSelfTest::atMenu, 100, () -> {
            playing(MenuMusic.BEFORE);
            mc.getSoundManager().reload();
        });
        step("and back", MenuSelfTest::atMenu, 100, () -> {
            playing(MenuMusic.BEFORE);
            // A song that is told to stop before it has begun.
            for (int i = 0; i < 6; i++) {
                mc.getMusicManager().stopPlaying();
                mc.getMusicManager().startPlaying(MenuMusic.BEFORE);
            }
        });
        step("after a stumble", MenuSelfTest::atMenu, 60, () -> check(MusicCheck.playing().size() == 1, "songs on the menu: " + MusicCheck.playing()));
        for (String id : new String[] {"play", "multiplayer", "playground", "settings"}) {
            step("point at " + id, MenuSelfTest::atMenu, 5, () -> pointAt("killclaude.menu." + id));
            step("look at it", MenuSelfTest::atMenu, 40, () -> shot("menu_before_" + id));
        }
        step("point at nothing", MenuSelfTest::atMenu, 5, () -> {
            pointAt(mc.getWindow().getWidth() - 20, mc.getWindow().getHeight() / 2.0);
            ((MainMenuScreen) mc.screen).workshop().prankNow();
        });
        step("a gray block", () -> atMenu() && ((MainMenuScreen) mc.screen).workshop().pranked(), 1, () -> shot("menu_gray"));
        step("what's new", MenuSelfTest::atMenu, 5, () -> press("killclaude.menu.news"));
        step("the newest version", () -> mc.screen instanceof ChangelogScreen, 10, () -> {
            ChangelogScreen notes = (ChangelogScreen) mc.screen;
            check(notes.versions() >= 2, "What's new has " + notes.versions() + " versions");
            shot("changelog");
            notes.show(notes.versions() - 2, 0);
        });
        step("a long version", () -> mc.screen instanceof ChangelogScreen, 10, () -> {
            check(((ChangelogScreen) mc.screen).scrolls(), "the long version has nothing to scroll");
            shot("changelog_long");
            ((ChangelogScreen) mc.screen).show(((ChangelogScreen) mc.screen).versions() - 2, 0.6);
        });
        step("further down", () -> mc.screen instanceof ChangelogScreen, 10, () -> {
            shot("changelog_scrolled");
            mc.screen.keyPressed(InputConstants.KEY_ESCAPE, 0, 0);
        });
        step("its dot is gone", MenuSelfTest::atMenu, 20, () -> {
            check(!News.unread(), "the notes were opened and still count as new");
            shot("menu_before_read");
        });
        if (System.getProperty("killclaude.dev.menuSelfTest.only", "").equals("menu")) {
            step("the other look", MenuSelfTest::atMenu, 5, () -> press("killclaude.menu.dev_flip"));
            step("look at it", MenuSelfTest::atMenu, 80, () -> shot("menu_after"));
            step("point at Continue's place", MenuSelfTest::atMenu, 5, () -> pointAt("killclaude.menu.ask"));
            step("look at that", MenuSelfTest::atMenu, 40, () -> shot("menu_after_ask"));
            return;
        }
        step("join", MenuSelfTest::atMenu, 5, () -> press("killclaude.menu.join"));
        step("join screen", () -> mc.screen != null && !atMenu(), 10, () -> {
            shot("join");
            playing(MenuMusic.BEFORE);
            mc.screen.onClose();
        });
        step("credits", MenuSelfTest::atMenu, 5, () -> press("killclaude.menu.credits"));
        credits("menu", () -> {
            playing(MenuMusic.BEFORE);
            mc.screen.keyPressed(InputConstants.KEY_ESCAPE, 0, 0);
        });
        step("out of the credits", MenuSelfTest::atMenu, 5, () -> {});
        step("first-time setup", MenuSelfTest::atMenu, 5, () -> mc.setScreen(new com.killclaude.setup.client.SetupScreen(mc.screen, false, 0)));
        for (int i = 0; i < 4; i++) {
            int page = i;
            step("setup page " + page, () -> mc.screen instanceof com.killclaude.setup.client.SetupScreen, 10, () -> {
                shot("setup_" + page);
                if (page == 1) mc.setScreen(new com.killclaude.client.hud.HudLayoutScreen(mc.screen));
                else ((com.killclaude.setup.client.SetupScreen) mc.screen).show(page + 1);
            });
            if (page == 1) step("the HUD from the setup", () -> mc.screen instanceof com.killclaude.client.hud.HudLayoutScreen, 10, () -> {
                shot("setup_hud");
                mc.screen.onClose();
                ((com.killclaude.setup.client.SetupScreen) mc.screen).show(2);
            });
        }
        step("out of the setup", () -> mc.screen instanceof com.killclaude.setup.client.SetupScreen, 5, () -> mc.screen.onClose());
        claudePage();
        if (System.getProperty("killclaude.dev.menuSelfTest.only", "").equals("claude")) return;
        // The playground first: a win in there must not count in the game.
        step("playground", MenuSelfTest::atMenu, 5, () -> press("killclaude.menu.playground"));
        step("in the playground", MenuSelfTest::inWorld, 260, () -> {
            check(Playground.owns(mc.getSingleplayerServer()), "Playground opened another save");
            check(!Home.isHome(mc.getSingleplayerServer()), "the playground's save is marked as the game's");
            in(KcIds.PLAYGROUND);
            check(MenuMusic.track() == null, "the menu's music plays on in the playground");
            check(Tracks.PLAYGROUND.songs().stream().anyMatch(t -> t.id().equals(GameMusic.playing())), "not a song of the playground: " + GameMusic.playing());
            check(MusicCheck.playing().size() == 1, "songs in the playground: " + MusicCheck.playing());
            shot("world_playground");
        });
        winARun("in the playground");
        step("still the playground", MenuSelfTest::inWorld, 20, () -> in(KcIds.PLAYGROUND));
        step("credits by button", MenuSelfTest::inWorld, 5, () -> mc.getSingleplayerServer().execute(() ->
                new CreditsStation().buttons().getFirst().action().accept(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst())));
        step("they roll to the end", () -> mc.screen instanceof CreditsScreen, 5, () -> ((CreditsScreen) mc.screen).jump(1000));
        step("and close themselves", MenuSelfTest::inWorld, 5, () -> {});
        // The good hub, shown on purpose, and the button there that leads back.
        step("look at the hub", MenuSelfTest::inWorld, 5, () -> mc.getSingleplayerServer().execute(() ->
                new HubStation().buttons().stream().filter(b -> b.id().equals("land_after")).findFirst().orElseThrow().action().accept(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst())));
        step("the way back", () -> inWorld() && mc.player.level().dimension() == HubLayout.LAND.dimension(true), 60, () -> {
            shot("hub_way_back");
            BlockPos button = HubLayout.LAND.world(HubLayout.LAND.back());
            mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().teleportTo(button.getX() + 0.5, button.getY(), button.getZ() - 1.5));
        });
        step("press it", MenuSelfTest::inWorld, 20, () -> {
            BlockPos button = HubLayout.LAND.world(HubLayout.LAND.back());
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(button), Direction.UP, button, false));
        });
        step("back in the playground", MenuSelfTest::inWorld, 40, () -> in(KcIds.PLAYGROUND));
        quit("playground");
        step("menu untouched", MenuSelfTest::atMenu, 80, () -> {
            check(!mc.getLevelSource().levelExists(Home.SAVE_ID), "the playground made the game's save");
            playing(MenuMusic.BEFORE);
        });
        step("play", MenuSelfTest::atMenu, 5, () -> press("killclaude.menu.play"));
        step("into the little world", MenuSelfTest::atMenu, 9, () -> shot("menu_dive"));
        step("a letter first", () -> mc.screen instanceof LetterScreen, 10, () -> {
            playing(MenuMusic.BEFORE);
            mc.screen.keyPressed(InputConstants.KEY_ESCAPE, 0, 0);
        });
        step("not now", MenuSelfTest::atMenu, 5, () -> {
            check(!mc.getLevelSource().levelExists(Home.SAVE_ID), "a letter that was put away made the save");
            press("killclaude.menu.play");
        });
        step("the letter again", () -> mc.screen instanceof LetterScreen, 140, () -> {
            shot("letter");
            press("killclaude.opening.letter.go");
        });
        step("pick a class", () -> inWorld() && LobbyClient.waiting() && mc.screen != null, 80, () -> {
            check(!mc.getSingleplayerServer().isPublished(), "singleplayer opened the world to others");
            check(InviteLink.state() == InviteLink.State.CLOSED, "singleplayer asked for an address");
            check(mc.screen.children().stream().noneMatch(w -> w instanceof AbstractButton b && b.visible
                    && b.getMessage().getContents() instanceof TranslatableContents t && t.getKey().startsWith("killclaude.lobby.invite")), "singleplayer shows an invite button");
            playing(MenuMusic.BEFORE);
            shot("singleplayer");
            pickScreen = mc.screen;
            // Over the first starting item, for its tooltip in the pictures.
            double scale = mc.getWindow().getGuiScale();
            pointedX = LobbyClient.firstItem()[0] * scale;
            pointAt(pointedX, LobbyClient.firstItem()[1] * scale);
        });
        for (StartingSet set : new StartingSet[] {StartingSet.REVOLVER, StartingSet.BLADE, StartingSet.WAND}) {
            step("press " + set.id(), () -> LobbyClient.waiting() && mc.screen != null, 5, () -> press("killclaude.set." + set.id()));
            step("look at " + set.id(), () -> LobbyClient.waiting() && mc.screen != null, 20, () -> {
                // A new screen puts the mouse back in the middle.
                check(mc.screen == pickScreen, "picking " + set.id() + " opened the class screen again");
                check(Math.abs(mc.mouseHandler.xpos() - pointedX) < 2, "picking " + set.id() + " moved the mouse");
                check(mc.player.getMainHandItem().is(set.startingItems().get(0).getItem()), "holding " + mc.player.getMainHandItem() + " after picking " + set.id());
                shot("class_" + set.id());
            });
        }
        step("start", LobbyClient::canGo, 20, () -> press("killclaude.lobby.button.play"));
        // The camera's way round into your own eyes, for looking at.
        for (int frame = 1; frame <= 4; frame++) {
            String name = "entrance_" + frame;
            step("the camera comes round", () -> !LobbyClient.waiting(), frame == 1 ? 6 : 10, () -> shot(name));
        }
        step("the first hub", () -> !LobbyClient.waiting() && !LobbyClient.filming() && inWorld() && mc.player.level().dimension() == HubLayout.LAND.dimension(false), 40, () -> {
            check(!Home.claudeSaved(mc.getSingleplayerServer()), "Claude was saved before the win (delete the old save first)");
            check(mc.player.getInventory().contains(StartingSet.WAND.startingItems().get(0)), "the class I picked is not in my hands");
        });
        step("a run to leave", MenuSelfTest::inWorld, 20, () -> mc.getSingleplayerServer().execute(() -> {
            var server = mc.getSingleplayerServer();
            check(RunManager.start(server, server.getPlayerList().getPlayers(), "terraces", 2L, StartingSet.BLADE) == null, "the run to leave did not start");
        }));
        step("in it", () -> inWorld() && RunManager.current() != null, 60, () -> mc.getSingleplayerServer().execute(() -> RunManager.current().hub().facts().mark("test", "been")));
        // Not by the sign: out of the pause menu, with the game closing behind it.
        step("been there", MenuSelfTest::inWorld, 10, () -> {});
        quit("run");
        step("continue", MenuSelfTest::atMenu, 40, () -> {
            shot("menu_continue");
            press("killclaude.menu.continue");
        });
        step("back in the run", () -> inWorld() && RunManager.current() != null && mc.player.level().dimension() == KcIds.RUN, 60, () -> mc.getSingleplayerServer().execute(() -> {
            Run run = RunManager.current();
            check(run.seed() == 2 && run.hub().facts().has("test", "been"), "Continue led to another run");
            check(!mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().getInventory().isEmpty(), "came back with nothing");
            RunManager.quit();
        }));
        step("given up", () -> inWorld() && !RunManager.busy() && mc.player.level().dimension() == HubLayout.LAND.dimension(false), 40, () -> {});
        winARun("in the game");
        step("the second hub", () -> inWorld() && mc.player.level().dimension() == HubLayout.LAND.dimension(true), 20, () -> check(
                mc.level.getBlockState(HubLayout.LAND.world(HubLayout.LAND.back())).isAir(), "the game's hub has the way to the playground"));
        credits("won", () -> mc.setScreen(null));
        step("skipped", MenuSelfTest::inWorld, 100, () -> check(!"wait".equals(GameMusic.playing()), "the credits' song plays on without them"));
        playing("play", Home.Door.HUB);
        step("menu after", MenuSelfTest::atMenu, 80, () -> {
            shot("menu_after");
            press("killclaude.menu.ask");
            playing(MenuMusic.AFTER);
            silence();
        });
        step("the loop", MenuSelfTest::atMenu, 40, () -> {
            playing(MenuMusic.LOOP);
            silence();
        });
        step("the loop again", MenuSelfTest::atMenu, 40, () -> {
            playing(MenuMusic.LOOP);
            carried = MenuMusic.track();
            check(carried != null, "Taswell is chosen but makes no sound");
        });
        step("play again, by multiplayer", MenuSelfTest::atMenu, 20, () -> press("killclaude.menu.multiplayer"));
        playing("multiplayer", Home.Door.LOBBY);
        step("back at the menu", MenuSelfTest::atMenu, 20, () -> {});
    }

    /**
     * {@code -Ponly=photos}: the main menu in every state, at many window sizes, with each button pointed at. Nothing is checked: the pictures
     * are for looking at. {@code -Psizes=1920x1080@3,...} picks the windows, as width x height @ GUI scale, 0 for automatic. The display
     * must be as large as the largest ({@code KC_SCREEN} for scripts/cloud-client.sh).
     */
    private static void photos() {
        Minecraft mc = Minecraft.getInstance();
        String sizes = System.getProperty("killclaude.dev.menuSelfTest.sizes", "");
        if (sizes.isEmpty()) sizes = "854x480@0,1024x768@0,1280x720@0,1280x1024@0,1366x768@0,1920x1080@0,1920x1200@0,1920x1080@3,1920x1080@2,2560x1080@0,2560x1440@0,3440x1440@0";
        String[] rooms = {"play", "multiplayer", "join", "playground", "settings", "credits", "quit"};
        String[] tools = {"options.language.title", "options.accessibility.title", "fml.menu.mods", "killclaude.menu.news"};
        boolean first = true;
        for (String size : sizes.split(",")) {
            int w = Integer.parseInt(size.substring(0, size.indexOf('x'))), h = Integer.parseInt(size.substring(size.indexOf('x') + 1, size.indexOf('@')));
            int scale = Integer.parseInt(size.substring(size.indexOf('@') + 1));
            String at = w + "x" + h + "_s" + scale + "_";
            step("window " + size, MenuSelfTest::atMenu, 5, () -> {
                org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), w, h);
                mc.options.guiScale().set(scale);
            });
            step("resized", () -> atMenu() && mc.getWindow().getWidth() == w && mc.getWindow().getHeight() == h, 10, mc::resizeDisplay);
            if (first) {
                step("the lamp is off", MenuSelfTest::atMenu, 20, () -> {
                    shot(at + "dark");
                    mc.screen.keyPressed(InputConstants.KEY_SPACE, 0, 0);
                });
                first = false;
            }
            for (String look : new String[] {"before", "after"}) {
                String name = at + look + "_";
                step("idle", MenuSelfTest::atMenu, 5, () -> pointAt(mc.getWindow().getWidth() - 20, mc.getWindow().getHeight() / 2.0));
                // Long enough for him to greet you and start building.
                step("look at it", MenuSelfTest::atMenu, 50, () -> shot(name + "0_idle"));
                for (String id : rooms) hover(name + "1_" + id, "killclaude.menu." + id, true);
                if (look.equals("after")) hover(name + "1_ask", "killclaude.menu.ask", false);
                for (String key : tools) hover(name + "2_" + key.substring(key.lastIndexOf('.') + 1), key, false);
                step("a run to go on with", MenuSelfTest::atMenu, 5, () -> {
                    com.killclaude.client.menu.Menus.pretendLeft(true);
                    mc.resizeDisplay();
                });
                for (String id : new String[] {"continue", "play", "join"}) hover(name + "3_left_" + id, "killclaude.menu." + id, id.equals("continue"));
                step("no run", MenuSelfTest::atMenu, 5, () -> {
                    com.killclaude.client.menu.Menus.pretendLeft(false);
                    mc.resizeDisplay();
                });
                step("the other look", MenuSelfTest::atMenu, 5, () -> press("killclaude.menu.dev_flip"));
            }
        }
        step("done", MenuSelfTest::atMenu, 5, () -> {});
    }

    /**
     * {@code -Ponly=join}: Join a friend at several window sizes ({@code -Psizes} as for photos), first with an invite link in the clipboard,
     * then with something that is none. It checks what the screen makes of each.
     */
    private static void join() {
        Minecraft mc = Minecraft.getInstance();
        String sizes = System.getProperty("killclaude.dev.menuSelfTest.sizes", "");
        if (sizes.isEmpty()) sizes = "854x480@0,1280x720@0,1920x1080@0,1920x1080@2";
        step("the lamp is off", MenuSelfTest::atMenu, 40, () -> mc.screen.keyPressed(InputConstants.KEY_SPACE, 0, 0));
        for (String size : sizes.split(",")) {
            int w = Integer.parseInt(size.substring(0, size.indexOf('x'))), h = Integer.parseInt(size.substring(size.indexOf('x') + 1, size.indexOf('@')));
            int scale = Integer.parseInt(size.substring(size.indexOf('@') + 1));
            String at = "join_" + w + "x" + h + "_s" + scale;
            step("window " + size, MenuSelfTest::atMenu, 5, () -> {
                org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), w, h);
                mc.options.guiScale().set(scale);
            });
            step("resized", () -> atMenu() && mc.getWindow().getWidth() == w && mc.getWindow().getHeight() == h, 10, () -> {
                mc.resizeDisplay();
                mc.keyboardHandler.setClipboard("  `abcd-ef12`  ");
                press("killclaude.menu.join");
            });
            step("a code in the clipboard", () -> mc.screen != null && !atMenu(), 30, () -> {
                shot(at);
                check(field().getValue().equals("ABCD-EF12"), "the code in the clipboard became '" + field().getValue() + "'");
                check(active("killclaude.menu.join.go"), "Join is off with a code in the field");
                field().setValue("not a code");
            });
            step("not a code", () -> mc.screen != null && !atMenu(), 10, () -> {
                shot(at + "_wrong");
                check(!active("killclaude.menu.join.go"), "Join is on for something that is no address");
                mc.keyboardHandler.setClipboard("192.168.1.20:25565");
                press("killclaude.menu.join.paste");
            });
            step("pasted", () -> mc.screen != null && !atMenu(), 10, () -> {
                check(field().getValue().equals("192.168.1.20:25565"), "Paste put in '" + field().getValue() + "'");
                check(active("killclaude.menu.join.go"), "Join is off for a pasted address");
                press("killclaude.menu.join.back");
            });
        }
        step("done", MenuSelfTest::atMenu, 5, () -> {});
    }

    private static EditBox field() {
        for (GuiEventListener one : Minecraft.getInstance().screen.children()) if (one instanceof EditBox box) return box;
        throw new IllegalStateException("no field to write in");
    }

    private static boolean active(String key) {
        return widgets().anyMatch(w -> w.active && w.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals(key));
    }

    /** Points at a button and looks: at once, and after its tooltip has come. */
    /** Friends who are only in the pictures of {@link #lobby}. */
    private static final java.util.List<net.minecraft.world.entity.Entity> MADE_UP = new java.util.ArrayList<>();

    /**
     * {@code -Ponly=lobby}: the party's screen at several window sizes ({@code -Psizes} as for photos), with a party of one to four and the
     * invite in each of its states. The friends and the invite are made up (LobbyClient.pretend), so nothing is checked: the pictures are
     * for looking at. They are named {@code lobby_<size>_<state>}.
     */
    private static void lobby() {
        Minecraft mc = Minecraft.getInstance();
        String sizes = System.getProperty("killclaude.dev.menuSelfTest.sizes", "");
        if (sizes.isEmpty()) sizes = "854x480@0,1280x720@0,1920x1080@0,1920x1080@2,1024x768@0,2560x1080@0";
        step("the lamp is off", MenuSelfTest::atMenu, 40, () -> mc.screen.keyPressed(InputConstants.KEY_SPACE, 0, 0));
        step("host", MenuSelfTest::atMenu, 40, () -> press("killclaude.menu.multiplayer"));
        BooleanSupplier there = () -> {
            if (mc.screen instanceof LetterScreen) press("killclaude.opening.letter.go");
            return inWorld() && LobbyClient.waiting() && LobbyClient.firstItem() != null;
        };
        step("in the row", there, 100, () -> {});
        // name, how many stand in the row, whether I host, the invite, just copied
        Object[][] states = {{"1_getting", 1, true, InviteLink.State.OPENING, false}, {"2_code", 1, true, InviteLink.State.OPEN, false}, {"3_copied", 1, true, InviteLink.State.OPEN, true},
                {"4_failed", 1, true, InviteLink.State.FAILED, false}, {"5_closed", 1, true, InviteLink.State.CLOSED, false}, {"6_two", 2, true, InviteLink.State.OPEN, false},
                {"7_three_guest", 3, false, InviteLink.State.OPEN, false}, {"8_four", 4, true, InviteLink.State.OPEN, false}};
        String[] names = {"Ada", "Grace_Hopper_1906", "Linus"};
        for (String size : sizes.split(",")) {
            int w = Integer.parseInt(size.substring(0, size.indexOf('x'))), h = Integer.parseInt(size.substring(size.indexOf('x') + 1, size.indexOf('@')));
            int scale = Integer.parseInt(size.substring(size.indexOf('@') + 1));
            String at = "lobby_" + w + "x" + h + "_s" + scale + "_";
            step("window " + size, there, 5, () -> {
                org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), w, h);
                mc.options.guiScale().set(scale);
            });
            step("resized", () -> there.getAsBoolean() && mc.getWindow().getWidth() == w && mc.getWindow().getHeight() == h, 10, mc::resizeDisplay);
            for (Object[] state : states) {
                step("a party of " + state[1], there, 5, () -> {
                    MADE_UP.forEach(net.minecraft.world.entity.Entity::discard);
                    MADE_UP.clear();
                    java.util.List<com.killclaude.net.LobbyPayload.Member> party = new java.util.ArrayList<>();
                    boolean host = (boolean) state[2];
                    StartingSet mine = com.killclaude.run.kits.Loadouts.get(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst());
                    party.add(new com.killclaude.net.LobbyPayload.Member(mc.player.getUUID(), mc.player.getGameProfile().getName(), mine.id(), host, com.killclaude.lobby.LobbyStage.order(0)));
                    for (int i = 1; i < (int) state[1]; i++) {
                        int place = com.killclaude.lobby.LobbyStage.order(i);
                        StartingSet set = StartingSet.values()[i % StartingSet.values().length];
                        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(names[i - 1].getBytes(java.nio.charset.StandardCharsets.UTF_8)), names[i - 1]);
                        party.add(new com.killclaude.net.LobbyPayload.Member(profile.getId(), profile.getName(), set.id(), !host && i == 1, place));
                        var body = new net.minecraft.client.player.RemotePlayer(mc.level, profile);
                        Vec3 spot = com.killclaude.lobby.LobbyStage.spot(place);
                        body.moveTo(spot.x, spot.y, spot.z, com.killclaude.lobby.LobbyStage.WAIT_YAW, 0);
                        body.setYHeadRot(com.killclaude.lobby.LobbyStage.WAIT_YAW);
                        body.setYBodyRot(com.killclaude.lobby.LobbyStage.WAIT_YAW);
                        body.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, set.startingItems().get(0).copy());
                        mc.level.addEntity(body);
                        MADE_UP.add(body);
                    }
                    LobbyClient.pretend(party, host ? com.killclaude.net.LobbyPayload.Go.PLAY : com.killclaude.net.LobbyPayload.Go.WAIT, host ? (InviteLink.State) state[3] : null, (boolean) state[4]);
                    pointAt(4, 4);
                });
                step("look at it", there, 12, () -> shot(at + state[0]));
                if (!state[0].equals("6_two")) continue;
                step("point at the invite", there, 5, () -> pointAt("killclaude.lobby.invite.copy"));
                step("look at it", there, 30, () -> shot(at + "6_two_pointed"));
            }
        }
        step("no more friends", there, 5, () -> {
            MADE_UP.forEach(net.minecraft.world.entity.Entity::discard);
            MADE_UP.clear();
        });
        quit("lobby");
        step("back at the menu", MenuSelfTest::atMenu, 20, () -> {});
    }

    private static void hover(String name, String key, boolean tip) {
        step("point at " + key, MenuSelfTest::atMenu, 5, () -> pointAt(key));
        step("look at it", MenuSelfTest::atMenu, 18, () -> shot(name));
        if (tip) step("its tooltip", MenuSelfTest::atMenu, 16, () -> shot(name + "_tip"));
    }

    /** They are looked at in five places, then left. */
    private static void credits(String where, Runnable leave) {
        Minecraft mc = Minecraft.getInstance();
        float[] seconds = {2.1f, 4.3f, 14, 24, 36};
        for (int i = 0; i < seconds.length; i++) {
            float to = seconds[i];
            String name = "credits_" + where + "_" + i;
            step("credits " + where + " " + i, () -> mc.screen instanceof CreditsScreen, 3, () -> ((CreditsScreen) mc.screen).jump(to));
            step("look at them", () -> mc.screen instanceof CreditsScreen, 3, () -> shot(name));
        }
        step("heard", () -> mc.screen instanceof CreditsScreen, 100, () -> {
            check(where.equals("menu") || "wait".equals(GameMusic.playing()), "not Wait under the credits: " + GameMusic.playing());
            leave.run();
        });
    }

    /** The Claude page: both kinds of provider, a key typed in, and the Test button against the pretend server. */
    private static void claudePage() {
        Minecraft mc = Minecraft.getInstance();
        BooleanSupplier page = () -> mc.screen instanceof ClaudeScreen;
        step("settings", MenuSelfTest::atMenu, 5, () -> press("killclaude.menu.settings"));
        step("the way to Claude", () -> mc.screen instanceof OptionsScreen, 10, () -> {
            shot("settings");
            press("killclaude.claude.open");
        });
        step("Claude's page", page, 10, () -> {
            check(System.getProperty("killclaude.dev.home") != null, "the test would change the host's own choices");
            shot("claude");
            press("killclaude.claude.test");
        });
        step("nothing to test yet", page, 5, () -> {
            check(!status().isEmpty() && !status().contains("works"), "no key, and it says: " + status());
            shot("claude_no_key");
            Setup setup = Setup.get();
            setup.provider = Setup.Provider.OPENAI_STYLE;
            setup.address = Pretend.address().toString();
            setup.planModel = "pretend-large";
            setup.talkModel = "pretend-small";
            mc.setScreen(new ClaudeScreen(new TitleScreen()));
        });
        step("type a key", page, 10, () -> {
            for (GuiEventListener widget : mc.screen.children()) if (widget instanceof EditBox box && box.getMessage().equals(Component.translatable("killclaude.claude.key"))) box.setValue(PretendServer.KEY);
            shot("claude_typing");
        });
        step("test it", page, 5, () -> press("killclaude.claude.test"));
        step("he answered", () -> page.getAsBoolean() && !status().isEmpty() && !status().equals(Component.translatable("killclaude.claude.testing").getString()), 10, () -> {
            check(status().contains("only pretending, Alex"), "the test says: " + status());
            check(Money.host().run() == 0 && Money.host().total() == 0, "a server on this machine cost money");
            shot("claude_works");
            while (Pretend.manner() != PretendServer.Manner.WRONG_KEY) Pretend.nextManner();
            press("killclaude.claude.test");
        });
        step("wrong key", () -> page.getAsBoolean() && status().equals(capital("killclaude.claude.problem.key")), 10, () -> {
            shot("claude_wrong_key");
            while (Pretend.manner() != PretendServer.Manner.NORMAL) Pretend.nextManner();
            press("killclaude.claude.key.forget");
            Setup.get().provider = Setup.Provider.ANTHROPIC;
            Setup.get().save();
            mc.screen.onClose();
        });
    }

    private static String status() {
        return Minecraft.getInstance().screen instanceof ClaudeScreen page ? page.status() : "";
    }

    private static String capital(String key) {
        String s = Component.translatable(key).getString();
        return s.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + s.substring(1);
    }

    /** Starts a run and is handed the win. */
    private static void winARun(String where) {
        Minecraft mc = Minecraft.getInstance();
        step("start a run " + where, MenuSelfTest::inWorld, 40, () -> mc.getSingleplayerServer().execute(() -> {
            var server = mc.getSingleplayerServer();
            var problem = RunManager.start(server, server.getPlayerList().getPlayers(), "terraces", 1L, StartingSet.BLADE);
            check(problem == null, "the run did not start: " + problem);
        }));
        step("win it", () -> inWorld() && RunManager.current() != null, 40,
                () -> mc.getSingleplayerServer().execute(() -> {
                    RunManager.current().examWon(RunManager.current().hub());
                    RunManager.current().goOn();
                }));
        // How the run went opens once it is over.
        step("how it went", () -> mc.player != null && !RunManager.busy() && mc.screen instanceof com.killclaude.client.hud.ResultsScreen, 20, () -> mc.screen.onClose());
        step("back from the run", () -> inWorld() && !RunManager.busy(), 20, () -> {});
    }

    private static void in(ResourceKey<Level> dimension) {
        var here = Minecraft.getInstance().player.level().dimension();
        check(here == dimension, "in " + here.location() + " instead of " + dimension.location());
    }

    /** Stands in for a song reaching its end. */
    private static void silence() {
        Minecraft.getInstance().getSoundManager().stop(null, SoundSource.MUSIC);
    }

    private static void playing(Music music) {
        check(Minecraft.getInstance().getMusicManager().isPlayingMusic(music), "not playing " + music.getEvent().value().getLocation());
    }

    private static void playing(String name, Home.Door door) {
        Minecraft mc = Minecraft.getInstance();
        step("in the world by " + name, MenuSelfTest::inWorld, 120, () -> {
            check(Home.isHome(mc.getSingleplayerServer()), "the save is not marked as ours");
            check(Home.door() == door, "came in by the wrong door: " + Home.door());
            check(mc.player.level().dimension() != net.minecraft.world.level.Level.OVERWORLD, "left standing in the empty overworld");
            KillClaude.LOGGER.info("[menuTest] by {}: in {}", name, mc.player.level().dimension().location());
            boolean lobby = LobbyClient.waiting();
            if (lobby) check(MenuMusic.track() != null && MenuMusic.track() == carried, "the menu's song did not carry on into the lobby");
            else check(MenuMusic.track() == null, "the menu's music plays on in the game");
            shot("world_" + name);
            mc.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements()));
            check(!(mc.screen instanceof AdvancementsScreen), "Minecraft's advancements opened");
        });
        quit(name);
    }

    private static void quit(String name) {
        Minecraft mc = Minecraft.getInstance();
        step("pause", MenuSelfTest::inWorld, 5, () -> {
            // What Escape does, with and without a screen open.
            if (mc.screen != null) mc.screen.onClose();
            else mc.pauseGame(false);
        });
        step("paused", () -> mc.screen instanceof PauseScreen, 10, () -> shot("pause_" + name));
        step("point at the achievements", () -> mc.screen instanceof PauseScreen, 5, () -> pointAt("killclaude.achievement.title"));
        step("their tooltip", () -> mc.screen instanceof PauseScreen, 34, () -> shot("pause_" + name + "_tip"));
        step("point at the settings", () -> mc.screen instanceof PauseScreen, 5, () -> pointAt("killclaude.menu.settings"));
        step("your head in a small room", () -> mc.screen instanceof PauseScreen, 10, () -> shot("pause_" + name + "_settings"));
        step("quit to menu", () -> mc.screen instanceof PauseScreen, 5, () -> press("menu.returnToMenu"));
    }

    private static void step(String name, BooleanSupplier until, int settle, Runnable then) {
        STEPS.add(new Step(name, until, settle, then));
    }

    private static boolean atMenu() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen;
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        // The lobby always has a screen of its own open.
        boolean playing = mc.screen == null || LobbyClient.filming() && !(mc.screen instanceof PauseScreen);
        return mc.player != null && playing && mc.hasSingleplayerServer();
    }

    /** What the window reports when the mouse moves. Without a display to focus, moving the real one tells nobody. */
    private static void pointAt(double x, double y) {
        Minecraft mc = Minecraft.getInstance();
        try {
            var moved = MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
            moved.setAccessible(true);
            moved.invoke(mc.mouseHandler, mc.getWindow().getWindow(), x, y);
        } catch (ReflectiveOperationException e) {
            check(false, "could not move the mouse: " + e);
        }
    }

    private static Stream<AbstractWidget> widgets() {
        return Minecraft.getInstance().screen.children().stream().filter(AbstractWidget.class::isInstance).map(AbstractWidget.class::cast);
    }

    /** At the middle of the button with this text. */
    private static void pointAt(String key) {
        double scale = Minecraft.getInstance().getWindow().getGuiScale();
        widgets().filter(w -> w.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals(key)).findFirst()
                .ifPresentOrElse(w -> pointAt((w.getX() + w.getWidth() / 2.0) * scale, (w.getY() + w.getHeight() / 2.0) * scale), () -> check(false, "no button " + key));
    }

    private static boolean clash;
    private static Screen pickScreen;

    /** Never two songs at once, wherever we are. */
    private static void listen() {
        var songs = MusicCheck.playing();
        if (songs.size() > 1 && !clash) check(false, "songs on top of each other at '" + (STEPS.isEmpty() ? "the end" : STEPS.peek().name()) + "': " + songs);
        clash = songs.size() > 1;
    }

    private static void tick() {
        listen();
        Step step = STEPS.peek();
        if (step == null) return;
        if (!step.until().getAsBoolean()) {
            settled = 0;
            if (++waited > TIMEOUT) {
                check(false, "timed out at '" + step.name() + "', screen " + Minecraft.getInstance().screen);
                finish();
            }
            return;
        }
        if (++settled < step.settle()) return;
        waited = settled = 0;
        STEPS.poll();
        step.then().run();
        if (STEPS.isEmpty()) finish();
    }

    private static void finish() {
        STEPS.clear();
        KillClaude.LOGGER.info("[menuTest] at most {} song at once", MusicCheck.most());
        KillClaude.LOGGER.info("[menuTest] {}", failed ? "FAIL" : "PASS");
        Minecraft.getInstance().stop();
    }

    private static void press(String key) {
        for (GuiEventListener widget : Minecraft.getInstance().screen.children()) {
            if (widget instanceof AbstractButton button && button.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals(key)) {
                check(button.active, key + " is greyed out");
                button.onPress();
                return;
            }
        }
        check(false, "no button " + key);
    }

    private static void check(boolean ok, String problem) {
        if (ok) return;
        failed = true;
        KillClaude.LOGGER.error("[menuTest] FAIL {}", problem);
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), text -> {});
    }
}
