package com.killclaude.ranch.sewing.client;

import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.sewing.Sewing;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.client.BookArt;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** The dye pot: a colour for what the pet has on, for a flower each, and the three paints for its skin. */
final class DyePage extends SewingPage {
    private static final int PLACE = 38, SWATCH = 22, PAINT_AT = 116;
    /** In the order of a rainbow, and the ones without a colour last. */
    private static final DyeColor[] ORDER = {DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.GREEN, DyeColor.CYAN, DyeColor.LIGHT_BLUE, DyeColor.BLUE,
            DyeColor.PURPLE, DyeColor.MAGENTA, DyeColor.PINK, DyeColor.BROWN, DyeColor.WHITE, DyeColor.LIGHT_GRAY, DyeColor.GRAY, DyeColor.BLACK};
    private static final List<ItemStack> POTS = List.of(new ItemStack(Blocks.GOLD_BLOCK), new ItemStack(Blocks.ORANGE_WOOL), new ItemStack(Blocks.MAGMA_BLOCK));

    private Clothes.Slot slot = Clothes.Slot.HAT;

    DyePage(SewingScreen screen) {
        super(screen);
    }

    @Override
    Component line() {
        return says(screen.one() == null ? "nobody" : "pot");
    }

    private static int flowers() {
        return MyProfile.get(Pantry.PART).count(Ingredient.DYE_FLOWER);
    }

    private @Nullable Clothes on(Clothes.Slot place) {
        Herd.One one = screen.one();
        return one == null ? null : one.outfit().piece(place);
    }

    private @Nullable DyeColor now() {
        return gear().dye(screen.key(), slot);
    }

    /** One that has something to dye, so that the page is never open on nothing. */
    private void pick() {
        if (on(slot) != null) return;
        for (Clothes.Slot other : Clothes.Slot.values()) if (on(other) != null) {
            slot = other;
            return;
        }
    }

    private int placeX(Clothes.Slot place) {
        return left() + place.ordinal() * (PLACE + 4);
    }

    private int swatchX(int i) {
        return left() + i % 8 * (SWATCH + 2);
    }

    private int swatchY(int i) {
        return top() + PLACE + 18 + i / 8 * (SWATCH + 2);
    }

    private int washX() {
        return left() + 8 * (SWATCH + 2) + 4;
    }

    private int paintX(int i) {
        return left() + i * (Parts.SLOT + Parts.SLOT_GAP);
    }

    @Override
    void draw(GuiGraphics g, int mouseX, int mouseY) {
        pick();
        for (Clothes.Slot place : Clothes.Slot.values()) {
            Clothes piece = on(place);
            int x = placeX(place), y = top();
            boolean over = in(mouseX, mouseY, x, y, PLACE, PLACE);
            cell(g, x, y, PLACE, PLACE, piece == null ? Ui.SLATE : Ui.SLATE_2, piece != null && place == slot ? Ui.IVORY : over && piece != null ? Ui.CLAY : Ui.SLATE_3);
            if (piece != null) BookArt.piece(g, piece, tier(piece), gear().dye(screen.key(), place), x + 4, y + 4, PLACE - 8);
            if (!over) continue;
            screen.tooltip(List.of(piece == null ? Component.translatable("killclaude.sewing.bare." + place.name().toLowerCase(Locale.ROOT)) : piece.title()));
            screen.says(says(piece == null ? "bare" : "place"));
        }
        int fx = placeX(Clothes.Slot.BACK) + PLACE + 12;
        ItemStack flower = new ItemStack(Ingredient.DYE_FLOWER.icon());
        g.renderItem(flower, fx, top() + 11);
        small(g, Component.translatable("killclaude.sewing.flowers", flowers()), fx + 19, top() + 16, right() - fx - 19, flowers() > 0 ? Ui.IVORY : Ui.CLAY_LIGHT, false);
        if (in(mouseX, mouseY, fx, top() + 8, right() - fx, 22)) screen.says(says("flowers"));

        Clothes piece = on(slot);
        Parts.heading(g, font, Component.translatable("killclaude.sewing.dyes"), left(), swatchY(0) - 9);
        for (int i = 0; i < ORDER.length; i++) {
            DyeColor dye = ORDER[i];
            int x = swatchX(i), y = swatchY(i);
            boolean on = piece != null && now() == dye, over = in(mouseX, mouseY, x, y, SWATCH, SWATCH);
            cell(g, x, y, SWATCH, SWATCH, 0xFF000000 | dye.getTextureDiffuseColor(), on ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_3);
            if (piece == null || flowers() == 0 && !on) g.fill(x + 1, y + 1, x + SWATCH - 1, y + SWATCH - 1, 0x70000000 | Ui.SLATE & 0xFFFFFF);
            if (on) Ui.star(g, x + SWATCH - 9, y + 2, 3, Ui.IVORY);
            if (!over) continue;
            screen.tooltip(List.of(Component.translatable("color.minecraft." + dye.getName())));
            if (piece != null) tryOn(piece, tier(piece), dye);
            screen.says(says(piece == null ? "bare" : on ? "dye.on" : flowers() == 0 ? "dye.poor" : "dye"));
        }
        boolean dyed = piece != null && now() != null, over = in(mouseX, mouseY, washX(), swatchY(0), right() - washX(), SWATCH);
        cell(g, washX(), swatchY(0), right() - washX(), SWATCH, Ui.SLATE, over && dyed ? Ui.CLAY : Ui.SLATE_3);
        small(g, Component.translatable("killclaude.sewing.wash"), (washX() + right()) / 2, swatchY(0) + 8, right() - washX() - 6, dyed ? Ui.IVORY : Ui.PLATE, true);
        if (over) {
            if (piece != null) tryOn(piece, tier(piece), null);
            screen.says(says(dyed ? "wash" : "wash.clean"));
        }

        Parts.heading(g, font, Component.translatable("killclaude.sewing.paints"), left(), top() + PAINT_AT - 7);
        Herd.One one = screen.one();
        for (int i = 0; i < Ranch.PAINTS.size(); i++) {
            SubagentSkin paint = Ranch.PAINTS.get(i);
            int x = paintX(i), y = top() + PAINT_AT;
            boolean has = MyProfile.get(Herd.PART).hasPaint(paint), on = one != null && one.paint().equals(paint.id()), here = in(mouseX, mouseY, x, y, Parts.SLOT, Parts.SLOT);
            Parts.slot(g, font, x, y, has, on, here);
            if (has) g.renderItem(POTS.get(i), x + 2, y + 2);
            if (!here) continue;
            screen.tooltip(List.of(paint.title()));
            if (one != null) screen.tryPaint(on ? null : paint);
            screen.says(!has ? Component.translatable("killclaude.ranch.paint.none." + paint.id()) : says(one == null ? "nobody" : on ? "paint.off" : "paint"));
        }
    }

    @Override
    boolean click(int mouseX, int mouseY) {
        Herd.One one = screen.one();
        if (one == null) return false;
        for (Clothes.Slot place : Clothes.Slot.values()) if (on(place) != null && in(mouseX, mouseY, placeX(place), top(), PLACE, PLACE)) {
            slot = place;
            return true;
        }
        if (on(slot) != null) {
            for (int i = 0; i < ORDER.length; i++) if (in(mouseX, mouseY, swatchX(i), swatchY(i), SWATCH, SWATCH)) {
                if (flowers() == 0 || now() == ORDER[i]) return false;
                PacketDistributor.sendToServer(Sewing.Do.dye(one.key(), slot, ORDER[i]));
                return true;
            }
            if (now() != null && in(mouseX, mouseY, washX(), swatchY(0), right() - washX(), SWATCH)) {
                PacketDistributor.sendToServer(Sewing.Do.dye(one.key(), slot, null));
                return true;
            }
        }
        for (int i = 0; i < Ranch.PAINTS.size(); i++) if (MyProfile.get(Herd.PART).hasPaint(Ranch.PAINTS.get(i)) && in(mouseX, mouseY, paintX(i), top() + PAINT_AT, Parts.SLOT, Parts.SLOT)) {
            PacketDistributor.sendToServer(new RanchBook.Do(RanchBook.Action.PAINT, one.key(), Ranch.PAINTS.get(i).id()));
            return true;
        }
        return false;
    }
}
