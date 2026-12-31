package com.killclaude.world.hub.client;

import com.killclaude.client.hubscreen.Grid;
import com.killclaude.client.hubscreen.HubScreen;
import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.Ui;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemText;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.meta.unlock.Unlocked;
import com.killclaude.rooms.content.hub.HubRange.Group;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.RangePayloads;
import com.killclaude.world.hub.RangePayloads.Action;
import com.killclaude.world.hub.TrainingGround;
import com.killclaude.world.hub.loadout.TestLoadout;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The screen of the practice range's Claude (docs/HUB.md §2c): weapons to take, passives to stack, the three kits to try, and the dummies.
 * A click picks, a second click on the same takes it; on a passive the right button takes one away. Clear puts you back in your kit.
 */
public final class RangeScreen extends HubScreen {
    private enum Tab {
        WEAPONS, ITEMS, KITS, DUMMIES;

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private record Entry(String id, ItemStack stack, Tier tier, Component kind) {}

    private static final int TAB_W = 62, TAB_H = 14, STAGE = 92, ROW = 20, ROW_GAP = 4;
    private static final int IDLE_LINES = 4;
    private static final ItemStack STRAW = new ItemStack(Items.HAY_BLOCK);

    private static RangePayloads.State state = new RangePayloads.State(false, false, ~0, false);
    private static RangePayloads.@Nullable Score score;

    static void wire() {
        RangePayloads.onState = now -> {
            state = now;
            if (now.open()) Minecraft.getInstance().setScreen(new RangeScreen());
        };
        RangePayloads.onScore = now -> score = now;
    }

    private final Grid grid = new Grid(6, 5, 22, 22);
    private final List<Entry> weapons = new ArrayList<>(), items = new ArrayList<>(), kits = new ArrayList<>();
    private final int idle = (int) (Util.getMillis() / 1000 % IDLE_LINES) + 1;
    private Tab tab = Tab.WEAPONS;
    private int picked;
    private Button act, less, more;

    private RangeScreen() {
        super(Component.translatable("killclaude.range.title"));
        Unlocked mine = MyProfile.get(Unlocked.PART);
        WeaponLoot.all().stream().filter(entry -> state.everything() || mine.has(entry.id())).sorted(Comparator.comparing(WeaponLoot.Entry::kind).thenComparing(WeaponLoot.Entry::tier))
                .forEach(entry -> weapons.add(new Entry(entry.id(), entry.stack().get(), entry.tier(), Component.translatable("killclaude.range.kind." + entry.kind().name().toLowerCase(Locale.ROOT)))));
        List<Passive> passives = new ArrayList<>(List.of(Passive.values()));
        passives.sort(Comparator.comparing(passive -> passive.tier));
        for (Passive passive : passives) {
            if (state.everything() || mine.has(passive.id)) items.add(new Entry(passive.id, new ItemStack(ItemModule.item(passive)), passive.tier, passive.tier.label()));
        }
        for (StartingSet set : StartingSet.values()) kits.add(new Entry(set.id(), set.startingItems().getFirst(), Tier.COMMON, set.displayName()));
    }

    @Override
    protected ResourceLocation face() {
        return HubClient.skin(minecraft.level != null && Hub.isAfter(minecraft.level) ? TrainingGround.KEEPER : TrainingGround.KEEPER + "_off");
    }

    @Override
    protected Component line() {
        return says(TestLoadout.holds(minecraft.player) ? "holding" : "idle." + idle);
    }

    @Override
    protected boolean here() {
        return TrainingGround.here(minecraft.player);
    }

    @Override
    protected Component foot() {
        return Component.translatable("killclaude.range.foot");
    }

    private static Component says(String what) {
        return Component.translatable("killclaude.range.says." + what,
                KeyCaps.of(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_LEFT)),
                KeyCaps.of(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_RIGHT)));
    }

    // ---- Where things are -----------------------------------------------------------------------

    private int gridY() {
        return bodyY() + TAB_H + GAP;
    }

    private int stageX() {
        return x + PAD + grid.wide() + GAP + 2;
    }

    private int rightX() {
        return stageX() + STAGE + GAP + 2;
    }

    private int rightWide() {
        return x + WIDE - PAD - rightX();
    }

    private int clearX() {
        return x + WIDE - PAD - TAB_W;
    }

    @Override
    protected void layout() {
        grid.at(x + PAD, gridY());
        int by = gridY() + grid.tall() - ROW, rx = rightX(), rw = rightWide();
        act = addRenderableWidget(Button.builder(Component.empty(), b -> act()).bounds(rx, by, rw, ROW).build());
        less = addRenderableWidget(Button.builder(Component.literal("-"), b -> send(Action.LESS)).bounds(rx, by, ROW, ROW).build());
        more = addRenderableWidget(Button.builder(Component.literal("+"), b -> send(Action.MORE)).bounds(rx + rw - ROW, by, ROW, ROW).build());
        buttons();
    }

    private List<Entry> list() {
        return switch (tab) {
            case WEAPONS -> weapons;
            case ITEMS -> items;
            case KITS -> kits;
            case DUMMIES -> List.of();
        };
    }

    private @Nullable Entry one() {
        List<Entry> list = list();
        return picked >= 0 && picked < list.size() ? list.get(picked) : null;
    }

    private int have(Entry entry) {
        return TestLoadout.count(minecraft.player, entry.id());
    }

    private void buttons() {
        Entry one = one();
        act.visible = one != null && tab != Tab.ITEMS;
        less.visible = more.visible = one != null && tab == Tab.ITEMS;
        if (one == null) return;
        if (tab == Tab.WEAPONS) act.setMessage(Component.translatable(have(one) > 0 ? "killclaude.range.act.back" : "killclaude.range.act.take"));
        if (tab == Tab.KITS) act.setMessage(Component.translatable("killclaude.range.act.try"));
        less.active = have(one) > 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (minecraft.screen == this) buttons();
    }

    // ---- Doing ----------------------------------------------------------------------------------

    private void act() {
        send(tab == Tab.KITS ? Action.KIT : Action.WEAPON);
    }

    private void send(Action action) {
        Entry one = one();
        if (one != null) send(action, one.id());
    }

    private static void send(Action action, String what) {
        PacketDistributor.sendToServer(new RangePayloads.Do(action, what));
    }

    private void turn(Tab to) {
        tab = to;
        picked = 0;
        grid.top();
        buttons();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Tab to : Tab.values()) {
            if (!in(mouseX, mouseY, x + PAD + to.ordinal() * (TAB_W + 2), bodyY(), TAB_W, TAB_H)) continue;
            click();
            turn(to);
            return true;
        }
        if (in(mouseX, mouseY, clearX(), bodyY(), TAB_W, TAB_H)) {
            click();
            send(Action.CLEAR, "");
            return true;
        }
        if (tab == Tab.DUMMIES) {
            int row = dummyRow(mouseX, mouseY);
            if (row < 0) return super.mouseClicked(mouseX, mouseY, button);
            click();
            if (row < Group.values().length) send(Action.DUMMIES, Group.values()[row].id());
            else send(Action.HIT_BACK, "");
            return true;
        }
        int at = grid.at(mouseX, mouseY, list().size());
        if (at < 0) return super.mouseClicked(mouseX, mouseY, button);
        click();
        boolean again = at == picked;
        picked = at;
        // A second click takes it. On a passive the right button gives one back, picked or not.
        if (tab == Tab.ITEMS && button == 1) send(Action.LESS);
        else if (again && button == 0) send(tab == Tab.ITEMS ? Action.MORE : tab == Tab.KITS ? Action.KIT : Action.WEAPON);
        buttons();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return tab != Tab.DUMMIES && grid.scrolled(mouseX, mouseY, scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private int dummyRow(double mouseX, double mouseY) {
        for (int i = 0; i <= Group.values().length; i++) if (in(mouseX, mouseY, x + PAD, gridY() + i * (ROW + ROW_GAP), grid.wide(), ROW)) return i;
        return -1;
    }

    // ---- Drawing --------------------------------------------------------------------------------

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        for (Tab to : Tab.values()) {
            if (tab(g, x + PAD + to.ordinal() * (TAB_W + 2), Component.translatable("killclaude.range.tab." + to.id()), to == tab, true, mouseX, mouseY)) about(says("tab." + to.id()));
        }
        boolean any = TestLoadout.holds(minecraft.player);
        if (tab(g, clearX(), Component.translatable("killclaude.range.clear"), false, any, mouseX, mouseY)) about(says(any ? "clear" : "clear_none"));
        if (tab == Tab.DUMMIES) dummies(g, mouseX, mouseY);
        else things(g, mouseX, mouseY);
        if (act.visible && act.isHovered()) about(says(tab == Tab.KITS ? "try" : one() != null && have(one()) > 0 ? "back" : "take"));
        if (more.visible && more.isHovered()) about(says("more"));
        if (less.visible && less.isHovered()) about(says("less"));
    }

    /** @return whether the mouse is on it */
    private boolean tab(GuiGraphics g, int tx, Component name, boolean on, boolean lit, int mouseX, int mouseY) {
        boolean over = in(mouseX, mouseY, tx, bodyY(), TAB_W, TAB_H);
        g.fill(tx + 1, bodyY() + 1, tx + TAB_W - 1, bodyY() + TAB_H - 1, on ? Ui.SLATE_3 : Ui.SLATE_2);
        Ui.edge(g, tx, bodyY(), TAB_W, TAB_H, on ? Ui.IVORY : over && lit ? Ui.CLAY : Ui.SLATE_3);
        g.drawCenteredString(font, name, tx + TAB_W / 2, bodyY() + 3, on ? Ui.IVORY : lit ? Ui.OAT : Ui.SLATE_3);
        return over;
    }

    private void things(GuiGraphics g, int mouseX, int mouseY) {
        List<Entry> list = list();
        int under = grid.draw(g, mouseX, mouseY, list.size(), picked, i -> list.get(i).tier() == Tier.COMMON ? Ui.SLATE_3 : 0xFF000000 | list.get(i).tier().color, (gg, i, cx, cy, over) -> {
            Entry entry = list.get(i);
            gg.renderItem(entry.stack(), cx + 3, cy + 3);
            int have = have(entry);
            if (have > 0) Ui.star(gg, cx + grid.cellWide() - 8, cy + 1, 3, Ui.CLAY_LIGHT);
            if (have > 1) {
                gg.pose().pushPose();
                gg.pose().translate(0, 0, 200);
                Component count = Fonts.small(String.valueOf(have));
                gg.drawString(font, count, cx + grid.cellWide() - 2 - font.width(count), cy + grid.cellTall() - 10, Ui.IVORY, true);
                gg.pose().popPose();
            }
        });
        if (under >= 0) {
            Entry entry = list.get(under);
            tip(List.of(name(entry), entry.kind().copy().withStyle(s -> s.withColor(Ui.OAT_DARK & 0xFFFFFF))));
            about(says(tab == Tab.KITS ? "kit" : tab == Tab.ITEMS ? have(entry) > 0 ? "item_held" : "item" : have(entry) > 0 ? "weapon_held" : "weapon"));
        }
        Entry one = one();
        int sx = stageX(), sy = gridY(), tall = grid.tall();
        Parts.stage(g, font, sx, sy, STAGE, tall, one == null);
        if (one == null) {
            Parts.text(g, font, says("none"), rightX(), sy + 2, rightWide(), 6, Ui.OAT);
            return;
        }
        Parts.item(g, sx, sy, STAGE, tall, one.stack(), false);
        Parts.captions(g, font, sx, sy, STAGE, tall, one.stack().getHoverName(), 0xFF000000 | one.tier().color, one.kind());
        if (have(one) > 0) Ui.star(g, sx + STAGE - 11, sy + 4, 3, Ui.CLAY_LIGHT);
        int rx = rightX(), rw = rightWide(), ty = sy + 2;
        if (tab == Tab.KITS) {
            StartingSet set = StartingSet.byId(one.id());
            if (set == null) return;
            ty = Parts.text(g, font, set.describe(), rx, ty, rw, 4, Ui.OAT) + 4;
            for (ItemStack stack : set.shown()) {
                g.drawString(font, Fonts.small(Ui.fit(font, (stack.getCount() > 1 ? stack.getCount() + " " : "") + stack.getHoverName().getString(), rw)), rx, ty - 1, Ui.OAT_DARK, false);
                ty += 10;
            }
            return;
        }
        Component does = ItemText.brief(one.stack());
        if (does != null) Parts.text(g, font, does, rx, ty, rw, 8, Ui.OAT);
        if (tab == Tab.ITEMS) g.drawCenteredString(font, String.valueOf(have(one)), rx + rw / 2, sy + tall - ROW + 6, have(one) > 0 ? Ui.IVORY : Ui.SLATE_3);
    }

    private static Component name(Entry entry) {
        return entry.stack().getHoverName().copy().withColor(entry.tier().color);
    }

    private void dummies(GuiGraphics g, int mouseX, int mouseY) {
        Group[] groups = Group.values();
        int over = dummyRow(mouseX, mouseY);
        for (int i = 0; i <= groups.length; i++) {
            boolean on = i < groups.length ? (state.groups() & 1 << i) != 0 : state.hitBack();
            String id = i < groups.length ? groups[i].id() : "hit_back";
            int ry = gridY() + i * (ROW + ROW_GAP);
            Parts.slot(g, font, x + PAD, ry, true, on, over == i);
            g.drawString(font, Component.translatable("killclaude.range.dummies." + id), x + PAD + Parts.SLOT + 6, ry + 6, on ? Ui.IVORY : Ui.OAT_DARK, false);
            if (over == i) about(says("dummies." + id));
        }
        int sx = stageX(), sy = gridY(), tall = grid.tall();
        Parts.stage(g, font, sx, sy, STAGE, tall, false);
        Parts.item(g, sx, sy, STAGE, tall, STRAW, false);
        Parts.captions(g, font, sx, sy, STAGE, tall, Component.translatable("killclaude.range.straw"), Ui.IVORY, Component.translatable("killclaude.range.straw.below"));
        int rx = rightX(), rw = rightWide(), ty = sy + 2;
        Parts.heading(g, font, Component.translatable("killclaude.range.score"), rx, ty);
        ty += 12;
        RangePayloads.Score last = score;
        if (last == null) {
            Parts.text(g, font, Component.translatable("killclaude.range.score.none"), rx, ty, rw, 4, Ui.OAT);
            return;
        }
        String[] rows = {"hits", "damage", "a_second", "best"};
        int[] numbers = {last.hits(), last.damage(), last.aSecond(), last.best()};
        for (int i = 0; i < rows.length; i++) {
            if (i == 3) ty += 6;
            g.drawString(font, Fonts.small(Component.translatable("killclaude.range.score." + rows[i])), rx, ty - 1, Ui.OAT, false);
            Component n = Fonts.small(String.valueOf(numbers[i]));
            g.drawString(font, n, rx + rw - font.width(n), ty - 1, i == 3 ? Ui.CLAY_LIGHT : Ui.IVORY, false);
            ty += 11;
        }
    }
}
