package com.killclaude.client.menu;

import com.killclaude.KcIds;
import com.killclaude.changelog.client.ChangelogScreen;
import com.killclaude.changelog.client.News;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.client.menu.workshop.Workshop;
import com.killclaude.credits.client.CreditsScreen;
import com.killclaude.world.Home;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.gui.ModListScreen;
import org.jetbrains.annotations.Nullable;

/**
 * The main menu (docs/HUD_AND_UI.md §6): Claude at his workbench ({@link Workshop}), and his drawing of a house whose rooms are the
 * buttons ({@link FloorPlan}). It has two looks, like the hub: until this save has beaten the game it is a botched ClaudeCraft at night,
 * and afterwards a clean Kill Claude in the morning.
 */
public final class MainMenuScreen extends TitleScreen {
    private static final ResourceLocation LOGO_BEFORE = KcIds.id("textures/gui/title/logo_before.png");
    private static final ResourceLocation LOGO_AFTER = KcIds.id("textures/gui/title/logo_after.png");
    private static final int LOGO_W = 240, LOGO_H = 60;
    static final int SHEET_W = 228, SHEET_H = 180, LEFT = 8;
    /** From the sheet's corner to that of the first room. */
    static final int ROOMS_X = 6, ROOMS_Y = 4;
    private static final int BUBBLE = 104;
    /** Seconds he keeps talking when nobody points at anything. */
    private static final float SAY = 4.5f;

    /** The lamp is off until the first key, once each time the game is started. */
    private static boolean awake;

    private final long opened = Util.getMillis();
    private final boolean calm;
    private Workshop workshop;
    private long last = opened;
    private float sinceLight;

    private boolean saved;
    private FloorPlan plan;
    private int top;
    private @Nullable FloorPlan.Room pointed;
    private @Nullable Component said;
    private float saidFor;
    private boolean greeted;
    private int asked;

    /** What happens at the end of the way into the little world. */
    private @Nullable Runnable then;
    private float dive;

    public MainMenuScreen() {
        Menus.refresh();
        calm = Minecraft.getInstance().options.panoramaSpeed().get() < 0.01;
        setLook();
    }

    private void setLook() {
        saved = Menus.saved();
        workshop = new Workshop(saved, calm);
        if (awake) workshop.light(false);
        greeted = false;
        sinceLight = 0;
        said = null;
    }

    @Override
    protected void init() {
        // No super: that is Minecraft's own menu.
        top = Math.max(0, (height - LOGO_H - SHEET_H + 4) / 3);
        int x = LEFT + ROOMS_X, y = sheetY() + ROOMS_Y;
        plan = new FloorPlan(x + 72, y + 40);
        Component left = Menus.leftRun();
        if (left != null) {
            room("continue", x, y, 136, 58, "player", () -> into(Home.Door.CONTINUE)).big().under(left).tip(Component.translatable("killclaude.menu.continue.tip"));
            room("play", x, y + 58, 74, 42, "player", () -> into(Home.Door.SOLO));
        } else room("play", x, y, 136, 58, "player", () -> into(Home.Door.SOLO)).big();
        FloorPlan.Room host = room("multiplayer", x + 136, y, 80, 58, "party", () -> into(Home.Door.LOBBY));
        int joinX = left != null ? 74 : 0, groundX = left != null ? 150 : 88;
        FloorPlan.Room join = room("join", x + joinX, y + 58, groundX - joinX, 42, "mail", () -> minecraft.setScreen(new JoinFriendScreen(this)));
        if (!minecraft.allowsMultiplayer()) {
            host.active = join.active = false;
            host.tip(Component.translatable("title.multiplayer.disabled"));
            join.tip(Component.translatable("title.multiplayer.disabled"));
        } else {
            host.tip(Component.translatable("killclaude.menu.multiplayer.tip"));
            join.tip(Component.translatable("killclaude.menu.join.tip"));
        }
        room("playground", x + groundX, y + 58, 216 - groundX, 42, "target", Menus::openPlayground).tip(Component.translatable("killclaude.menu.playground.tip"));

        int[] walls = saved ? new int[] {0, 54, 104, 144} : new int[] {0, 78, 150, 216};
        room("settings", x, y + 100, walls[1], 40, "gear", () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        room("credits", x + walls[1], y + 100, walls[2] - walls[1], 40, "star", () -> minecraft.setScreen(new CreditsScreen(this, saved)));
        room("quit", x + walls[2], y + 100, walls[3] - walls[2], 40, "door", minecraft::stop);
        if (saved) room("ask", x + 148, y + 102, 68, 38, null, this::ask).empty();

        int toolY = y + 147;
        tool(x + 4, toolY, Component.translatable("options.language.title"), ResourceLocation.withDefaultNamespace("icon/language"), true,
                b -> minecraft.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager())));
        tool(x + 27, toolY, Component.translatable("options.accessibility.title"), ResourceLocation.withDefaultNamespace("icon/accessibility"), true,
                b -> minecraft.setScreen(new AccessibilityOptionsScreen(this, minecraft.options)));
        tool(x + 50, toolY, Component.translatable("fml.menu.mods"), FloorPlan.icon("mods"), false, b -> minecraft.setScreen(new ModListScreen(this)));
        // Beside the version it tells about. Its dot stays until this version's notes have been opened.
        tool(x + 73, toolY, Component.translatable("killclaude.menu.news"), FloorPlan.icon("news"), false, b -> minecraft.setScreen(new ChangelogScreen(this))).dot(News.unread());

        if (!FMLEnvironment.production) {
            addRenderableWidget(Button.builder(Component.translatable("killclaude.menu.dev_worlds"), b -> minecraft.setScreen(new SelectWorldScreen(this)))
                    .bounds(width - 84, 4, 80, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("killclaude.menu.dev_flip"), b -> {
                Menus.flip();
                setLook();
                rebuildWidgets();
            }).bounds(width - 84, 27, 80, 20).build());
        }
        showWidgets(awake && then == null);
    }

    int sheetY() {
        return top + LOGO_H - 4;
    }

    private FloorPlan.Room room(String id, int x, int y, int w, int h, @Nullable String icon, Runnable press) {
        return addRenderableWidget(plan.add(new FloorPlan.Room(id, x, y, w, h, Component.translatable("killclaude.menu." + id), icon, b -> {
            if (then == null) press.run();
        })));
    }

    private FloorPlan.Tool tool(int x, int y, Component text, ResourceLocation icon, boolean coloured, Button.OnPress press) {
        return addRenderableWidget(new FloorPlan.Tool(x, y, text, icon, coloured, press));
    }

    private void showWidgets(boolean show) {
        for (GuiEventListener one : children()) if (one instanceof AbstractWidget widget) widget.visible = show;
    }

    // ---- What Claude says --------------------------------------------------------------------------

    private void say(@Nullable Component text) {
        said = text;
        saidFor = 0;
    }

    /** A new line from the host each time the menu opens. */
    private Component greeting() {
        List<Component> lines = lines("killclaude.menu.line." + (saved ? "after." : "before."));
        return lines.isEmpty() ? Component.empty() : lines.get((int) Math.floorMod(opened, (long) lines.size()));
    }

    /** The empty room: he asks you what to build, and has ideas. */
    private void ask() {
        List<Component> ideas = lines("killclaude.menu.idea.");
        if (!ideas.isEmpty()) say(ideas.get(asked++ % ideas.size()));
    }

    private static List<Component> lines(String key) {
        List<Component> lines = new ArrayList<>();
        for (int i = 1; I18n.exists(key + i); i++) lines.add(Component.translatable(key + i));
        return lines;
    }

    private void talk(float dt) {
        FloorPlan.Room now = awake && then == null ? plan.pointed() : null;
        if (now != pointed) {
            pointed = now;
            workshop.point(now == null ? null : now.id);
            String key = now == null ? "" : "killclaude.menu.say." + now.id;
            say(I18n.exists(key) ? Component.translatable(key) : null);
            if (now != null) greeted = true;
        }
        if (!awake) return;
        sinceLight += dt;
        if (!greeted && sinceLight > 0.9f) {
            greeted = true;
            say(greeting());
        }
        if (workshop.puzzled()) say(Component.translatable("killclaude.menu.line.gray"));
        if (said != null && pointed == null && (saidFor += dt) > SAY) say(null);
        workshop.talking(said != null);
    }

    // ---- The lamp, and the way in --------------------------------------------------------------------

    private void wake() {
        awake = true;
        workshop.light(true);
        showWidgets(true);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!awake) {
            wake();
            return true;
        }
        return then != null || super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (!awake) {
            wake();
            return true;
        }
        return then != null || super.mouseClicked(x, y, button);
    }

    private void into(Home.Door door) {
        awake = true;
        if (calm) {
            Menus.play(door);
            return;
        }
        then = () -> Menus.play(door);
        dive = 0;
        say(null);
        workshop.light(false);
        workshop.dive();
        showWidgets(false);
    }

    @Override
    public void tick() {
        if (then == null || dive < 1) return;
        Runnable go = then;
        then = null;
        go.run();
        // Back here it is as before, whatever comes in between.
        if (minecraft.screen != this) setLook();
        else showWidgets(true);
    }

    // ---- Drawing -----------------------------------------------------------------------------------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        float dt = Math.min(0.1f, (now - last) / 1000f);
        last = now;
        talk(dt);
        workshop.step(dt);
        if (then != null) dive += dt;

        g.flush();
        // The bench belongs in the middle of what the plan leaves free.
        workshop.draw((LEFT + SHEET_W + width) / 2f / width, (width - LEFT - SHEET_W) / (float) height);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        if (then == null) front(g, mouseX, mouseY, partialTick);
        else g.fill(0, 0, width, height, Math.round(255 * Mth.clamp((dive - 0.5f) / 0.4f, 0, 1)) << 24 | Ui.IVORY & 0xFFFFFF);
    }

    /**
     * For a screen that lays another sheet where the plan lies ({@link JoinFriendScreen}): the bench goes on behind it, with the logo, the
     * dark and what he says. It must pass on {@code resize}, or this is drawn for the window's old size.
     */
    void behind(GuiGraphics g, @Nullable Component line) {
        long now = Util.getMillis();
        float dt = Math.min(0.1f, (now - last) / 1000f);
        last = now;
        said = line;
        workshop.talking(line != null);
        workshop.step(dt);
        g.flush();
        workshop.draw((LEFT + SHEET_W + width) / 2f / width, (width - LEFT - SHEET_W) / (float) height);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        dark(g);
        if (finePrint(g)) {
        } else if (sheetY() + SHEET_H + 22 <= height) legal(g, 6, 2);
        else legal(g, LEFT + SHEET_W + 10, 3);
        bubble(g);
    }

    /** Coming back from such a screen: he answers anew to whatever is pointed at. */
    void front() {
        pointed = null;
        say(null);
    }

    /** Dark behind the plan, clear over the bench, and the logo. */
    private void dark(GuiGraphics g) {
        int dark = Math.max(240, width * 55 / 100);
        for (int x = 0; x < dark; x += 4) g.fill(x, 0, x + 4, height, (int) (0xC0 * (1 - x / (float) dark)) << 24 | 0x0D0A10);
        g.fillGradient(0, height * 86 / 100, width, height, 0x000D0A10, 0xB00D0A10);
        RenderSystem.enableBlend();
        ResourceLocation logo = saved ? LOGO_AFTER : LOGO_BEFORE;
        g.blit(logo, LEFT + (saved ? 4 : 0), top - 3, LOGO_W, LOGO_H, 0, 0, 1, 1, 1, 1);
    }

    private void front(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        dark(g);
        if (!awake) {
            Component text = Fonts.display(Component.translatable("killclaude.menu.wake"));
            g.pose().pushPose();
            g.pose().translate(LEFT + LOGO_W / 2f - font.width(text), top + 128, 0);
            g.pose().scale(2, 2, 1);
            g.drawString(font, text, 0, 0, Ui.IVORY);
            g.pose().popPose();
            if (!finePrint(g)) legal(g, 6, 9);
            return;
        }

        int y = sheetY();
        FloorPlan.sheet(g, LEFT, y, SHEET_W, SHEET_H);
        int noteX = LEFT + ROOMS_X + 101, noteY = y + ROOMS_Y + 152;
        String version = "Kill Claude " + News.version();
        g.fill(noteX - 1, noteY - 4, noteX, noteY + 23, FloorPlan.SOFT);
        g.drawString(font, Fonts.small(version), noteX + 5, noteY - 1, FloorPlan.LINE, false);
        // The name of the small button you point at is written here, where it covers no room.
        Component tool = null;
        for (GuiEventListener one : children()) if (one instanceof FloorPlan.Tool button && button.lit()) tool = button.getMessage();
        if (tool == null) g.drawString(font, Fonts.small(Component.translatable("killclaude.menu.drawn_by")), noteX + 5, noteY + 11, FloorPlan.SOFT, false);
        else g.drawString(font, Ui.fit(font, tool.getString(), LEFT + SHEET_W - 4 - noteX - 5), noteX + 5, noteY + 12, Ui.IVORY, false);

        if (finePrint(g)) {
        } else if (y + SHEET_H + 22 <= height) legal(g, 6, 2);
        else legal(g, LEFT + SHEET_W + 10, 3);
        bubble(g);
        renderables.forEach(r -> r.render(g, mouseX, mouseY, partialTick));
        plan.head(g);
    }

    /**
     * The legal line under the plan and as wide as it, where it lies on the dark and not on the bench. Where the full size has no room it is
     * written smaller, in whole screen pixels so that it stays sharp.
     *
     * @return false if there is no room under the plan even for the smallest
     */
    private boolean finePrint(GuiGraphics g) {
        int scale = (int) minecraft.getWindow().getGuiScale(), under = sheetY() + SHEET_H + 6;
        for (int pixels = scale; pixels >= 1; pixels--) {
            float size = pixels / (float) scale;
            List<FormattedCharSequence> lines = font.split(Fonts.small(Component.translatable("killclaude.menu.legal")), (int) (SHEET_W / size));
            if (under + lines.size() * 10 * size > height) continue;
            g.pose().pushPose();
            g.pose().translate(LEFT, under, 0);
            g.pose().scale(size, size, 1);
            for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), 0, i * 10, 0xFFA59C90);
            g.pose().popPose();
            return true;
        }
        return false;
    }

    /** At the bottom right. A small window has no room for it under or beside the plan, and shows it only before the lamp is on. */
    private void legal(GuiGraphics g, int from, int most) {
        List<FormattedCharSequence> lines = font.split(Fonts.small(Component.translatable("killclaude.menu.legal")), Math.min(400, width - from - 6));
        if (lines.size() > most) return;
        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence text = lines.get(i);
            g.drawString(font, text, width - 6 - font.width(text), height - 12 - (lines.size() - 1 - i) * 10, 0xFFA59C90);
        }
    }

    private void bubble(GuiGraphics g) {
        if (said == null) return;
        // Never over the plan: in a narrow window it has more and shorter lines.
        int from = LEFT + SHEET_W + 6;
        List<FormattedCharSequence> lines = font.split(Fonts.voice(said), Mth.clamp(width - 4 - from - 9, 40, BUBBLE));
        int w = lines.stream().mapToInt(font::width).max().orElse(0) + 9, h = lines.size() * 10 + 7;
        float[] mouth = workshop.mouth();
        int x = Math.max(from, Math.min(Math.round(mouth[0] * width - w / 2f), width - 4 - w)), y = Math.max(FMLEnvironment.production ? 4 : 50, Math.round(mouth[1] * height) - h);
        g.fill(x, y, x + w, y + h, Ui.CLAY);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, Ui.SLATE);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), x + 5, y + 5 + i * 10, Ui.IVORY, false);
    }

    /** For tests and pictures: the gray block, now. */
    public Workshop workshop() {
        return workshop;
    }
}
