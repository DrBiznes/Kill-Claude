package com.killclaude.subagent.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.RanchBook.Action;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.Wanted;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Every kind, all of which are earned: where it lives, how, and a button to go after it (docs/SUBAGENTS.md §4). */
final class WantedPage extends BookPage {
    private static final int ROW = 15, NAME = 62, BUTTON = 46;

    /** Whether the server heard that this page was looked at: a step of the first visit (docs/RANCH.md §8). */
    private boolean seen;

    WantedPage(RanchBookScreen book) {
        super(book);
    }

    private static List<SubagentKind> earned() {
        return Stream.of(SubagentKind.values()).toList();
    }

    @Override
    protected Component line() {
        return says("wanted");
    }

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY) {
        if (!seen) PacketDistributor.sendToServer(new RanchBook.Do(Action.WANT, "", ""));
        seen = true;
        String after = MyProfile.get(Wanted.PART).kind();
        List<SubagentKind> kinds = earned();
        int words = left() + 12 + NAME, button = right() - BUTTON;
        for (int i = 0; i < kinds.size(); i++) {
            SubagentKind kind = kinds.get(i);
            int ry = top() + i * ROW;
            boolean on = kind.id().equals(after), owned = all().stream().anyMatch(one -> one.isA() == kind);
            BookArt.icon(g, kind, left(), ry + 2);
            Ui.fitted(g, font, Fonts.small(kind.title()), left() + 12, ry + 3, NAME - 4, 1, owned ? Ui.OAT_DARK : Ui.IVORY, false);
            Ui.fitted(g, font, Fonts.small(Component.translatable("killclaude.wanted.where." + kind.id())), words, ry, button - words - 4, 1, on ? GOLD : Ui.IVORY, false);
            Ui.fitted(g, font, Fonts.small(Component.translatable("killclaude.wanted.how." + kind.id())), words, ry + 7, button - words - 4, 1, Ui.OAT_DARK, false);
            press(g, Component.translatable("killclaude.ranch.book.wanted." + (on ? "on" : "button")), button, ry, BUTTON, ROW - 2, on, in(mouseX, mouseY, button, ry, BUTTON, ROW - 2), on ? GOLD : Ui.OAT);
        }
    }

    @Override
    protected boolean click(int mouseX, int mouseY) {
        List<SubagentKind> kinds = earned();
        for (int i = 0; i < kinds.size(); i++) {
            if (!in(mouseX, mouseY, right() - BUTTON, top() + i * ROW, BUTTON, ROW - 2)) continue;
            PacketDistributor.sendToServer(new RanchBook.Do(Action.WANT, "", kinds.get(i).id()));
            return true;
        }
        return false;
    }
}
