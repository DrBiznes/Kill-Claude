package com.killclaude.client.hud;

import com.killclaude.client.pack.PackGrid;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.items.ItemModule;
import com.killclaude.items.client.ItemHud;
import com.killclaude.net.BuildsPayload;
import com.killclaude.net.HudPayload;
import com.killclaude.net.RunStatusPayload;
import com.killclaude.run.RunModifier;
import com.killclaude.world.hub.Hub;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** How the run stands, beside the pause menu (HUD_AND_UI §6): where you are, how far the branches are, your build or your party, and what is next. */
public final class RunPanel {
    private RunPanel() {}

    private static final int PAD = 7, ROW = 13, FRIEND = 37, FRIEND_SHORT = 20, FOOT = 17;
    private static final int GRAY = 0xFF8A877E;
    private static ItemStack token = ItemStack.EMPTY;

    /** Everyone who plays along, you too. */
    public static int party() {
        return HudState.hud().party().size();
    }

    public static void render(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        RunStatusPayload run = HudState.run();
        boolean hub = Hub.isHub(mc.level);
        Ui.panel(g, x, y, w, h, Ui.EDGE);
        int left = x + PAD, right = x + w - PAD, bottom = y + h;
        Ui.star(g, left, y + 7, 3, Ui.CLAY);
        Component layer = run != null && run.layer() > 0 ? Fonts.small(Component.translatable("killclaude.pause.layer", run.layer())) : null;
        Ui.fitted(g, font, Fonts.display(run != null ? run.title() : Component.translatable(hub ? "killclaude.pause.hub" : "killclaude.pause.elsewhere")), left + 11, y + 6,
                right - left - 11 - (layer == null ? 0 : font.width(layer) + 6), 1, Ui.IVORY, false);
        if (layer != null) rightText(g, font, layer, right, y + 7, Ui.OAT_DARK);
        int row = rule(g, left, right, y + 18);

        if (run != null) {
            row = mood(g, font, run, left, right, row);
            for (RunStatusPayload.Branch branch : run.branches()) {
                int colour = switch (branch.wool()) {
                    case THERE -> GRAY;
                    case TAKEN, YOURS -> Ui.CLAY_LIGHT;
                    case PLACED -> Ui.HEALTH;
                };
                Ui.star(g, left, row + 2, 3, colour);
                Component state = Fonts.small(Component.translatable("killclaude.pause.wool." + branch.wool().name().toLowerCase(java.util.Locale.ROOT)));
                g.drawString(font, Ui.fit(font, branch.name().getString(), right - left - 15 - font.width(state)), left + 11, row + 2, Ui.IVORY, false);
                rightText(g, font, state, right, row + 2, colour);
                row += ROW;
            }
            if (!run.branches().isEmpty()) row = rule(g, left, right, row + 1);
        }

        Component next = run != null ? run.next().orElse(null) : hub ? Component.translatable("killclaude.pause.next.hub") : null;
        int end = bottom - PAD;
        if (next != null) {
            end = bottom - FOOT - 3;
            g.fill(left, end, right, end + 1, Ui.SLATE_3);
            g.drawString(font, Ui.fit(font, Component.translatable("killclaude.pause.next", next).getString(), right - left), left, end + 6, Ui.CLAY_LIGHT, false);
        }
        if (party() > 1) friends(g, mc, left, right, row, end);
        else build(g, mc, left, right, row, end, mouseX, mouseY);
    }

    private static int mood(GuiGraphics g, Font font, RunStatusPayload run, int left, int right, int row) {
        int at = left;
        float difficulty = HudState.hud().difficulty();
        if (difficulty > 0) {
            at = DifficultyFace.still(g, font, difficulty, left, row + 1) + 10;
        }
        g.drawString(font, run.temperature(), at, row + 2, Ui.IVORY, false);
        int seconds = run.ticks() / 20;
        Component time = Fonts.small(seconds >= 3600 ? String.format("%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60) : String.format("%d:%02d", seconds / 60, seconds % 60));
        g.drawString(font, time, right - font.width(time), row + 1, Ui.IVORY, false);
        row += 14;
        // The rules of this run, for everyone in it (docs/MODIFIERS.md §2).
        for (RunModifier modifier : RunModifier.byIds(run.modifiers())) {
            RunModifierIcon.draw(g, modifier, left, row, 9, true);
            int end = g.drawString(font, modifier.displayName(), left + 13, row + 1, modifier.colour, false);
            Ui.fitted(g, font, Fonts.small(modifier.brief()), end + 6, row, right - end - 6, 1, GRAY, false);
            row += 12;
        }
        return rule(g, left, right, row);
    }

    // ---- Alone ----------------------------------------------------------------------------------

    private static void build(GuiGraphics g, Minecraft mc, int left, int right, int row, int end, int mouseX, int mouseY) {
        // A watcher has none, and whoever is down has lost sight of theirs.
        if (mc.player.isSpectator()) return;
        var inventory = mc.player.getInventory();
        List<Integer> all = PackGrid.byTier(inventory).stream().flatMap(List::stream).toList();
        g.drawString(mc.font, Component.translatable(all.isEmpty() ? "killclaude.pause.build.none" : "killclaude.pause.build"), left, row, Ui.OAT_DARK, false);
        row += 11;
        int columns = (right - left + 1) / PackGrid.CELL, rows = Math.max(1, (end - row - 12) / PackGrid.CELL);
        int fit = Math.min(all.size(), columns * rows);
        PackGrid grid = new PackGrid(inventory, List.of(all.subList(0, fit)), left, row, columns);
        grid.plates(g);
        grid.items(g, mc.font);
        row += grid.height + (fit > 0 ? 4 : 0);
        int bullets = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) if (GunKit.isBullet(inventory.getItem(i))) bullets += inventory.getItem(i).getCount();
        Component count = Component.translatable("killclaude.pause.count", bullets, ItemHud.tokens());
        if (fit < all.size()) count = Component.literal("+" + (all.size() - fit) + "  ").append(count);
        g.drawString(mc.font, Fonts.small(count), left, row - 1, Ui.OAT_DARK, false);
        PackGrid.Cell over = grid.at(mouseX, mouseY);
        if (over != null) g.renderTooltip(mc.font, over.stack(), mouseX, mouseY);
    }

    // ---- With friends ---------------------------------------------------------------------------

    private static void friends(GuiGraphics g, Minecraft mc, int left, int right, int row, int end) {
        if (token.isEmpty()) token = new ItemStack(ItemModule.TOKEN_COIN.get());
        List<HudPayload.Member> party = HudState.hud().party();
        boolean tall = party.size() * FRIEND <= end - row + 4;
        for (HudPayload.Member member : party) {
            if (row + (tall ? FRIEND : FRIEND_SHORT) > end + 4) return;
            BuildsPayload.Build build = HudState.build(member.id());
            float share = member.health() / Math.max(1, member.maxHealth());
            Ui.face(g, member.id(), left, row, 16);
            int end2 = right;
            if (build != null) {
                Component tokens = Fonts.small(Integer.toString(build.tokens()));
                g.drawString(mc.font, tokens, right - mc.font.width(tokens), row + 3, Ui.IVORY, false);
                end2 = right - mc.font.width(tokens) - 12;
                small(g, token, end2, row + 3);
            }
            int name = left + 21, wide = tall ? 80 : 56;
            g.drawString(mc.font, Ui.fit(mc.font, member.name(), wide), name, row, member.downed() ? Ui.RED : Ui.IVORY, false);
            Ui.line(g, name, row + 11, wide - 6, 2, share, share < 0.3f ? Ui.RED : Ui.HEALTH, Ui.SLATE_3);
            if (build != null) {
                if (tall) items(g, mc, build.passives(), left, right, row + 18);
                else items(g, mc, build.passives(), name + wide, end2 - 2, row);
            }
            row += tall ? FRIEND : FRIEND_SHORT;
        }
    }

    /** As many as fit, and how many more there are. */
    private static void items(GuiGraphics g, Minecraft mc, List<ItemStack> items, int left, int right, int y) {
        int fit = Math.max(0, (right - left) / PackGrid.CELL);
        boolean more = items.size() > fit;
        if (more) fit = Math.max(0, (right - left - 18) / PackGrid.CELL);
        for (int i = 0; i < Math.min(fit, items.size()); i++) {
            g.renderItem(items.get(i), left + i * PackGrid.CELL, y);
            g.renderItemDecorations(mc.font, items.get(i), left + i * PackGrid.CELL, y);
        }
        if (more) g.drawString(mc.font, Fonts.small("+" + (items.size() - fit)), left + fit * PackGrid.CELL + 2, y + 4, Ui.OAT_DARK, false);
    }

    private static void small(GuiGraphics g, ItemStack stack, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.625f, 0.625f, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    private static int rule(GuiGraphics g, int left, int right, int y) {
        g.fill(left, y, right, y + 1, Ui.SLATE_3);
        return y + 5;
    }

    /** A label in the small font, one pixel up so that it stays in the middle of its row. */
    private static void rightText(GuiGraphics g, Font font, Component text, int right, int y, int colour) {
        g.drawString(font, text, right - font.width(text), y - 1, colour, false);
    }
}
