package com.killclaude.playground.menu.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.Ui;
import com.killclaude.client.pack.ItemCard;
import com.killclaude.playground.menu.MenuPayload;
import com.killclaude.playground.menu.MenuPayload.Button;
import com.killclaude.playground.menu.MenuPayload.Page;
import com.killclaude.playground.menu.PressPayload;
import com.killclaude.playground.menu.PressedPayload;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Every button of the playground. On the left its parts and their pages, with the one you stand in opened; on the right the buttons of the
 * page you picked, or whatever fits the words you typed. Tap its key to open and close it, or hold the key and let go.
 */
final class MenuScreen extends Screen {
    private static final int MOST_WIDE = 480, MOST_TALL = 300, PAD = 8, LIST = 132, MODE = 20, CARD = 128, LINE = 13, TILE = 26, GAP = 3, TILE_WIDE = 100, HEAD = 22, FOOT = 14;
    /** Held longer than this, the key closes the menu when it is let go. */
    private static final long HELD = 350;
    private static final int RECENT = 9;
    private static final String LATELY = "lately";

    // Kept while you are in the world.
    private static final LinkedHashSet<String> recent = new LinkedHashSet<>();
    /** The page last looked at in each place, for coming back to it. */
    private static final Map<String, String> last = new HashMap<>();

    private record Tile(Page page, Button button) {
        String key() {
            return CreativePages.key(page, button);
        }
    }

    /** One line on the left: a part of the playground, or a page. */
    private record Line(String tab, @Nullable Page page) {}

    private final MenuPayload menu;
    private final Map<String, String> states = new HashMap<>();
    private final Set<String> open = new HashSet<>();
    private final long opened = Util.getMillis();
    private final String here;
    private String chosen;
    private String words = "", foundFor = "";
    private List<Tile> found = List.of();
    private EditBox search;
    private int x, y, w, h;
    private double listAt, tilesAt;
    private Component says = Component.empty();
    private boolean failed;
    private String flash = "";
    private long flashed;

    MenuScreen(MenuPayload menu) {
        super(Component.translatable("killclaude.playground.menu"));
        this.menu = menu;
        Page at = page(menu.here());
        here = at == null ? "" : at.tab();
        Page first = page(last.getOrDefault(menu.here(), menu.here()));
        chosen = first != null ? first.id() : recent.isEmpty() ? menu.pages().getFirst().id() : LATELY;
        Page shown = page(chosen);
        if (shown != null) open.add(shown.tab());
        if (!here.isEmpty()) open.add(here);
    }

    static void forget() {
        recent.clear();
        last.clear();
    }

    private @Nullable Page page(String id) {
        return menu.pages().stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
    }

    @Override
    protected void init() {
        w = Math.min(MOST_WIDE, width - 12);
        h = Math.min(MOST_TALL, height - 12);
        x = (width - w) / 2;
        y = (height - h) / 2;
        search = new EditBox(font, x + PAD, y + PAD, LIST, 14, Component.translatable("killclaude.playground.menu.search"));
        search.setHint(Component.translatable("killclaude.playground.menu.search"));
        search.setValue(words);
        search.setResponder(text -> {
            words = text;
            tilesAt = 0;
        });
        addRenderableWidget(search);
        // The page you are on is in sight.
        List<Line> lines = lines();
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).page() != null && lines.get(i).page().id().equals(chosen)) listAt = (i - 4) * LINE;
    }

    @Override
    protected void setInitialFocus() {}

    /** The world goes on. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- What is shown --------------------------------------------------------------------------

    private List<Line> lines() {
        List<Line> lines = new ArrayList<>();
        if (!recent.isEmpty()) lines.add(new Line(LATELY, null));
        List<String> tabs = menu.pages().stream().map(Page::tab).distinct().toList();
        for (String tab : tabs) {
            lines.add(new Line(tab, null));
            if (open.contains(tab)) for (Page page : menu.pages()) if (page.tab().equals(tab)) lines.add(new Line(tab, page));
        }
        return lines;
    }

    private boolean searching() {
        return !words.isBlank();
    }

    private List<Tile> tiles() {
        List<Tile> all = new ArrayList<>();
        if (searching()) {
            // Asked for several times a frame.
            if (words.equals(foundFor)) return found;
            String[] wanted = words.toLowerCase(Locale.ROOT).trim().split("\\s+");
            for (Page page : menu.pages()) for (Button button : page.buttons()) {
                String text = (page.title() + " " + button.label() + " " + button.sub()).toLowerCase(Locale.ROOT);
                boolean fits = true;
                for (String word : wanted) fits &= text.contains(word);
                if (fits) all.add(new Tile(page, button));
            }
            // What is called that comes before what only stands on a page called that.
            all.sort(java.util.Comparator.comparing(tile -> !tile.button().label().toLowerCase(Locale.ROOT).contains(wanted[0])));
            foundFor = words;
            found = all;
            return all;
        }
        if (chosen.equals(LATELY)) {
            for (String key : recent.reversed()) for (Page page : menu.pages()) for (Button button : page.buttons()) if (key.equals(CreativePages.key(page, button)) && all.stream().noneMatch(tile -> tile.key().equals(key))) all.add(new Tile(page, button));
            return all;
        }
        Page page = page(chosen);
        if (page != null) for (Button button : page.buttons()) all.add(new Tile(page, button));
        return all;
    }

    private int listTop() {
        return y + PAD + 18;
    }

    private int listTall() {
        return h - 2 * PAD - 18 - (modes() ? MODE + 4 : 0);
    }

    // Game modes, under the list. A run and the hub have their own.
    private static final GameType[] MODES = {GameType.CREATIVE, GameType.ADVENTURE, GameType.SPECTATOR};
    private static final ItemStack[] MODE_ICONS = {new ItemStack(Items.GRASS_BLOCK), new ItemStack(Items.IRON_SWORD), new ItemStack(Items.ENDER_EYE)};
    private static final String[] MODE_BUTTONS = {"player/build", "player/fight", "player/ghost"};

    private boolean modes() {
        return !menu.away();
    }

    private int modeAt(double mx, double my) {
        int wide = LIST / MODES.length;
        return modes() && in(mx, my, x + PAD, y + h - PAD - MODE, wide * MODES.length, MODE) ? (int) (mx - x - PAD) / wide : -1;
    }

    private void modes(GuiGraphics g, int mouseX, int mouseY) {
        if (!modes()) return;
        int wide = LIST / MODES.length, top = y + h - PAD - MODE, over = modeAt(mouseX, mouseY);
        for (int i = 0; i < MODES.length; i++) {
            int left = x + PAD + i * wide;
            boolean on = minecraft.gameMode.getPlayerMode() == MODES[i];
            g.fill(left, top, left + wide - 2, top + MODE, on ? Ui.CLAY : i == over ? Ui.SLATE_3 : Ui.SLATE_2);
            g.renderItem(MODE_ICONS[i], left + (wide - 18) / 2, top + 2);
        }
        if (over >= 0) g.renderTooltip(font, Component.translatable("killclaude.playground.mode." + MODES[over].getName()), mouseX, mouseY);
    }

    private int rightX() {
        return x + PAD + LIST + PAD;
    }

    private int rightWide() {
        return w - LIST - 3 * PAD;
    }

    private int tilesTop() {
        return y + PAD + HEAD;
    }

    private int tilesTall() {
        return h - 2 * PAD - HEAD - FOOT;
    }

    private int columns() {
        Page page = searching() ? null : page(chosen);
        return page != null && page.columns() > 0 ? page.columns() : Math.max(1, (rightWide() + GAP) / (TILE_WIDE + GAP));
    }

    private int tileWide() {
        return (rightWide() - 4 + GAP) / columns() - GAP;
    }

    private void keepInside() {
        listAt = Mth.clamp(listAt, 0, Math.max(0, lines().size() * LINE - listTall()));
        int rows = Mth.positiveCeilDiv(tiles().size(), columns());
        tilesAt = Mth.clamp(tilesAt, 0, Math.max(0, rows * (TILE + GAP) - GAP - tilesTall()));
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private @Nullable Line lineAt(double mx, double my) {
        if (!in(mx, my, x + PAD, listTop(), LIST, listTall())) return null;
        List<Line> lines = lines();
        int i = (int) ((my - listTop() + listAt) / LINE);
        return i < lines.size() ? lines.get(i) : null;
    }

    private @Nullable Tile tileAt(double mx, double my) {
        if (!in(mx, my, rightX(), tilesTop(), rightWide(), tilesTall())) return null;
        double dx = mx - rightX(), dy = my - tilesTop() + tilesAt;
        int column = (int) (dx / (tileWide() + GAP)), row = (int) (dy / (TILE + GAP)), i = row * columns() + column;
        if (column >= columns() || dx - column * (tileWide() + GAP) >= tileWide() || dy - row * (TILE + GAP) >= TILE) return null;
        List<Tile> tiles = tiles();
        return i < tiles.size() ? tiles.get(i) : null;
    }

    /** The one button at the top right: out of a run, or to the place this page is about. */
    private @Nullable Component go() {
        if (menu.away()) return Component.translatable("killclaude.playground.menu.back");
        Page page = searching() ? null : page(chosen);
        return page != null && page.place() ? Component.translatable("killclaude.playground.menu.go") : null;
    }

    private boolean overGo(double mx, double my) {
        Component go = go();
        if (go == null) return false;
        int wide = font.width(go) + 12;
        return in(mx, my, x + w - PAD - wide, y + PAD, wide, 16);
    }

    // ---- Drawing --------------------------------------------------------------------------------

    /** Only a light shade: you want to see what your buttons do. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0x40000000);
        Ui.panel(g, x, y, w, h, Ui.EDGE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        keepInside();
        super.render(g, mouseX, mouseY, partialTick);
        list(g, mouseX, mouseY);
        head(g, mouseX, mouseY);
        Tile over = buttons(g, mouseX, mouseY);
        int foot = y + h - PAD - 9;
        // The hint is drawn as it is: cutting it to a plain string would lose its keycaps.
        if (says.getString().isEmpty()) g.drawString(font, hint(), rightX(), foot, failed ? Ui.RED : Ui.PLATE, false);
        else g.drawString(font, Ui.fit(font, says.getString(), rightWide()), rightX(), foot, failed ? Ui.RED : Ui.PLATE, false);
        modes(g, mouseX, mouseY);
        if (over != null && !over.button().icon().isEmpty()) card(g, over.button().icon(), mouseX, mouseY);
    }

    /** The card the inventory shows, beside the mouse. */
    private void card(GuiGraphics g, ItemStack item, int mouseX, int mouseY) {
        int tall = Math.min(height - 8, ItemCard.height(item, CARD)), left = mouseX + 12 + CARD > width - 4 ? mouseX - 12 - CARD : mouseX + 12;
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        ItemCard.draw(g, item, 0, null, left, Mth.clamp(mouseY - 12, 4, Math.max(4, height - 4 - tall)), CARD, height - 8);
        g.pose().popPose();
    }

    private Component hint() {
        return Component.translatable(menu.away() ? "killclaude.playground.menu.away" : "killclaude.playground.menu.hint", KeyCaps.of(MenuClient.key()),
                KeyCaps.of(InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_TAB)));
    }

    private void list(GuiGraphics g, int mouseX, int mouseY) {
        int left = x + PAD, top = listTop();
        g.fill(left + LIST + PAD / 2 - 1, y + PAD, left + LIST + PAD / 2, y + h - PAD, Ui.SLATE_3);
        g.enableScissor(left, top, left + LIST, top + listTall());
        List<Line> lines = lines();
        Line over = lineAt(mouseX, mouseY);
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            int at = top + i * LINE - (int) listAt;
            if (at + LINE < top || at > top + listTall()) continue;
            boolean lately = line.tab().equals(LATELY), on = !searching() && (line.page() != null ? line.page().id().equals(chosen) : lately && chosen.equals(LATELY));
            if (on || line.equals(over)) g.fill(left, at, left + LIST, at + LINE - 1, on ? Ui.CLAY : Ui.SLATE_3);
            if (line.page() != null) {
                small(g, line.page().icon(), left + 9, at + 2);
                g.drawString(font, Ui.fit(font, line.page().title(), LIST - 24), left + 21, at + 2, on ? Ui.IVORY : Ui.OAT, false);
                continue;
            }
            String name = lately ? Component.translatable("killclaude.playground.menu.recent").getString() : line.tab();
            g.drawString(font, Component.literal(Ui.fit(font, name, LIST - 20)).withStyle(s -> s.withBold(true)), left + 9, at + 2, Ui.IVORY, false);
            if (!lately) g.drawString(font, open.contains(line.tab()) ? "-" : "+", left + 1, at + 2, Ui.PLATE, false);
            // You are here.
            if (line.tab().equals(here)) Ui.star(g, left + LIST - 11, at + 3, 3, Ui.CLAY);
        }
        g.disableScissor();
        bar(g, left + LIST - 1, top, listTall(), lines.size() * LINE, listAt);
    }

    private static void bar(GuiGraphics g, int x, int y, int tall, int all, double at) {
        if (all <= tall) return;
        int size = Math.max(10, tall * tall / all);
        g.fill(x, y + (int) (at * (tall - size) / (all - tall)), x + 2, y + (int) (at * (tall - size) / (all - tall)) + size, Ui.PLATE);
    }

    private static void small(GuiGraphics g, ItemStack item, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.5f, 0.5f, 0.5f);
        g.renderItem(item, 0, 0);
        g.pose().popPose();
    }

    private void head(GuiGraphics g, int mouseX, int mouseY) {
        Page page = page(chosen);
        Component title = searching() ? Component.translatable("killclaude.playground.menu.found", tiles().size()) : page == null ? Component.translatable("killclaude.playground.menu.recent") : Component.literal(page.title());
        g.drawString(font, title.copy().withStyle(s -> s.withBold(true)), rightX(), y + PAD + 4, Ui.IVORY, false);
        Component go = go();
        if (go == null) return;
        int wide = font.width(go) + 12, left = x + w - PAD - wide;
        g.fill(left, y + PAD, left + wide, y + PAD + 16, overGo(mouseX, mouseY) ? Ui.CLAY : Ui.SLATE_3);
        g.drawString(font, go, left + 6, y + PAD + 4, Ui.IVORY, false);
    }

    private @Nullable Tile buttons(GuiGraphics g, int mouseX, int mouseY) {
        List<Tile> tiles = tiles();
        Tile over = tileAt(mouseX, mouseY);
        int wide = tileWide(), top = tilesTop();
        // On pages that mix them, where it is from is worth more than what it does.
        boolean mixed = searching() || chosen.equals(LATELY);
        g.enableScissor(rightX(), top, rightX() + rightWide(), top + tilesTall());
        for (int i = 0; i < tiles.size(); i++) {
            Tile tile = tiles.get(i);
            int tx = rightX() + i % columns() * (wide + GAP), ty = top + i / columns() * (TILE + GAP) - (int) tilesAt;
            if (ty + TILE < top || ty > top + tilesTall()) continue;
            boolean lit = tile.key().equals(flash) && Util.getMillis() - flashed < 250;
            g.fill(tx, ty, tx + wide, ty + TILE, lit ? Ui.CLAY : tile.equals(over) ? Ui.SLATE_3 : Ui.SLATE_2);
            if (tile.equals(over)) Ui.edge(g, tx, ty, wide, TILE, Ui.CLAY);
            int text = tx + 5;
            if (!tile.button().icon().isEmpty()) {
                g.renderItem(tile.button().icon(), tx + 4, ty + 5);
                text = tx + 24;
            }
            int room = tx + wide - 3 - text;
            String sub = tile.button().isSwitch() ? states.getOrDefault(tile.key(), tile.button().sub()) : mixed && !tile.button().sub().isEmpty() ? tile.page().title() + ", " + tile.button().sub() : mixed ? tile.page().title() : tile.button().sub();
            g.drawString(font, Ui.fit(font, tile.button().label(), room), text, ty + (sub.isEmpty() ? 9 : 4), Ui.IVORY, false);
            g.drawString(font, Ui.fit(font, sub, room), text, ty + 14, tile.button().isSwitch() && !lit ? Ui.CLAY_LIGHT : lit ? Ui.IVORY : Ui.OAT_DARK, false);
        }
        g.disableScissor();
        bar(g, x + w - PAD - 2, top, tilesTall(), Mth.positiveCeilDiv(tiles.size(), columns()) * (TILE + GAP), tilesAt);
        return over;
    }

    // ---- For the robot (MenuRobot) ---------------------------------------------------------------

    String chosen() {
        return chosen;
    }

    /** Clicks where a button is drawn, scrolled into sight first. */
    void clickOn(String key) {
        List<Tile> tiles = tiles();
        for (int i = 0; i < tiles.size(); i++) {
            if (!tiles.get(i).key().equals(key)) continue;
            int row = i / columns() * (TILE + GAP);
            tilesAt = row;
            keepInside();
            mouseClicked(rightX() + i % columns() * (tileWide() + GAP) + 5, tilesTop() + row - tilesAt + 5, 0);
            return;
        }
    }

    // ---- Mouse and keys -------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        setFocused(null);
        Line line = lineAt(mouseX, mouseY);
        if (line != null) {
            if (line.page() != null) choose(line.page().id());
            else if (line.tab().equals(LATELY)) choose(LATELY);
            else if (!open.remove(line.tab())) {
                open.add(line.tab());
                menu.pages().stream().filter(p -> p.tab().equals(line.tab())).findFirst().ifPresent(p -> choose(p.id()));
            }
            click();
            return true;
        }
        int mode = modeAt(mouseX, mouseY);
        if (mode >= 0) {
            click();
            MenuClient.send(MODE_BUTTONS[mode]);
            return true;
        }
        if (overGo(mouseX, mouseY)) {
            click();
            MenuClient.send(menu.away() ? PressPayload.BACK : PressPayload.GO + chosen);
            return true;
        }
        Tile tile = tileAt(mouseX, mouseY);
        if (tile == null) return false;
        press(tile);
        return true;
    }

    private void choose(String page) {
        chosen = page;
        words = "";
        search.setValue("");
        tilesAt = 0;
        if (!page.equals(LATELY)) last.put(menu.here(), page);
    }

    private void press(Tile tile) {
        click();
        flash = tile.key();
        flashed = Util.getMillis();
        // On its own page the order would change under the mouse.
        if (searching() || !chosen.equals(LATELY)) {
            recent.remove(tile.key());
            recent.add(tile.key());
            if (recent.size() > RECENT) recent.removeFirst();
        }
        MenuClient.send(tile.key());
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    void states(Map<String, String> now) {
        states.putAll(now);
    }

    /** For the robot. */
    String shown(String key) {
        for (Page page : menu.pages()) for (Button button : page.buttons()) if (key.equals(page.id() + "/" + button.id())) return states.getOrDefault(key, button.sub());
        return "";
    }

    /** What the server made of it. */
    void pressed(PressedPayload payload) {
        says = payload.says();
        failed = !payload.success();
        if (payload.close()) onClose();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        if (mouseX < rightX()) listAt -= dy * LINE * 2;
        else tilesAt -= dy * (TILE + GAP);
        keepInside();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (search.isFocused()) {
            if (key == GLFW.GLFW_KEY_ENTER && searching() && !tiles().isEmpty()) {
                press(tiles().getFirst());
                return true;
            }
            // The first time out of the box, the second time out of the menu.
            if (key == GLFW.GLFW_KEY_ESCAPE && searching()) {
                search.setValue("");
                return true;
            }
            return super.keyPressed(key, scan, modifiers);
        }
        if (MenuClient.key().matches(key, scan) || minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_TAB || key == GLFW.GLFW_KEY_F && hasControlDown()) {
            setFocused(search);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        if (!search.isFocused() && MenuClient.key().matches(key, scan) && Util.getMillis() - opened > HELD) {
            onClose();
            return true;
        }
        return super.keyReleased(key, scan, modifiers);
    }
}
