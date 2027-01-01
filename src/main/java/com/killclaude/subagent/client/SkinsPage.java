package com.killclaude.subagent.client;

import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The album: a row for each kind and a column for each skin, with a face for whoever you have. Beside it the paints that are earned. */
final class SkinsPage extends BookPage {
    private static final int NAMES = 76, CELL_W = 25, CELL_H = 13, PAINTS = 64;

    SkinsPage(RanchBookScreen book) {
        super(book);
    }

    /** The skins a Subagent can be found in, in the album's order. */
    static List<SubagentSkin> found() {
        return Stream.of(SubagentSkin.values()).filter(skin -> !skin.earned()).toList();
    }

    @Override
    protected Component line() {
        return says("skins");
    }

    @Override
    protected Component foot() {
        long have = Stream.of(SubagentKind.values()).mapToLong(kind -> found().stream().filter(skin -> herd().knows(kind, skin)).count()).sum();
        return Component.translatable("killclaude.ranch.album", have, SubagentKind.values().length * found().size());
    }

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY) {
        List<SubagentSkin> skins = found();
        Herd herd = herd();
        for (SubagentKind kind : SubagentKind.values()) {
            int ry = top() + kind.ordinal() * CELL_H;
            BookArt.icon(g, kind, left(), ry + 2);
            Ui.fitted(g, font, Fonts.small(kind.title()), left() + 12, ry + 3, NAMES - 16, 1, all().stream().anyMatch(one -> one.isA() == kind) ? Ui.IVORY : Ui.PLATE, false);
            for (int i = 0; i < skins.size(); i++) {
                SubagentSkin skin = skins.get(i);
                int cx = left() + NAMES + i * CELL_W;
                Herd.One one = herd.get(new Herd.One(kind, skin).key());
                boolean over = in(mouseX, mouseY, cx, ry, CELL_W, CELL_H), knows = herd.knows(kind, skin);
                g.fill(cx, ry, cx + CELL_W - 1, ry + CELL_H - 1, knows ? Ui.SLATE_3 : Ui.SLATE_2);
                if (knows) {
                    g.pose().pushPose();
                    g.pose().translate(cx + 4.5f, ry + 1, 0);
                    g.pose().scale(1.5f, 1.5f, 1);
                    BookArt.face(g, skin, 0, 0, 1);
                    g.pose().popPose();
                } else if (one != null) {
                    g.drawCenteredString(font, "?", cx + CELL_W / 2, ry + 2, Ui.CLAY_LIGHT);
                }
                if (!over) continue;
                Ui.edge(g, cx - 1, ry - 1, CELL_W + 1, CELL_H + 1, Ui.CLAY);
                book.tooltip(List.of(kind.title(), gray(skin.title())));
                book.says(says(knows ? "album.have" : one != null ? "wrapped" : skin == SubagentSkin.MOSS ? "album.moss" : skin == SubagentSkin.SAND ? "album.sand" : "album.none"));
            }
        }
        int px = right() - PAINTS;
        Parts.heading(g, font, Component.translatable("killclaude.ranch.book.paint"), px, top() + 1);
        for (int i = 0; i < Ranch.PAINTS.size(); i++) {
            int py = top() + 10 + i * 26;
            PetsPage.paint(g, book, font, i, px, py, null, mouseX, mouseY);
            Ui.fitted(g, font, Fonts.small(Ranch.PAINTS.get(i).title()), px + Parts.SLOT + 4, py + 6, PAINTS - Parts.SLOT - 4, 1, herd.hasPaint(Ranch.PAINTS.get(i)) ? Ui.IVORY : Ui.PLATE, false);
        }
    }

    /** A click on somebody you have opens them on the first page. */
    @Override
    protected boolean click(int mouseX, int mouseY) {
        int column = Math.floorDiv(mouseX - left() - NAMES, CELL_W), row = Math.floorDiv(mouseY - top(), CELL_H);
        if (column < 0 || column >= found().size() || row < 0 || row >= SubagentKind.values().length || !herd().knows(SubagentKind.values()[row], found().get(column))) return false;
        book.show(new Herd.One(SubagentKind.values()[row], found().get(column)).key());
        return true;
    }
}
