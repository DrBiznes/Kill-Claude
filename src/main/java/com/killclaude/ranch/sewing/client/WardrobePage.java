package com.killclaude.ranch.sewing.client;

import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Ui;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.client.BookArt;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The mirror: every piece there is, by where it is worn. What is yours goes on with a click, and anything else can be tried on by looking at it. */
final class WardrobePage extends SewingPage {
    private static final int CELL = 23, ROW = 43;

    WardrobePage(SewingScreen screen) {
        super(screen);
    }

    @Override
    Component line() {
        return says(screen.one() == null ? "nobody" : "mirror");
    }

    private static List<Clothes> of(Clothes.Slot slot) {
        return Stream.of(Clothes.values()).filter(piece -> piece.slot() == slot).toList();
    }

    private int cellX(int i) {
        return left() + i * (CELL + 1);
    }

    private int cellY(Clothes.Slot slot) {
        return top() + 11 + slot.ordinal() * ROW;
    }

    @Override
    void draw(GuiGraphics g, int mouseX, int mouseY) {
        for (Clothes.Slot slot : Clothes.Slot.values()) {
            int y = cellY(slot), i = 0;
            Parts.heading(g, font, Component.translatable("killclaude.ranch.book." + slot.name().toLowerCase(Locale.ROOT)), left(), y - 8);
            for (Clothes piece : of(slot)) {
                int x = cellX(i++);
                boolean has = owns(piece), on = worn(piece), over = in(mouseX, mouseY, x, y, CELL, CELL);
                cell(g, x, y, CELL, CELL, has ? Ui.SLATE_2 : Ui.SLATE, on ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_3);
                BookArt.piece(g, piece, tier(piece), on ? gear().dye(screen.key(), slot) : null, x + 1, y + 1, CELL - 2);
                if (!has) {
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 250);
                    g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, SHADE);
                    g.pose().popPose();
                }
                if (on) Ui.star(g, x + CELL - 8, y + 2, 3, Ui.CLAY_LIGHT);
                if (!over) continue;
                tryOn(piece, tier(piece));
                screen.tooltip(piece.set() == null ? List.of(piece.title()) : List.of(has ? Component.translatable("killclaude.sewing.piece", tier(piece).title(), piece.title()) : piece.title(), gray(piece.set().title())));
                screen.says(says(!has ? piece.set() == null ? "not_yours.plain" : "not_yours" : screen.one() == null ? "nobody" : on ? "off" : "wear"));
            }
        }
    }

    @Override
    boolean click(int mouseX, int mouseY) {
        if (screen.one() == null) return false;
        for (Clothes.Slot slot : Clothes.Slot.values()) {
            List<Clothes> all = of(slot);
            for (int i = 0; i < all.size(); i++) {
                if (!owns(all.get(i)) || !in(mouseX, mouseY, cellX(i), cellY(slot), CELL, CELL)) continue;
                wear(all.get(i));
                return true;
            }
        }
        return false;
    }
}
