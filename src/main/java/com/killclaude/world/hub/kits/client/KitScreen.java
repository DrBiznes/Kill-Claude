package com.killclaude.world.hub.kits.client;

import com.killclaude.client.hubscreen.HubScreen;
import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.hub.client.HubClient;
import com.killclaude.world.hub.kits.KitStall;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The kit teachers' screen (docs/HUB.md §2b): the three starting kits side by side, what each holds, and a button to take one. The
 * face at the top is the teacher you clicked. Its look: docs/HUD_AND_UI.md §2q.
 */
public final class KitScreen extends HubScreen {
    private static final int STAGE = 64, BUTTON = 16;

    private final Map<StartingSet, List<ItemStack>> items = new EnumMap<>(StartingSet.class);
    private final StartingSet teacher;
    private @Nullable StartingSet mine;

    public KitScreen(String mine, String teacher) {
        super(Component.translatable("killclaude.kits.title"));
        StartingSet by = StartingSet.byId(teacher);
        this.teacher = by == null ? StartingSet.BLADE : by;
        this.mine = StartingSet.byId(mine);
    }

    /** The server's word on which kit is theirs now. */
    public void mine(String set) {
        mine = StartingSet.byId(set);
    }

    public @Nullable StartingSet mine() {
        return mine;
    }

    private static Component words(String key, Object... with) {
        return Component.translatable("killclaude.kits." + key, with);
    }

    @Override
    protected ResourceLocation face() {
        return HubClient.skin(teacher.id());
    }

    @Override
    protected Component line() {
        return words("says." + teacher.id());
    }

    @Override
    protected boolean here() {
        return KitStall.at(minecraft.player);
    }

    private int column() {
        return (inner() - 2 * GAP) / 3;
    }

    private int columnX(StartingSet set) {
        return x + PAD + set.ordinal() * (column() + GAP);
    }

    private int buttonY() {
        return bodyY() + bodyTall() - BUTTON;
    }

    private List<ItemStack> items(StartingSet set) {
        return items.computeIfAbsent(set, StartingSet::shown);
    }

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int wide = column(), top = bodyY();
        for (StartingSet set : StartingSet.values()) {
            int cx = columnX(set);
            boolean yours = set == mine, over = in(mouseX, mouseY, cx, top, wide, bodyTall());
            List<ItemStack> holds = items(set);
            Parts.stage(g, font, cx, top, wide, STAGE, holds.isEmpty());
            if (!holds.isEmpty()) Parts.item(g, cx, top, wide, STAGE + 14, holds.getFirst(), false);
            Ui.fitted(g, font, Fonts.display(set.displayName()), cx + wide / 2, top + STAGE - 12, wide - 8, 1, yours ? Ui.CLAY_LIGHT : Ui.IVORY, true);
            if (yours) Ui.star(g, cx + wide - 12, top + 4, 3, Ui.CLAY_LIGHT);
            // Everything it starts with, the weapon first.
            int sy = top + STAGE + GAP, sx = cx + (wide - holds.size() * (Parts.SLOT + 2) + 2) / 2;
            for (int i = 0; i < holds.size(); i++) {
                int ix = sx + i * (Parts.SLOT + 2);
                boolean on = in(mouseX, mouseY, ix, sy, Parts.SLOT, Parts.SLOT);
                Parts.slot(g, font, ix, sy, true, false, on);
                g.renderItem(holds.get(i), ix + 2, sy + 2);
                g.renderItemDecorations(font, holds.get(i), ix + 2, sy + 2);
                if (on) tip(List.of(holds.get(i).getHoverName()));
            }
            Parts.text(g, font, set.describe(), cx + 2, sy + Parts.SLOT + GAP + 2, wide - 4, 4, Ui.OAT);
            boolean onButton = in(mouseX, mouseY, cx, buttonY(), wide, BUTTON);
            g.fill(cx + 1, buttonY() + 1, cx + wide - 1, buttonY() + BUTTON - 1, yours ? Ui.SLATE_3 : Ui.SLATE_2);
            Ui.edge(g, cx, buttonY(), wide, BUTTON, yours ? Ui.IVORY : onButton ? Ui.CLAY : Ui.SLATE_3);
            g.drawCenteredString(font, words(yours ? "yours" : "take"), cx + wide / 2, buttonY() + 4, yours ? Ui.IVORY : onButton ? Ui.CLAY_LIGHT : Ui.OAT_DARK);
            if (onButton) about(words(yours ? "says.again" : "says.take", set.displayName()));
            else if (over) about(words("says.about." + set.id()));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (StartingSet set : StartingSet.values()) {
            if (!in(mouseX, mouseY, columnX(set), buttonY(), column(), BUTTON)) continue;
            take(set);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** The button under a kit, also for the robot. */
    public void take(StartingSet set) {
        click();
        PacketDistributor.sendToServer(new KitStall.Take(set.id()));
    }
}
