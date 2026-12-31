package com.killclaude.subagent.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.RanchBook.Action;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * What the tailor's bench opens: yours on the left as on {@link PetsPage}, and on the right a row for each world's outfit, with what you have for
 * it and its hat, scarf and back. It goes when the sewing room is built (docs/RANCH.md §5).
 */
final class TailorPage extends PetsPage {
    private static final int ROWS_AT = ROW + 5, SET_ROW = 21, SET_SLOT = 18;

    TailorPage(RanchBookScreen book) {
        super(book);
    }

    @Override
    protected Component line() {
        return says("tailor");
    }

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY) {
        super.draw(g, mouseX, mouseY);
        if (one() == null) sets(g, null, mouseX, mouseY);
    }

    @Override
    protected void side(GuiGraphics g, Herd.One one, int mouseX, int mouseY) {
        sets(g, one, mouseX, mouseY);
    }

    private int slotX(int i) {
        return right() - (3 - i) * (SET_SLOT + 2) + 2;
    }

    private int rowY(GearSet set) {
        return top() + ROWS_AT + set.ordinal() * SET_ROW;
    }

    private void sets(GuiGraphics g, Herd.@Nullable One one, int mouseX, int mouseY) {
        Gear gear = MyProfile.get(Gear.PART);
        for (GearSet set : GearSet.values()) {
            int sy = rowY(set);
            List<Clothes> pieces = set.pieces();
            Ui.fitted(g, font, Fonts.small(set.title()), side(), sy + 2, slotX(0) - side() - 4, 1, pieces.stream().allMatch(gear::has) ? GOLD : Ui.IVORY, false);
            Ui.fitted(g, font, Fonts.small(Component.translatable("killclaude.gear.count", gear.scraps(set), gear.crests(set))), side(), sy + 11, slotX(0) - side() - 4, 1, Ui.OAT_DARK, false);
            for (int i = 0; i < pieces.size(); i++) {
                Clothes piece = pieces.get(i);
                int sx = slotX(i);
                boolean has = gear.has(piece), on = one != null && worn(one, piece), can = gear.canMake(piece), over = in(mouseX, mouseY, sx, sy, SET_SLOT, SET_SLOT);
                g.fill(sx + 1, sy + 1, sx + SET_SLOT - 1, sy + SET_SLOT - 1, has ? Ui.SLATE_2 : Ui.SLATE);
                Ui.edge(g, sx, sy, SET_SLOT, SET_SLOT, on ? Ui.IVORY : can ? Ui.HEALTH : over ? Ui.CLAY : Ui.SLATE_3);
                BookArt.piece(g, piece, sx, sy, SET_SLOT);
                if (!has) g.fill(sx + 1, sy + 1, sx + SET_SLOT - 1, sy + SET_SLOT - 1, (can ? 0x50000000 : 0xB0000000) | Ui.SLATE & 0xFFFFFF);
                if (on) Ui.star(g, sx + SET_SLOT - 7, sy + 1, 3, Ui.CLAY_LIGHT);
                if (!over) continue;
                List<Component> lines = new ArrayList<>();
                lines.add(piece.title());
                if (!has) lines.add(cost(GearSet.scraps(piece), set.scrap(), gear.scraps(set)));
                if (!has && GearSet.crests(piece) > 0) lines.add(cost(GearSet.crests(piece), set.crest(), gear.crests(set)));
                book.tooltip(lines);
                book.says(says(has ? on ? "off" : "wear" : can ? "make" : "carve"));
            }
        }
    }

    private static Component cost(int n, Component of, int have) {
        return Component.translatable("killclaude.gear.cost", n, of).withStyle(s -> s.withColor((have >= n ? Ui.HEALTH : Ui.OAT_DARK) & 0xFFFFFF));
    }

    @Override
    protected boolean click(int mouseX, int mouseY) {
        return super.click(mouseX, mouseY) || one() == null && make(null, mouseX, mouseY);
    }

    @Override
    protected boolean clickSide(Herd.One one, int mouseX, int mouseY) {
        return make(one, mouseX, mouseY);
    }

    private boolean make(Herd.@Nullable One one, int mouseX, int mouseY) {
        Gear gear = MyProfile.get(Gear.PART);
        for (GearSet set : GearSet.values()) for (int i = 0; i < 3; i++) {
            if (!in(mouseX, mouseY, slotX(i), rowY(set), SET_SLOT, SET_SLOT)) continue;
            Clothes piece = set.pieces().get(i);
            if (gear.has(piece) && one != null && !one.wrapped()) send(Action.WEAR, one, piece.id());
            else if (gear.canMake(piece)) PacketDistributor.sendToServer(new RanchBook.Do(Action.CRAFT, one == null ? "" : one.key(), piece.id()));
            else return false;
            return true;
        }
        return false;
    }
}
