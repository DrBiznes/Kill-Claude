package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.client.hubscreen.Grid;
import com.killclaude.client.hubscreen.HubScreen;
import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.layout.Layers;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubLighthouse;
import com.killclaude.world.hub.client.HubClient;
import com.killclaude.world.hub.keepsakes.KeeperLog;
import com.killclaude.world.hub.keepsakes.RunLog;
import com.killclaude.world.hub.keepsakes.RunLog.End;
import com.killclaude.world.hub.keepsakes.RunLog.Entry;
import com.killclaude.world.hub.people.ResidentEntity;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The keeper's screen (docs/HUB.md §2b): on the left every run still in the book, the newest first; in the middle the one you picked; on
 * the right the big numbers, the same that stand in his hall. He says his piece about whichever run the mouse is on.
 */
public final class LogScreen extends HubScreen {
    private static final String KEY = "killclaude.log.";
    private static final int COLUMNS = 4, ROWS = 5, CELL_W = 31, CELL_H = 26, DETAIL = 128, ROW = 30;
    private static final double LEAVES_AT = 12;
    private static final List<String> SUMS = List.of("runs", "wins", "time", "kills", "fastest");

    private final Grid grid = new Grid(COLUMNS, ROWS, CELL_W, CELL_H);
    private int picked;

    LogScreen() {
        super(Component.translatable(KEY + "title"));
    }

    private static RunLog mine() {
        return MyProfile.get(RunLog.PART);
    }

    @Override
    protected ResourceLocation face() {
        if (minecraft.level != null) for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof ResidentEntity resident && resident.skin().startsWith(KeeperLog.ID)) return HubClient.skin(resident.skin());
        }
        return HubClient.skin(KeeperLog.ID);
    }

    @Override
    protected Component line() {
        RunLog log = mine();
        if (log.total() == 0) return Component.translatable(KEY + "empty");
        return words(log.entries().get(Math.min(picked, log.entries().size() - 1)), log.total() - picked);
    }

    @Override
    protected boolean here() {
        return HubLayout.of(minecraft.level) == HubLayout.LAND && Vec3.atCenterOf(HubLayout.LAND.world(HubLighthouse.LOG)).closerThan(minecraft.player.position(), LEAVES_AT);
    }

    @Override
    protected Component foot() {
        return Component.translatable(KEY + "note");
    }

    @Override
    protected void layout() {
        grid.at(x + PAD, bodyY());
    }

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        RunLog log = mine();
        List<Entry> entries = log.entries();
        int under = grid.draw(g, mouseX, mouseY, entries.size(), entries.isEmpty() ? -1 : picked, i -> entries.get(i).end() == End.WON ? Ui.HEALTH : Ui.SLATE_3,
                (gg, i, cx, cy, over) -> {
                    gg.drawCenteredString(font, Integer.toString(log.total() - i), cx + CELL_W / 2, cy + 5, Ui.IVORY);
                    gg.fill(cx + 6, cy + CELL_H - 8, cx + CELL_W - 6, cy + CELL_H - 6, entries.get(i).end() == End.WON ? Ui.HEALTH : entries.get(i).end() == End.LOST ? Ui.CLAY : Ui.SLATE_3);
                });
        if (under >= 0) about(words(entries.get(under), log.total() - under));

        int sx = x + PAD + grid.wide() + GAP + 2, sy = bodyY(), tall = bodyTall();
        Parts.stage(g, font, sx, sy, DETAIL, tall, entries.isEmpty());
        if (!entries.isEmpty()) run(g, entries.get(Math.min(picked, entries.size() - 1)), log.total() - picked, sx, sy);

        int rx = sx + DETAIL + GAP + 6, rw = x + WIDE - PAD - rx;
        LogBook.Totals totals = LogBook.Totals.mine();
        for (int i = 0; i < SUMS.size(); i++) {
            String id = SUMS.get(i);
            int ry = sy + i * ROW;
            g.renderItem(LogBook.icon(id), rx, ry + 4);
            g.drawString(font, Fonts.display(totals.shown(id)), rx + 22, ry + 3, Ui.IVORY, false);
            g.drawString(font, Fonts.small(font.getSplitter().plainHeadByWidth(LogBook.label(id).getString(), rw - 22, Fonts.SMALL_STYLE)), rx + 22, ry + 15, Ui.OAT_DARK, false);
        }
    }

    private void run(GuiGraphics g, Entry run, int number, int sx, int sy) {
        int tx = sx + 6, ty = sy + 6, wide = DETAIL - 12;
        g.drawString(font, Fonts.display(Component.translatable(KEY + "run", number).getString()), tx, ty, Ui.IVORY, false);
        g.drawString(font, Fonts.small(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(Instant.ofEpochMilli(run.finished()).atZone(ZoneId.systemDefault()))), tx, ty + 13, Ui.OAT_DARK, false);
        // What is no world of its own is where the last of it happens. A world that has left the game since keeps its name in the lang files.
        String gone = "killclaude.map." + run.world();
        Component where = Layers.find(run.world()) != null ? Layers.find(run.world()).title() : Component.translatable(I18n.exists(gone) ? gone : KEY + "home");
        ty = Parts.text(g, font, Component.translatable(KEY + "end." + run.end().name().toLowerCase(Locale.ROOT), where), tx, ty + 28, wide, 2, run.end() == End.WON ? Ui.HEALTH : Ui.CLAY_LIGHT) + 6;
        List<Component> rows = new java.util.ArrayList<>(List.of(Component.translatable(KEY + "layer", run.layer()), Component.translatable(KEY + "took", LogBook.time(run.seconds())),
                Component.translatable(KEY + "kills", run.kills()), Component.translatable(KEY + "downs", run.downs())));
        if (run.party() > 1) rows.add(Component.translatable(KEY + "party", run.party()));
        for (Component row : rows) ty = Parts.text(g, font, row, tx, ty, wide, 1, Ui.OAT);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int at = grid.at(mouseX, mouseY, mine().entries().size());
        if (at < 0) return super.mouseClicked(mouseX, mouseY, button);
        picked = at;
        click();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return grid.scrolled(mouseX, mouseY, scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /** What the keeper has to say. The same every time for the same run. */
    private static Component words(Entry run, int number) {
        String by = "entity.killclaude." + run.by();
        boolean known = run.end() == End.LOST && I18n.exists(by) && number % 3 != 0;
        String kind = KEY + "words." + (known ? "by" : run.end().name().toLowerCase(Locale.ROOT)) + ".";
        int many = 0;
        while (I18n.exists(kind + (many + 1))) many++;
        String key = kind + (1 + Math.floorMod(number * 5 + run.kills(), Math.max(1, many)));
        return (known ? Component.translatable(key, Component.translatable(by)) : Component.translatable(key)).withStyle(s -> s.withBold(false).withItalic(true));
    }
}
