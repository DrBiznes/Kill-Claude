package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.client.hubscreen.HubScreen;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.ranch.client.RanchPage;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * The rancher's book, the ranch's only menu (docs/RANCH.md §8): a row of tabs under Claude's line, and a {@link BookPage} for each. Claude says
 * what the mouse is on, and what to do next for somebody new. Its look: docs/HUD_AND_UI.md §2m.
 */
public final class RanchBookScreen extends HubScreen {
    private static final ResourceLocation SKIN = KcIds.id("textures/entity/claude/rancher.png");
    private static final int TAB_HIGH = 12, TAB_GAP = 2;
    /** The tabs, by id, in their order. The tailor's page has none. */
    private static final List<String> TABS = List.of(RanchBook.PETS, RanchBook.RANCH, "wanted", "skins");

    private final Map<String, BookPage> pages = new LinkedHashMap<>();
    private final PetsPage pets;
    private String open;
    private boolean still;

    RanchBookScreen(String page) {
        super(Component.translatable("killclaude.ranch.book.title"));
        pages.put(RanchBook.PETS, pets = new PetsPage(this));
        pages.put(RanchBook.RANCH, new RanchPage(this));
        pages.put("wanted", new WantedPage(this));
        pages.put("skins", new SkinsPage(this));
        pages.put(RanchBook.TAILOR, new TailorPage(this));
        open = pages.containsKey(page) ? page : RanchBook.PETS;
    }

    private BookPage page() {
        return pages.get(open);
    }

    /** Turns to one of yours. */
    void show(String key) {
        pets.pick(key);
        open = RanchBook.PETS;
    }

    /** For the robot: that page, and which of the three things about a pet, as if the mouse were nowhere. */
    public void turn(String page, int about) {
        open = page;
        still = true;
        pets.about(about);
        tick();
    }

    // ---- For the pages ------------------------------------------------------------------------------------

    public int left() {
        return x;
    }

    public int top() {
        return y;
    }

    /** He says this instead of the page's line until the next frame. */
    public void says(Component what) {
        about(Fonts.voice(what));
    }

    public void tooltip(List<Component> rows) {
        tip(rows);
    }

    Button button(Button button) {
        return addRenderableWidget(button);
    }

    // ---- The frame ----------------------------------------------------------------------------------------

    @Override
    protected ResourceLocation face() {
        return SKIN;
    }

    @Override
    protected Component line() {
        return Fonts.voice(page().line());
    }

    /** Whoever walks off while it is open is not at his desk any more. */
    @Override
    protected boolean here() {
        return Ranch.at(minecraft.player);
    }

    @Override
    protected @Nullable Component foot() {
        return page().foot();
    }

    @Override
    protected void layout() {
        pages.values().forEach(BookPage::layout);
        tick();
    }

    @Override
    public void tick() {
        super.tick();
        pages.forEach((id, page) -> page.tick(id.equals(open)));
    }

    private int tabWide() {
        return (inner() - (TABS.size() - 1) * TAB_GAP) / TABS.size();
    }

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (still) mouseX = mouseY = -1;
        int wide = tabWide();
        for (int i = 0; i < TABS.size(); i++) {
            int tx = x + PAD + i * (wide + TAB_GAP);
            boolean on = TABS.get(i).equals(open), over = in(mouseX, mouseY, tx, y + TOP, wide, TAB_HIGH);
            g.fill(tx + 1, y + TOP + 1, tx + wide - 1, y + TOP + TAB_HIGH - 1, on ? Ui.SLATE_2 : Ui.SLATE);
            Ui.edge(g, tx, y + TOP, wide, TAB_HIGH, on ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_3);
            Ui.fitted(g, font, Fonts.small(Component.translatable("killclaude.ranch.book.tab." + TABS.get(i))), tx + wide / 2, y + TOP + 3, wide - 4, 1, on ? Ui.IVORY : Ui.OAT_DARK, true);
        }
        page().draw(g, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < TABS.size(); i++) {
            if (!in(mouseX, mouseY, x + PAD + i * (tabWide() + TAB_GAP), y + TOP, tabWide(), TAB_HIGH)) continue;
            open = TABS.get(i);
            tick();
            click();
            return true;
        }
        if (page().click((int) mouseX, (int) mouseY)) {
            click();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return page().scroll((int) mouseX, (int) mouseY, scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
