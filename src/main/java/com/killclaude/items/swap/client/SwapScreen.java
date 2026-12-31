package com.killclaude.items.swap.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.Ui;
import com.killclaude.client.pack.ItemCard;
import com.killclaude.client.pack.PackGrid;
import com.killclaude.items.ItemKind;
import com.killclaude.items.StatPreview;
import com.killclaude.items.swap.SwapChoicePayload;
import com.killclaude.items.swap.SwapPayload;
import com.killclaude.items.swap.SwapStatsPayload;
import com.killclaude.items.swap.Swaps;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * No room for it (HUD_AND_UI §2k): what you carry, and beside it what the swap does: your numbers before and after, and the
 * cards of what you lose and what you get side by side. One click swaps. In the middle of the screen, where the mouse is
 * anyway; the game goes on round it. A window too narrow for three columns has your things on top.
 */
public final class SwapScreen extends Screen {
    private static final int TOP = 8, PAD = 7, HEAD = 19, WIDEST = 200, NARROWEST = 120, GAP = 4, STRIP = 18, COLUMNS = 6, HOTBAR = 5, CELL_WIDE = 100, LINE = 10;
    private static final int BETTER = 0xFF7BD88F;
    /** The click that opened it, or the second half of a double click, must not destroy anything. */
    private static final int DEAF_MILLIS = 250;
    /** How much smaller the two cards may be drawn before any of their text is left out. */
    private static final float[] SIZES = {1, 0.85f, 0.75f, 0.66f, 0.5f};

    /** One of the numbers. The first {@link #ALWAYS} always show, the others only when the swap changes them. */
    private record Row(String key, Function<StatPreview.Numbers, Float> value, Function<Float, String> text) {}

    private static final int ALWAYS = 6;
    private static final Function<Float, String> SHARE = v -> Math.round(v * 100) + "%";
    private static final List<Row> ROWS = List.of(
            new Row("damage", StatPreview.Numbers::damage, SHARE),
            new Row("rate", StatPreview.Numbers::rate, SHARE),
            new Row("crit", StatPreview.Numbers::crit, SHARE),
            new Row("reload", StatPreview.Numbers::reload, SHARE),
            new Row("guard", StatPreview.Numbers::guard, SHARE),
            new Row("speed", StatPreview.Numbers::speed, SHARE),
            new Row("health", StatPreview.Numbers::health, v -> number(v / 2)),
            new Row("crit_damage", StatPreview.Numbers::critDamage, SHARE),
            new Row("luck", StatPreview.Numbers::luck, SwapScreen::number));

    private final SwapPayload offer;
    /** Whether what goes is destroyed, or only dropped. */
    private final boolean destroys;
    private final long opened = Util.getMillis();
    /** Laid out anew each frame, as items come and go. */
    private PackGrid grid;
    private int x, y, listWidth, listHeight, cardWidth, loseX, getX, cardsTop, statsX, statsY, statsWidth;
    /** The slot last pointed at: it stays on its card while the mouse goes elsewhere. -1 for none yet. */
    private int picked = -1;
    /** The server has our answer. It closes this window, or sends the next one. */
    private boolean sent;

    SwapScreen(SwapPayload offer) {
        super(Component.translatable("killclaude.swap.title"));
        this.offer = offer;
        this.destroys = ItemKind.of(offer.stack()) == ItemKind.PASSIVE;
    }

    private static String number(float value) {
        float tenths = Math.round(value * 10) / 10f;
        return tenths == (int) tenths ? Integer.toString((int) tenths) : Float.toString(tenths);
    }

    @Override
    protected void init() {
        layout();
    }

    @Override
    public void tick() {
        if (!minecraft.player.isAlive()) onClose();
    }

    private void layout() {
        Inventory inventory = minecraft.player.getInventory();
        List<List<Integer>> all = destroys ? PackGrid.byTier(inventory) : List.of(IntStream.range(0, Inventory.getSelectionSize()).boxed().toList());
        List<List<Integer>> groups = all.stream().map(group -> group.stream().filter(i -> Swaps.replaces(minecraft.player, offer.stack(), i)).toList()).toList();
        int columns = destroys ? COLUMNS : HOTBAR;
        listWidth = Math.max(PackGrid.width(columns), font.width(Fonts.display(title)) + 11) + 2 * PAD;
        int beside = (width - 8 - listWidth - 2 * GAP) / 2;
        boolean wide = beside >= NARROWEST;
        cardWidth = Math.min(WIDEST, wide ? beside : (width - 8 - GAP) / 2);
        statsWidth = 2 * cardWidth + GAP;
        if (!wide) {
            listWidth = statsWidth;
            columns = (listWidth - 2 * PAD + 1) / PackGrid.CELL;
            // In one run, to save rows. The best still come first.
            groups = List.of(groups.stream().flatMap(List::stream).toList());
        }
        listHeight = HEAD + PackGrid.height(groups, columns) + PAD;
        x = (width - (wide ? listWidth + GAP + statsWidth : statsWidth)) / 2;
        y = wide ? TOP : GAP;
        statsX = wide ? x + listWidth + GAP : x;
        statsY = wide ? y : y + listHeight + GAP;
        loseX = statsX;
        getX = statsX + cardWidth + GAP;
        cardsTop = statsY + statsHeight() + GAP;
        grid = new PackGrid(inventory, groups, x + PAD, y + HEAD, columns);
    }

    private @Nullable SwapStatsPayload stats() {
        SwapStatsPayload stats = SwapClient.stats();
        return stats != null && stats.id() == offer.id() ? stats : null;
    }

    private int statColumns() {
        return Math.max(2, Math.min(3, (statsWidth - 2 * PAD) / CELL_WIDE));
    }

    /** Room for the longest the list gets with any of what can go, so the cards don't jump as the mouse moves. */
    private int statsHeight() {
        SwapStatsPayload stats = stats();
        int rows = ALWAYS, columns = statColumns();
        if (stats != null) for (int slot : stats.after().keySet()) rows = Math.max(rows, shownRows(stats, slot).size());
        return HEAD - 2 + (rows + columns - 1) / columns * LINE + PAD - 2;
    }

    private List<Row> shownRows(@Nullable SwapStatsPayload stats, int slot) {
        StatPreview.Numbers then = stats == null ? null : stats.after().get(slot);
        List<Row> rows = new ArrayList<>(ROWS.subList(0, ALWAYS));
        if (then != null) for (Row row : ROWS.subList(ALWAYS, ROWS.size())) if (changes(row, stats.now(), then)) rows.add(row);
        return rows;
    }

    private static boolean changes(Row row, StatPreview.Numbers now, StatPreview.Numbers then) {
        return !row.text().apply(row.value().apply(now)).equals(row.text().apply(row.value().apply(then)));
    }

    /** For the robot: where this slot's thing is, in gui pixels. */
    public int @Nullable [] middle(int slot) {
        PackGrid.Cell cell = grid.of(slot);
        return cell == null ? null : new int[] {cell.x() + 8, cell.y() + 8};
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        layout();
        PackGrid.Cell over = grid.at(mouseX, mouseY);
        if (over != null) picked = over.slot();
        else if (picked >= 0 && grid.of(picked) == null) picked = -1;
        PackGrid.Cell chosen = picked < 0 ? null : grid.of(picked);

        Ui.panel(g, x, y, listWidth, listHeight, Ui.EDGE);
        Ui.star(g, x + PAD, y + 6, 3, Ui.CLAY);
        g.drawString(font, Fonts.display(title), x + PAD + 11, y + 5, Ui.IVORY, false);
        g.fill(x + PAD, y + 16, x + listWidth - PAD, y + 17, Ui.SLATE_3);
        grid.plates(g);
        grid.items(g, font);
        if (chosen != null) PackGrid.mark(g, chosen.x(), chosen.y(), destroys ? Ui.RED : Ui.CLAY_LIGHT);

        stats(g, chosen);
        cards(g, chosen);
    }

    /** Your numbers, and what giving this one up would make of them. */
    private void stats(GuiGraphics g, PackGrid.@Nullable Cell chosen) {
        SwapStatsPayload stats = stats();
        List<Row> rows = shownRows(stats, picked);
        Ui.panel(g, statsX, statsY, statsWidth, statsHeight(), Ui.EDGE);
        if (stats == null) return;
        StatPreview.Numbers now = stats.now(), then = chosen == null ? null : stats.after().get(chosen.slot());
        boolean same = then != null && ROWS.stream().noneMatch(row -> changes(row, now, then));
        Component head = Fonts.display(Component.translatable(then == null ? "killclaude.swap.stats" : same ? "killclaude.swap.stats.same" : "killclaude.swap.stats.after"));
        Ui.fitted(g, font, head, statsX + PAD, statsY + 5, statsWidth - 2 * PAD, 1, then == null || same ? Ui.OAT_DARK : Ui.IVORY, false);
        int columns = statColumns(), cell = (statsWidth - 2 * PAD) / columns;
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int left = statsX + PAD + i % columns * cell, top = statsY + HEAD - 2 + i / columns * LINE;
            Component label = Fonts.small(Component.translatable("killclaude.stat." + row.key()));
            float before = row.value().apply(now);
            boolean changed = then != null && changes(row, now, then);
            Component value = Fonts.small(changed ? Component.translatable("killclaude.swap.stats.change", row.text().apply(before), row.text().apply(row.value().apply(then)))
                    : Component.literal(row.text().apply(before)));
            int colour = !changed ? Ui.PLATE : row.value().apply(then) > before ? BETTER : Ui.RED;
            int need = font.width(label) + 4 + font.width(value);
            float size = Math.min(1, (cell - 6) / (float) need);
            g.pose().pushPose();
            g.pose().translate(left, top - 1, 0);
            g.pose().scale(size, size, 1);
            g.drawString(font, label, 0, 0, changed ? Ui.OAT : Ui.PLATE, false);
            g.drawString(font, value, font.width(label) + 4, 0, colour, false);
            g.pose().popPose();
        }
    }

    /** What you lose and what you get, side by side. */
    private void cards(GuiGraphics g, PackGrid.@Nullable Cell chosen) {
        ItemStack fresh = offer.stack(), old = chosen == null ? ItemStack.EMPTY : chosen.stack();
        int body = cardsTop + STRIP + 1, room = height - body - 2;
        // Both at one size, the largest at which the longer of the two is whole.
        float size = SIZES[SIZES.length - 1];
        for (float one : SIZES) {
            int inner = (int) (cardWidth / one);
            int tall = Math.max(ItemCard.height(fresh, inner), old.isEmpty() ? 0 : ItemCard.height(old, inner));
            if (tall * one <= room) {
                size = one;
                break;
            }
        }

        int copies = fresh.getCount();
        Component gets = offer.price() > 0 ? Component.translatable("killclaude.swap.new.price", copies, offer.price()) : copies > 1 ? Component.translatable("killclaude.swap.new.several", copies)
                : Component.translatable("killclaude.swap.new");
        strip(g, getX, gets, BETTER);
        card(g, fresh, 0, getX, body, size, room);

        Component loses = !destroys ? Component.translatable("killclaude.swap.dropped") : old.getCount() > 1 ? Component.translatable("killclaude.swap.destroyed.all", old.getCount())
                : Component.translatable("killclaude.swap.destroyed");
        strip(g, loseX, loses, destroys ? Ui.RED : Ui.CLAY_LIGHT);
        if (!old.isEmpty()) {
            card(g, old, old.getCount() > 1 ? old.getCount() : 0, loseX, body, size, room);
            return;
        }
        List<FormattedCharSequence> how = font.split(Component.translatable(destroys ? "killclaude.swap.how" : "killclaude.swap.how.hand",
                KeyCaps.of(InputConstants.Type.KEYSYM.getOrCreate(InputConstants.KEY_ESCAPE))), cardWidth - 2 * PAD);
        Ui.panel(g, loseX, body, cardWidth, how.size() * LINE + 2 * PAD - 2, Ui.EDGE);
        for (int i = 0; i < how.size(); i++) g.drawString(font, how.get(i), loseX + PAD, body + PAD + i * LINE, Ui.OAT, false);
    }

    private void card(GuiGraphics g, ItemStack stack, int count, int left, int top, float size, int room) {
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(size, size, 1);
        ItemCard.draw(g, stack, count, null, 0, 0, (int) (cardWidth / size), (int) (room / size));
        g.pose().popPose();
    }

    private void strip(GuiGraphics g, int left, Component words, int edge) {
        Component text = Fonts.display(words);
        Ui.panel(g, left, cardsTop, cardWidth, STRIP, edge);
        float size = Math.min(1, (cardWidth - 8) / (float) font.width(text));
        g.pose().pushPose();
        g.pose().translate(left + (cardWidth - font.width(text) * size) / 2, cardsTop + 4, 0);
        g.pose().scale(size, size, 1);
        g.drawString(font, text, 0, 0, Ui.IVORY, false);
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        PackGrid.Cell over = grid.at(mouseX, mouseY);
        if (sent || over == null || button != InputConstants.MOUSE_BUTTON_LEFT || Util.getMillis() - opened < DEAF_MILLIS) return super.mouseClicked(mouseX, mouseY, button);
        sent = true;
        PacketDistributor.sendToServer(new SwapChoicePayload(offer.id(), over.slot(), over.stack().getItem()));
        return true;
    }

    /** The inventory's own key closes it too, as it does every window with your things in it. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!minecraft.options.keyInventory.matches(key, scan)) return super.keyPressed(key, scan, modifiers);
        onClose();
        return true;
    }

    @Override
    public void onClose() {
        PacketDistributor.sendToServer(new SwapChoicePayload(offer.id(), SwapChoicePayload.LEAVE, offer.stack().getItem()));
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
