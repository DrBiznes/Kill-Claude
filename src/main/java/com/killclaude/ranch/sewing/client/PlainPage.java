package com.killclaude.ranch.sewing.client;

import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Ui;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.client.BookArt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The loom: the twelve hats and scarves of no outfit, each for two cloth of whichever world is picked. */
final class PlainPage extends SewingPage {
    private static final int TALL = 40, ART = 26;

    PlainPage(SewingScreen screen) {
        super(screen);
    }

    @Override
    Component line() {
        return says("loom");
    }

    private int wide() {
        return (right() - left()) / 6;
    }

    /** The hats above, the scarves below. */
    private int cellX(int i) {
        return left() + i % 6 * wide();
    }

    private int cellY(int i) {
        return top() + 36 + i / 6 * (TALL + 12);
    }

    @Override
    void draw(GuiGraphics g, int mouseX, int mouseY) {
        worlds(g, mouseX, mouseY, "world.any");
        Clothes[] all = Clothes.shop();
        for (int row = 0; row < 2; row++) Parts.heading(g, font, Component.translatable("killclaude.ranch.book." + (row == 0 ? "hat" : "scarf")), left(), cellY(row * 6) - 8);
        boolean can = gear().scraps(world) >= GearSet.SHOP;
        for (int i = 0; i < all.length; i++) {
            Clothes piece = all[i];
            int x = cellX(i), y = cellY(i), wide = wide() - 2;
            boolean has = owns(piece), on = worn(piece), over = in(mouseX, mouseY, x, y, wide, TALL);
            cell(g, x, y, wide, TALL, has ? Ui.SLATE_2 : Ui.SLATE, on ? Ui.IVORY : over ? Ui.CLAY : !has && can ? Ui.HEALTH : Ui.SLATE_3);
            BookArt.piece(g, piece, ClothesTier.PLAIN, null, x + (wide - ART) / 2, y + 2, ART);
            if (has) small(g, Component.translatable("killclaude.sewing." + (on ? "worn" : "yours")), x + wide / 2, y + TALL - 10, wide - 4, on ? Ui.IVORY : Ui.PLATE, true);
            else price(g, world, GearSet.SHOP, 0, 0, x + wide / 2 - 9, y + TALL - 11);
            if (on) Ui.star(g, x + wide - 8, y + 2, 3, Ui.CLAY_LIGHT);
            if (!over) continue;
            tryOn(piece, ClothesTier.PLAIN);
            List<Component> rows = new ArrayList<>(List.of(piece.title()));
            if (!has) rows.addAll(cost(world, GearSet.SHOP, 0, 0));
            screen.tooltip(rows);
            screen.says(says(has ? screen.one() == null ? "nobody" : on ? "off" : "wear" : can ? "sew.any" : "poor.any"));
        }
    }

    @Override
    boolean click(int mouseX, int mouseY) {
        if (clickWorlds(mouseX, mouseY)) return true;
        Clothes[] all = Clothes.shop();
        for (int i = 0; i < all.length; i++) {
            if (!in(mouseX, mouseY, cellX(i), cellY(i), wide() - 2, TALL)) continue;
            if (owns(all[i]) && screen.one() != null) wear(all[i]);
            else if (!owns(all[i]) && gear().scraps(world) >= GearSet.SHOP) sew(all[i], ClothesTier.PLAIN);
            else return false;
            return true;
        }
        return false;
    }
}
