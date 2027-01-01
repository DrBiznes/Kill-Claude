package com.killclaude.ranch.client;

import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.Builder;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.Materials;
import com.killclaude.ranch.RanchTuning;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.client.BookPage;
import com.killclaude.subagent.client.RanchBookScreen;
import java.util.ArrayList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The book's Ranch page (docs/RANCH.md §8): what you have on the left, and everything that can be built on the right, with its level, what the
 * next one gives and its price. It reads {@link Building} alone, so whatever is added there is on it.
 */
public final class RanchPage extends BookPage {
    private static final int HAVE = 118, ROW = 25, BUTTON = 62;
    private static final ItemStack TIMBER = new ItemStack(Items.OAK_LOG);

    public RanchPage(RanchBookScreen book) {
        super(book);
    }

    private static int bosses() {
        return Built.bosses(MyProfile.get(Worlds.PART));
    }

    @Override
    protected Component line() {
        return says("ranch");
    }

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY) {
        have(g, mouseX, mouseY);
        Built built = MyProfile.get(Built.PART);
        for (Building building : Building.values()) row(g, built, building, mouseX, mouseY);
    }

    // ---- What you have ---------------------------------------------------------------------------------------

    private void have(GuiGraphics g, int mouseX, int mouseY) {
        int hx = left(), hy = top(), timber = MyProfile.get(Built.PART).timber();
        Gear gear = MyProfile.get(Gear.PART);
        Pantry pantry = MyProfile.get(Pantry.PART);
        g.fill(hx + 1, hy + 1, hx + HAVE - 1, hy + END - TOP - 1, Ui.SLATE_2);
        Ui.edge(g, hx, hy, HAVE, END - TOP, Ui.SLATE_3);
        g.renderItem(TIMBER, hx + 4, hy + 4);
        Ui.fitted(g, font, Fonts.display(Materials.some(timber, Materials.timber())), hx + 24, hy + 8, HAVE - 28, 1, timber > 0 ? Ui.IVORY : Ui.OAT_DARK, false);
        if (in(mouseX, mouseY, hx, hy, HAVE, 23)) book.says(says("timber"));
        int cy = hy + 27, count = hx + HAVE - 60, find = hx + HAVE - 40, crest = hx + HAVE - 20;
        Parts.heading(g, font, Component.translatable("killclaude.ranch.book.cloth"), hx + 5, cy);
        Ui.fitted(g, font, Fonts.small(Component.translatable("killclaude.ranch.book.find")), find, cy - 1, 20, 1, Ui.OAT_DARK, true);
        Ui.fitted(g, font, Fonts.small(Component.translatable("killclaude.ranch.book.crest")), crest + 4, cy - 1, 26, 1, Ui.OAT_DARK, true);
        for (GearSet set : GearSet.values()) {
            int sy = cy + 10 + set.ordinal() * 11;
            boolean any = gear.scraps(set) + gear.crests(set) + gear.finds(set) > 0;
            Ui.fitted(g, font, Fonts.small(Component.translatable("killclaude.gear.world." + set.world())), hx + 5, sy, count - hx - 8, 1, any ? Ui.IVORY : Ui.PLATE, false);
            Ui.fitted(g, font, Fonts.small("" + gear.scraps(set)), count, sy, 20, 1, gear.scraps(set) > 0 ? Ui.IVORY : Ui.PLATE, true);
            Ui.fitted(g, font, Fonts.small("" + gear.finds(set)), find, sy, 20, 1, gear.finds(set) > 0 ? Ui.HEALTH : Ui.PLATE, true);
            Ui.fitted(g, font, Fonts.small("" + gear.crests(set)), crest + 4, sy, 20, 1, gear.crests(set) > 0 ? GOLD : Ui.PLATE, true);
            if (!in(mouseX, mouseY, hx, sy - 2, HAVE, 11)) continue;
            book.tooltip(List.of(Materials.some(gear.scraps(set), set.scrap()), Materials.some(gear.finds(set), set.find()), Materials.some(gear.crests(set), set.crest())));
            book.says(says("cloth"));
        }
        int py = cy + 70;
        Parts.heading(g, font, Component.translatable("killclaude.ranch.book.pantry"), hx + 5, py);
        int along = Ingredient.grown().size();
        for (Ingredient one : Ingredient.values()) {
            // The garden's in one row, what the wild gave under it.
            int ix = hx + 6 + one.ordinal() % along * 22, n = pantry.count(one), row = one.ordinal() / along * 18;
            ItemStack stack = new ItemStack(one.icon());
            g.renderItem(stack, ix, py + 9 + row);
            if (n > 0) g.renderItemDecorations(font, stack, ix, py + 9 + row, "" + n);
            else {
                g.pose().pushPose();
                g.pose().translate(0, 0, 250);
                g.fill(ix, py + 9 + row, ix + 16, py + 25 + row, 0xB0000000 | Ui.SLATE_2 & 0xFFFFFF);
                g.pose().popPose();
            }
            if (!in(mouseX, mouseY, ix, py + 9 + row, 16, 16)) continue;
            book.tooltip(List.of(one.title()));
            book.says(says("pantry"));
        }
        trips(g, mouseX, mouseY, hx, py + 45);
    }

    /** Who of the pets left at home is out on an expedition, in one line, with each on its tooltip. */
    private void trips(GuiGraphics g, int mouseX, int mouseY, int hx, int y) {
        Built built = MyProfile.get(Built.PART);
        List<Herd.One> home = MyProfile.get(Herd.PART).home();
        List<String> going = built.going(home.stream().map(Herd.One::key).toList());
        Component line = going.isEmpty() ? Component.translatable("killclaude.ranch.book.expedition.none") : Component.translatable("killclaude.ranch.book.expedition", going.size());
        Ui.fitted(g, font, Fonts.small(line), hx + 5, y, HAVE - 10, 1, going.isEmpty() ? Ui.PLATE : Ui.IVORY, false);
        if (!in(mouseX, mouseY, hx, y - 2, HAVE, 11)) return;
        List<Component> rows = new ArrayList<>();
        for (String pet : going) {
            home.stream().filter(one -> one.key().equals(pet)).findFirst().ifPresent(one -> rows.add(Component.translatable("killclaude.ranch.book.expedition.one",
                    one.isA().title(), built.trip(pet), RanchTuning.TRIP_RUNS)));
        }
        if (!rows.isEmpty()) book.tooltip(rows);
        book.says(says("expedition"));
    }

    // ---- What can be built -----------------------------------------------------------------------------------

    private int rowX() {
        return left() + HAVE + 6;
    }

    private int rowY(Building building) {
        return top() + building.ordinal() * ROW;
    }

    private int buttonX() {
        return right() - BUTTON;
    }

    private void row(GuiGraphics g, Built built, Building building, int mouseX, int mouseY) {
        int rx = rowX(), ry = rowY(building), bx = buttonX(), wide = bx - rx - 6, level = built.level(building), next = level + 1;
        boolean full = level >= Building.TOP, open = building.open(), can = open && built.canBuy(building, bosses()), over = in(mouseX, mouseY, bx, ry, BUTTON, ROW - 4);
        Component title = Fonts.display(building.title());
        Ui.fitted(g, font, title, rx, ry + 1, wide - 30, 1, level > 0 ? Ui.IVORY : Ui.OAT, false);
        for (int i = 0; i < Building.TOP; i++) {
            int px = bx - 6 - (Building.TOP - i) * 8;
            if (i < level) g.fill(px, ry + 2, px + 6, ry + 8, Ui.CLAY_LIGHT);
            else Ui.edge(g, px, ry + 2, 6, 6, Ui.SLATE_3);
        }
        Component line = Component.translatable(full ? "killclaude.ranch.book.level.now" : "killclaude.ranch.book.level.next", gives(building, full ? level : next));
        Ui.fitted(g, font, Fonts.small(line), rx, ry + 12, wide, 1, Ui.OAT_DARK, false);
        press(g, label(building, full, open, next), bx, ry, BUTTON, ROW - 4, false, over && can, full || !open ? Ui.PLATE : can ? Ui.HEALTH : Ui.OAT_DARK);
        if (can) Ui.edge(g, bx, ry, BUTTON, ROW - 4, over ? Ui.CLAY : Ui.HEALTH);
        g.fill(rx, ry + ROW - 3, bx - 6, ry + ROW - 2, Ui.SLATE_2);
        if (!in(mouseX, mouseY, rx, ry, right() - rx, ROW - 3)) return;
        List<Component> rows = new ArrayList<>();
        rows.add(building.title());
        for (int i = building.first() == 0 ? 1 : building.first(); i <= Building.TOP; i++) {
            Component each = Component.translatable("killclaude.ranch.book.level", i, gives(building, i));
            rows.add(i <= level ? each : gray(each));
        }
        if (!full) {
            rows.add(need(Materials.some(building.price(next), Materials.timber()), built.timber() >= building.price(next)));
            if (building.bosses(next) > 0) rows.add(need(Component.translatable("killclaude.ranch.book.gate", building.bosses(next), bosses()), bosses() >= building.bosses(next)));
        }
        book.tooltip(rows);
        book.says(says(full ? "built.full" : !open ? "built.soon" : can ? "built.buy" : bosses() < building.bosses(next) ? "built.gate" : "built.poor"));
    }

    private static Component label(Building building, boolean full, boolean open, int next) {
        if (full) return Component.translatable("killclaude.ranch.book.full");
        if (!open) return Component.translatable("killclaude.ranch.book.soon");
        if (bosses() < building.bosses(next)) return Component.translatable("killclaude.ranch.book.gate.short", building.bosses(next));
        return Materials.some(building.price(next), Materials.timber());
    }

    /** What stands there at that level, and for a play thing what it does for all of yours. */
    private static Component gives(Building building, int level) {
        return building.boost() == null ? building.does(level) : Component.translatable("killclaude.ranch.book.gives", building.does(level), building.boost().says(building.boost().at(level)));
    }

    private static Component need(Component what, boolean there) {
        return what.copy().withStyle(s -> s.withColor((there ? Ui.HEALTH : Ui.CLAY) & 0xFFFFFF));
    }

    @Override
    protected boolean click(int mouseX, int mouseY) {
        Built built = MyProfile.get(Built.PART);
        for (Building building : Building.values()) {
            if (!in(mouseX, mouseY, buttonX(), rowY(building), BUTTON, ROW - 4) || !building.open() || !built.canBuy(building, bosses())) continue;
            PacketDistributor.sendToServer(new Builder.Buy(building.id(), built.level(building) + 1));
            return true;
        }
        return false;
    }
}
