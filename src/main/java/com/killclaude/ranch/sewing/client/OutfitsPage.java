package com.killclaude.ranch.sewing.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.client.BookArt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The sewing machine: one world's outfit, a row for each piece and a column for each tier. */
final class OutfitsPage extends SewingPage {
    private static final int NAME = 54, HEAD = 12, ROW = 31, ART = 26;

    OutfitsPage(SewingScreen screen) {
        super(screen);
    }

    /** What a cell is to its player. */
    private enum State { PAST, NOW, NEXT, POOR, ROOM, LATER }

    private static State state(Clothes piece, ClothesTier tier) {
        Gear gear = gear();
        ClothesTier now = gear.tier(piece), next = gear.next(piece);
        if (now != null && tier.compareTo(now) <= 0) return tier == now ? State.NOW : State.PAST;
        if (room() < GearSet.room(piece, tier)) return State.ROOM;
        return tier != next ? State.LATER : gear.canSew(piece, piece.set()) ? State.NEXT : State.POOR;
    }

    @Override
    Component line() {
        return says("machine");
    }

    private int cellWide() {
        return (right() - left() - NAME) / 3;
    }

    private int cellX(ClothesTier tier) {
        return left() + NAME + tier.ordinal() * cellWide();
    }

    private int rowsAt() {
        return top() + 26;
    }

    private int cellY(int row) {
        return rowsAt() + HEAD + row * ROW;
    }

    @Override
    void draw(GuiGraphics g, int mouseX, int mouseY) {
        worlds(g, mouseX, mouseY, "world");
        int wide = cellWide() - 2, tall = ROW - 2, hy = rowsAt();
        List<Clothes> pieces = world.pieces();
        for (ClothesTier tier : ClothesTier.values()) {
            boolean over = in(mouseX, mouseY, cellX(tier), hy, wide, HEAD - 1), all = pieces.stream().allMatch(piece -> gear().tier(piece) != null && gear().tier(piece).compareTo(tier) >= 0);
            small(g, tier.title(), cellX(tier) + wide / 2, hy + 2, wide, over ? Ui.IVORY : all ? GOLD : Ui.OAT_DARK, true);
            if (!over) continue;
            for (Clothes piece : pieces) tryOn(piece, tier);
            screen.says(says("tier." + tier.id()));
        }
        for (int row = 0; row < pieces.size(); row++) {
            Clothes piece = pieces.get(row);
            int y = cellY(row);
            boolean on = worn(piece);
            Component name = Fonts.small(piece.title());
            g.drawWordWrap(font, name, left(), y + (tall - font.wordWrapHeight(name, NAME - 4)) / 2, NAME - 4, on ? Ui.IVORY : Ui.OAT);
            for (ClothesTier tier : ClothesTier.values()) {
                int x = cellX(tier);
                State state = state(piece, tier);
                boolean over = in(mouseX, mouseY, x, y, wide, tall);
                cell(g, x, y, wide, tall, state == State.NOW ? Ui.SLATE_3 : state == State.PAST ? Ui.SLATE_2 : Ui.SLATE, state == State.NOW && on ? Ui.IVORY : over ? Ui.CLAY : state == State.NEXT ? Ui.HEALTH : Ui.SLATE_3);
                BookArt.piece(g, piece, tier, null, x + 2, y + 1, ART);
                if (state == State.ROOM || state == State.LATER) shade(g, x, y, tall);
                int tx = x + ART + 5, room = wide - ART - 7;
                switch (state) {
                    case NOW, PAST -> small(g, Component.translatable("killclaude.sewing." + (state == State.NOW ? on ? "worn" : "yours" : "had")), tx, y + 11, room, state == State.NOW ? Ui.IVORY : Ui.PLATE, false);
                    case ROOM -> small(g, Component.translatable("killclaude.sewing.room", GearSet.room(piece, tier)), tx, y + 11, room, Ui.PLATE, false);
                    case NEXT, POOR, LATER -> price(g, world, GearSet.cloth(piece, tier), GearSet.finds(piece, tier), GearSet.crests(piece, tier), tx, y + 10);
                }
                if (state == State.NOW && on) Ui.star(g, x + wide - 8, y + 2, 3, Ui.CLAY_LIGHT);
                if (!over) continue;
                tryOn(piece, tier);
                List<Component> rows = new ArrayList<>(List.of(Component.translatable("killclaude.sewing.piece", tier.title(), piece.title())));
                if (state == State.ROOM) rows.add(gray(Component.translatable("killclaude.sewing.needs_room", GearSet.room(piece, tier))));
                if (state != State.NOW && state != State.PAST) rows.addAll(cost(world, GearSet.cloth(piece, tier), GearSet.finds(piece, tier), GearSet.crests(piece, tier)));
                screen.tooltip(rows);
                screen.says(says(switch (state) {
                    case NOW -> screen.one() == null ? "nobody" : on ? "off" : "wear";
                    case PAST -> "past";
                    case NEXT -> tier == ClothesTier.PLAIN ? "sew" : "raise";
                    case POOR -> GearSet.crests(piece, tier) > gear().crests(world) ? "poor.crest" : GearSet.finds(piece, tier) > gear().finds(world) ? "poor.find" : "poor";
                    case ROOM -> "room";
                    case LATER -> "later";
                }));
            }
        }
    }

    private static void shade(GuiGraphics g, int x, int y, int tall) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        g.fill(x + 1, y + 1, x + ART + 4, y + tall - 1, 0x90000000 | Ui.SLATE & 0xFFFFFF);
        g.pose().popPose();
    }

    @Override
    boolean click(int mouseX, int mouseY) {
        if (clickWorlds(mouseX, mouseY)) return true;
        int wide = cellWide() - 2;
        for (int row = 0; row < 3; row++) for (ClothesTier tier : ClothesTier.values()) {
            if (!in(mouseX, mouseY, cellX(tier), cellY(row), wide, ROW - 2)) continue;
            Clothes piece = world.pieces().get(row);
            State state = state(piece, tier);
            if (state == State.NOW && screen.one() != null) wear(piece);
            else if (state == State.NEXT) sew(piece, tier);
            else return false;
            return true;
        }
        return false;
    }
}
