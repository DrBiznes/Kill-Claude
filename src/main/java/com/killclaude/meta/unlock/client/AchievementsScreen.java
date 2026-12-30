package com.killclaude.meta.unlock.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.items.Tier;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.meta.unlock.Catalogue;
import com.killclaude.meta.unlock.Catalogue.Section;
import com.killclaude.meta.unlock.Catalogue.Shown;
import com.killclaude.meta.unlock.Unlocked;
import com.killclaude.meta.unlock.Unlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Every achievement on one page (docs/ACHIEVEMENTS.md): its name, what to do for it and how far you are. What it gives is named only once
 * you have it, as in the storage hall, where the same items hang as gray shapes.
 */
final class AchievementsScreen extends Screen {
    private static final int WIDE = 344, PAD = 12, TOP = 28, BOTTOM = 34, CARD = 36, GAP = 4, SLOT = 18;

    /** One achievement: the item it gives and what that asks for. */
    record Entry(Shown shown, Unlocks.Goal goal, ItemStack stack) {
        boolean earned(Unlocked mine) {
            return mine.has(shown.id());
        }

        int done(Unlocked mine) {
            return Math.min(goal.times(), mine.count(goal.deed()));
        }
    }

    private enum Show { ALL, TODO, DONE }

    private static @Nullable List<Entry> all;

    /** In the order of the storage hall's walls: weapons, then items, common first. */
    static List<Entry> all() {
        if (all != null) return all;
        List<Entry> out = new ArrayList<>();
        for (Shown shown : Catalogue.all()) {
            Unlocks.Goal goal = Unlocks.goal(shown.id());
            if (goal != null) out.add(new Entry(shown, goal, shown.stack().get()));
        }
        return all = List.copyOf(out);
    }

    static int earned() {
        Unlocked mine = MyProfile.get(Unlocked.PART);
        return (int) all().stream().filter(entry -> entry.earned(mine)).count();
    }

    private final @Nullable Screen from;
    private Show show = Show.ALL;
    private List<Entry> shown = List.of();
    private int left, top, tall;
    private double scroll;

    AchievementsScreen(@Nullable Screen from) {
        super(Component.translatable("killclaude.achievement.title"));
        this.from = from;
    }

    @Override
    protected void init() {
        tall = Math.min(height - 12, TOP + 5 * (CARD + GAP) + BOTTOM);
        left = (width - WIDE) / 2;
        top = (height - tall) / 2;
        int y = top + tall - PAD - 18;
        addRenderableWidget(Button.builder(label(), b -> {
            show = Show.values()[(show.ordinal() + 1) % Show.values().length];
            scroll = 0;
            b.setMessage(label());
        }).bounds(left + PAD, y, 90, 18).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(left + WIDE - PAD - 60, y, 60, 18).build());
    }

    private Component label() {
        return Component.translatable("killclaude.achievement.show." + show.name().toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(from);
    }

    /** From the pause menu the game stays as it was. From anywhere else it goes on. */
    @Override
    public boolean isPauseScreen() {
        return from != null && from.isPauseScreen();
    }

    private int listHeight() {
        return tall - TOP - BOTTOM;
    }

    private int cardWidth() {
        return (WIDE - 2 * PAD - 6 - GAP) / 2;
    }

    private double most() {
        int rows = (shown.size() + 1) / 2;
        return Math.max(0, rows * (CARD + GAP) - GAP - listHeight());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - scrollY * (CARD + GAP) / 2, 0, most());
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // Arrows and Page keys, for whoever has no wheel.
        int rows = switch (key) {
            case 265 -> -1;
            case 264 -> 1;
            case 266 -> -4;
            case 267 -> 4;
            default -> 0;
        };
        if (rows == 0) return super.keyPressed(key, scan, modifiers);
        scroll = Mth.clamp(scroll + rows * (CARD + GAP), 0, most());
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Unlocked mine = MyProfile.get(Unlocked.PART);
        shown = all().stream().filter(entry -> show == Show.ALL || entry.earned(mine) == (show == Show.DONE)).toList();
        scroll = Mth.clamp(scroll, 0, most());
        Ui.page(g, left, top, WIDE, tall);
        Ui.star(g, left + PAD, top + PAD, 3, Ui.CLAY);
        g.drawString(font, Fonts.display(title), left + PAD + 11, top + PAD, Ui.SLATE, false);
        Component count = Fonts.small(Component.translatable("killclaude.achievement.count", earned(), all().size()));
        g.drawString(font, count, left + WIDE - PAD - font.width(count), top + PAD - 1, Ui.SLATE_3, false);
        g.drawString(font, Fonts.small(Ui.fit(font, Component.translatable("killclaude.achievement.hall").getString(), WIDE - 2 * PAD - 160)), left + PAD + 96, top + tall - PAD - 14, Ui.OAT_DARK, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Unlocked mine = MyProfile.get(Unlocked.PART);
        int x0 = left + PAD, y0 = top + TOP, wide = cardWidth(), high = listHeight();
        if (shown.isEmpty()) g.drawString(font, Component.translatable("killclaude.achievement.none"), x0, y0 + 4, Ui.SLATE_3, false);
        Entry pointed = null;
        g.enableScissor(x0, y0, left + WIDE - PAD, y0 + high);
        for (int i = 0; i < shown.size(); i++) {
            int x = x0 + i % 2 * (wide + GAP), y = y0 + i / 2 * (CARD + GAP) - (int) scroll;
            if (y + CARD < y0 || y > y0 + high) continue;
            card(g, shown.get(i), mine, x, y, wide);
            if (mouseX >= x && mouseX < x + wide && mouseY >= Math.max(y, y0) && mouseY < Math.min(y + CARD, y0 + high)) pointed = shown.get(i);
        }
        g.disableScissor();
        if (most() > 0) {
            int bar = left + WIDE - PAD - 3, knob = Math.max(12, (int) (high * high / (high + most())));
            g.fill(bar, y0, bar + 3, y0 + high, Ui.OAT);
            int at = (int) ((high - knob) * scroll / most());
            g.fill(bar, y0 + at, bar + 3, y0 + at + knob, Ui.OAT_DARK);
        }
        if (pointed != null) g.renderTooltip(font, tip(pointed, mine), Optional.empty(), mouseX, mouseY);
    }

    /** On the page a Common's white would not show. */
    private static int frame(Tier tier) {
        return tier == Tier.COMMON ? Ui.SLATE_3 : 0xFF000000 | tier.color;
    }

    private void card(GuiGraphics g, Entry entry, Unlocked mine, int x, int y, int wide) {
        boolean have = entry.earned(mine);
        g.fill(x, y, x + wide, y + CARD, Ui.OAT_DARK);
        g.fill(x + 1, y + 1, x + wide - 1, y + CARD - 1, have ? Ui.OAT : Ui.IVORY);
        int sx = x + 5, sy = y + (CARD - SLOT) / 2, text = sx + SLOT + 6, room = x + wide - 5 - text;
        g.fill(sx, sy, sx + SLOT, sy + SLOT, have ? Ui.IVORY : Ui.OAT);
        g.renderOutline(sx, sy, SLOT, SLOT, have ? frame(entry.shown().tier()) : Ui.OAT_DARK);
        if (have) g.renderFakeItem(entry.stack(), sx + 1, sy + 1);
        else g.drawCenteredString(font, "?", sx + SLOT / 2 + 1, sy + 5, Ui.OAT_DARK);
        if (have) Ui.star(g, x + wide - 12, y + 5, 3, Ui.CLAY);
        g.drawString(font, Ui.fit(font, Unlocks.title(entry.shown().id()).getString(), room - (have ? 10 : 0)), text, y + 5, Ui.SLATE, false);
        String under = have ? Component.translatable("killclaude.achievement.reward", entry.stack().getHoverName()).getString() : entry.goal().hint().getString();
        g.drawString(font, Fonts.small(Ui.fit(font, under, room)), text, y + 14, Ui.SLATE_3, false);
        if (!have && entry.goal().times() > 1) {
            int done = entry.done(mine);
            Component count = Fonts.small(done + " / " + entry.goal().times());
            int bar = room - font.width(count) - 5;
            Ui.line(g, text, y + 28, bar, 2, done / (float) entry.goal().times(), Ui.CLAY, Ui.OAT);
            g.drawString(font, count, text + bar + 5, y + 24, Ui.SLATE_3, false);
        }
    }

    /** All of what the card had no room for. An earned one adds what the item says of itself. */
    private List<Component> tip(Entry entry, Unlocked mine) {
        boolean have = entry.earned(mine);
        List<Component> out = new ArrayList<>();
        out.add(Unlocks.title(entry.shown().id()).withColor(Ui.CLAY_LIGHT & 0xFFFFFF));
        out.add(entry.goal().hint().copy().withStyle(ChatFormatting.GRAY));
        if (!have) {
            if (entry.goal().times() > 1) out.add(Component.translatable("killclaude.unlock.progress", entry.done(mine), entry.goal().times()).withStyle(ChatFormatting.GRAY));
            out.add(Component.translatable(entry.shown().section() == Section.WEAPONS ? "killclaude.achievement.reward.hidden.weapon" : "killclaude.achievement.reward.hidden").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            out.add(Component.empty());
            out.addAll(getTooltipFromItem(minecraft, entry.stack()));
        }
        return out;
    }
}
