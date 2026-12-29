package com.killclaude.meta.unlock.client;

import com.killclaude.client.hubscreen.Grid;
import com.killclaude.client.hubscreen.HubScreen;
import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.meta.unlock.Catalogue;
import com.killclaude.meta.unlock.Catalogue.Section;
import com.killclaude.meta.unlock.Catalogue.Shown;
import com.killclaude.meta.unlock.Ledger;
import com.killclaude.meta.unlock.Unlocked;
import com.killclaude.meta.unlock.Unlocks;
import com.killclaude.world.hub.client.HubClient;
import com.killclaude.world.hub.keepsakes.Trophies;
import com.killclaude.world.hub.keepsakes.Trophies.Trophy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The storekeeper's ledger (docs/UNLOCKS.md §4): a page for each aisle of the great hall and one for the milestones. On the left
 * everything of that page, in the middle the one you picked, on the right what it does, what it asks for and how far you are. What
 * is not yours yet is a gray shape without a name, as on the walls. Its look: docs/HUD_AND_UI.md §2n.
 */
public final class LedgerScreen extends HubScreen {
    /** The first three are the hall's aisles, in the order of {@link Section}. */
    public enum Page { WEAPONS, ITEMS, RARE_ITEMS, MILESTONES }

    private enum Show { ALL, TODO, DONE }

    /**
     * One line of the ledger.
     *
     * @param title the achievement's name, or null for what is there from the start
     * @param words what it says of itself, only once it is yours
     * @param task  what to do for it, or null
     */
    private record Row(String id, ItemStack stack, int colour, boolean have, Component name, Component kind, @Nullable Component title, List<Component> words, @Nullable Component task, int done, int need) {}

    private static final int TAB_TALL = 13, STAGE = 96, IDLE_LINES = 4;
    private static final Map<String, ItemStack> STACKS = new HashMap<>();

    private final Grid grid = new Grid(6, 6, 20, 20);
    private final int idle = (int) (Util.getMillis() / 1000 % IDLE_LINES) + 1;
    private Page page;
    private Show show = Show.ALL;
    private String picked = "";
    private List<Row> rows = List.of();

    public LedgerScreen() {
        this(Page.WEAPONS);
    }

    public LedgerScreen(Page page) {
        super(Component.translatable("killclaude.ledger.title"));
        this.page = page;
    }

    private static Component words(String key, Object... with) {
        return Component.translatable("killclaude.ledger." + key, with);
    }

    private static String lower(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    @Override
    protected ResourceLocation face() {
        return HubClient.skin(Ledger.STOREKEEPER);
    }

    @Override
    protected Component line() {
        return words("says.idle." + idle);
    }

    @Override
    protected boolean here() {
        return Ledger.at(minecraft.player);
    }

    @Override
    protected Component foot() {
        Unlocked mine = MyProfile.get(Unlocked.PART);
        return words("foot", Catalogue.count(mine), Catalogue.all().size(), Trophies.ALL.stream().filter(t -> t.earned(mine)).count(), Trophies.ALL.size());
    }

    @Override
    protected void layout() {
        grid.at(x + PAD, bodyY() + TAB_TALL + GAP);
    }

    // ---- What is on a page ----------------------------------------------------------------------

    private static Row row(Shown shown, Unlocked mine) {
        boolean have = mine.has(shown.id());
        Unlocks.Goal goal = Unlocks.goal(shown.id());
        return new Row(shown.id(), STACKS.computeIfAbsent(shown.id(), id -> shown.stack().get()), 0xFF000000 | shown.tier().color, have,
                have ? shown.name() : Component.translatable("killclaude.unlock.hidden"), Component.translatable("killclaude.tier." + lower(shown.tier())),
                goal == null ? null : Unlocks.title(shown.id()), have ? Collection.words(shown) : List.of(), goal == null ? null : goal.hint(),
                goal == null ? 0 : Math.min(goal.times(), mine.count(goal.deed())), goal == null ? 0 : goal.times());
    }

    private static Row row(Trophy trophy, Unlocked mine) {
        boolean have = trophy.earned(mine);
        return new Row(trophy.id(), STACKS.computeIfAbsent("milestone." + trophy.id(), id -> trophy.looks().get()), Ui.CLAY, have,
                have ? trophy.title() : Component.translatable("killclaude.unlock.hidden"), words("milestone"), null, have ? List.of(trophy.card()) : List.of(), trophy.hint(),
                Math.min(trophy.times(), mine.count(trophy.deed().id())), trophy.times());
    }

    private static List<Row> all(Page page, Unlocked mine) {
        if (page == Page.MILESTONES) return Trophies.ALL.stream().map(trophy -> row(trophy, mine)).toList();
        return Catalogue.of(Section.values()[page.ordinal()]).stream().map(shown -> row(shown, mine)).toList();
    }

    private @Nullable Row one() {
        return rows.stream().filter(row -> row.id().equals(picked)).findFirst().orElse(rows.isEmpty() ? null : rows.getFirst());
    }

    // ---- Drawing --------------------------------------------------------------------------------

    private int tabWide() {
        return 68;
    }

    private int tabX(int index) {
        return x + PAD + index * (tabWide() + 2);
    }

    private int showX() {
        return x + WIDE - PAD - 76;
    }

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Unlocked mine = MyProfile.get(Unlocked.PART);
        List<Row> every = all(page, mine);
        rows = every.stream().filter(row -> show == Show.ALL || row.have() == (show == Show.DONE)).toList();
        int top = bodyY();
        for (Page tab : Page.values()) {
            int tx = tabX(tab.ordinal());
            boolean over = in(mouseX, mouseY, tx, top, tabWide(), TAB_TALL);
            tab(g, tx, top, tabWide(), words("page." + lower(tab)), tab == page, over);
            if (over) {
                List<Row> its = tab == page ? every : all(tab, mine);
                about(words("says.page." + lower(tab), its.stream().filter(Row::have).count(), its.size()));
            }
        }
        boolean overShow = in(mouseX, mouseY, showX(), top, 76, TAB_TALL);
        tab(g, showX(), top, 76, words("show." + lower(show)), false, overShow);
        if (overShow) about(words("says.show"));

        Row one = one();
        int index = one == null ? -1 : rows.indexOf(one);
        int under = grid.draw(g, mouseX, mouseY, rows.size(), index, i -> rows.get(i).have() ? rows.get(i).colour() : Ui.SLATE_3, (gg, i, cx, cy, over) -> {
            Row row = rows.get(i);
            // A long gun stays in its own cell.
            gg.enableScissor(cx + 1, cy + 1, cx + grid.cellWide() - 1, cy + grid.cellTall() - 1);
            if (!row.have()) gg.setColor(0.3f, 0.3f, 0.3f, 1);
            gg.renderFakeItem(row.stack(), cx + 2, cy + 2);
            gg.flush();
            gg.setColor(1, 1, 1, 1);
            gg.disableScissor();
        });
        if (under >= 0) {
            Row row = rows.get(under);
            about(row.have() ? words("says.have", row.name()) : row.need() > 1 ? words("says.far", row.done(), row.need()) : words("says.todo"));
        }
        if (rows.isEmpty()) Parts.text(g, font, words("none." + lower(show)), x + PAD + 4, bodyY() + TAB_TALL + GAP + 6, grid.wide() - 8, 4, Ui.SLATE_3);

        int sy = top + TAB_TALL + GAP, tall = grid.tall(), sx = x + PAD + grid.wide() + GAP + 4;
        Parts.stage(g, font, sx, sy, STAGE, tall, one == null);
        if (one == null) return;
        Parts.item(g, sx, sy, STAGE, tall, one.stack(), !one.have());
        Parts.captions(g, font, sx, sy, STAGE, tall, one.name(), one.have() ? one.colour() : Ui.PLATE, one.kind());

        int rx = sx + STAGE + GAP + 2, rw = x + WIDE - PAD - rx, ty = sy + 1;
        if (one.title() != null) ty = Parts.text(g, font, one.title(), rx, ty, rw, 2, Ui.CLAY_LIGHT) + 3;
        for (Component words : one.words()) ty = Parts.text(g, font, words, rx, ty, rw, 5, Ui.IVORY) + 3;
        if (one.task() != null) {
            Parts.heading(g, font, words(one.have() ? "task.done" : "task"), rx, ty + 2);
            ty = Parts.text(g, font, one.task(), rx, ty + 13, rw, 3, one.have() ? Ui.PLATE : Ui.IVORY) + 3;
            if (one.need() > 1 || !one.have()) Parts.progress(g, font, rx, ty, rw, one.have() ? one.need() : one.done(), Math.max(1, one.need()));
        } else {
            Parts.heading(g, font, words("task.none"), rx, ty + 2);
        }
        if (one.have()) Ui.star(g, sx + STAGE - 12, sy + 4, 3, Ui.CLAY_LIGHT);
    }

    private void tab(GuiGraphics g, int tx, int ty, int wide, Component label, boolean on, boolean over) {
        g.fill(tx + 1, ty + 1, tx + wide - 1, ty + TAB_TALL - 1, on ? Ui.SLATE_3 : Ui.SLATE_2);
        Ui.edge(g, tx, ty, wide, TAB_TALL, on ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_3);
        g.drawCenteredString(font, Ui.fit(font, label.getString(), wide - 4), tx + wide / 2, ty + 3, on ? Ui.IVORY : Ui.OAT_DARK);
    }

    // ---- The mouse ------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int top = bodyY();
        for (Page tab : Page.values()) {
            if (!in(mouseX, mouseY, tabX(tab.ordinal()), top, tabWide(), TAB_TALL)) continue;
            turn(tab);
            return true;
        }
        if (in(mouseX, mouseY, showX(), top, 76, TAB_TALL)) {
            show = Show.values()[(show.ordinal() + 1) % Show.values().length];
            grid.top();
            click();
            return true;
        }
        int at = grid.at(mouseX, mouseY, rows.size());
        if (at >= 0) {
            picked = rows.get(at).id();
            click();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Another page, also for the robot. */
    public void turn(Page to) {
        page = to;
        picked = "";
        grid.top();
        click();
    }

    /** For the robot: the first one of this page that is, or is not, yours. */
    public void pick(boolean have) {
        all(page, MyProfile.get(Unlocked.PART)).stream().filter(row -> row.have() == have).findFirst().ifPresent(row -> picked = row.id());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return grid.scrolled(mouseX, mouseY, scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
