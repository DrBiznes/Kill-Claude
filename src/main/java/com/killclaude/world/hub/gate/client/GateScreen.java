package com.killclaude.world.hub.gate.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.net.GateActionPayload;
import com.killclaude.net.GateActionPayload.Action;
import com.killclaude.net.GatePayload;
import com.killclaude.net.GatePayload.Member;
import com.killclaude.net.GatePayload.Phase;
import com.killclaude.client.hud.RunModifierIcon;
import com.killclaude.run.RunModifier;
import com.killclaude.run.Temperature;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.world.hub.Hub;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Claude at the gate: "Would you like to play a game?" Who goes and with what, one last change of your own kit, how hard it gets, the Subagent
 * that comes along, and Start. The host decides; friends can look, change their kit and get ready. Its look: docs/HUD_AND_UI.md §2i.
 */
public final class GateScreen extends Screen {
    private static final int WIDE = 400, TALL = 212, PAD = 8, GAP = 4, ROW = 20, FACE = 22, SEATS = 4, CARD = 52, SLOT = 18, SOCKETS = 3;
    private static final ResourceLocation SKIN = KcIds.id("textures/entity/claude/host.png");

    /** What still wants a yes. */
    private enum Sure { NO, START, START_OVER }

    private final Map<StartingSet, List<ItemStack>> items = new EnumMap<>(StartingSet.class);
    private Sure sure = Sure.NO;
    private int x, y, w, inner;
    private Button main, second, watch;
    /** What the mouse is on, told once everything else is drawn. */
    private ItemStack under = ItemStack.EMPTY;
    private List<FormattedCharSequence> tip = List.of();

    GateScreen() {
        super(Component.translatable("killclaude.gate.title"));
    }

    @Override
    protected void init() {
        w = Math.min(WIDE, width - 8);
        inner = w - 2 * PAD;
        x = (width - w) / 2;
        y = Math.max(2, (height - TALL) / 2);
        StartingSet[] sets = StartingSet.values();
        int each = (inner + GAP) / sets.length - GAP;
        for (int i = 0; i < sets.length; i++) addRenderableWidget(new KitButton(sets[i], x + PAD + i * (each + GAP), kitY() + 11, each));
        Temperature[] levels = Temperature.values();
        int level = (levelsWide() + GAP) / levels.length - GAP;
        for (int i = 0; i < levels.length; i++) addRenderableWidget(new LevelButton(levels[i], x + PAD + i * (level + GAP), levelY() + 11, level));
        second = addRenderableWidget(Button.builder(Component.empty(), b -> pressSecond()).bounds(x + PAD, y + TALL - PAD - ROW, 0, ROW).build());
        watch = addRenderableWidget(Button.builder(Component.empty(), b -> GateClient.send(new GateActionPayload(GateClient.me() == null ? Action.PLAY : Action.WATCH)))
                .bounds(x + PAD, y + TALL - PAD - ROW, 0, ROW).build());
        main = addRenderableWidget(Button.builder(Component.empty(), b -> pressMain()).bounds(x + PAD, y + TALL - PAD - ROW, 0, ROW).build());
        refresh();
    }

    private int cardsY() {
        return y + PAD + FACE + 6;
    }

    private int kitY() {
        return cardsY() + CARD + 6;
    }

    private int levelY() {
        return kitY() + 11 + ROW + 6;
    }

    private int levelsWide() {
        return inner / 2;
    }

    // ---- The two buttons ------------------------------------------------------------------------

    private static boolean host() {
        Member me = GateClient.me();
        return me != null && me.host();
    }

    private static long waiting() {
        return GateClient.now().members().stream().filter(member -> !member.ready()).count();
    }

    private void refresh() {
        GatePayload now = GateClient.now();
        Member me = GateClient.me();
        boolean called = now.phase() == Phase.CALLED;
        String first, other;
        main.active = true;
        if (called && host()) {
            long waiting = waiting();
            boolean stands = now.built() >= 100;
            // Everybody else is there: it goes by itself.
            main.active = waiting > 0;
            first = waiting > 0 ? "go_now" : stands ? "leaving" : "building";
            other = "call_off";
        } else if (called) {
            main.active = me != null;
            first = me != null && me.ready() ? "not_ready" : "ready";
            other = "close";
        } else if (!host()) {
            main.active = false;
            first = me == null ? "watching" : "wait_host";
            other = "close";
        } else if (sure != Sure.NO) {
            first = "yes";
            other = "not_yet";
        } else {
            first = now.left() != null ? "go_on" : "start";
            other = now.left() != null ? "start_over" : "close";
        }
        // With no more here than seats, this is where you sit out; with more, the party's screen and the bench have it.
        watch.visible = minecraft.player.connection.getOnlinePlayers().size() <= SEATS && sure == Sure.NO
                && (now.phase() == Phase.QUIET || called && !host());
        watch.setMessage(Component.translatable("killclaude.gate.button." + (me == null ? "play" : "spectate")));
        int each = (inner - (watch.visible ? 2 : 1) * GAP) / (watch.visible ? 3 : 2);
        second.setWidth(each);
        watch.setX(x + PAD + each + GAP);
        watch.setWidth(each);
        main.setWidth(each);
        main.setX(x + w - PAD - each);
        main.setMessage(Component.translatable("killclaude.gate.button." + first));
        second.setMessage(Component.translatable("killclaude.gate.button." + other));
    }

    private void pressMain() {
        GatePayload now = GateClient.now();
        if (now.phase() == Phase.CALLED) {
            if (host()) GateClient.send(new GateActionPayload(Action.GO_NOW));
            else GateClient.toggleReady();
            return;
        }
        if (sure == Sure.NO && now.left() == null) {
            sure = Sure.START;
            return;
        }
        GateClient.send(new GateActionPayload(sure == Sure.NO ? Action.GO_ON : Action.START));
        // So that they see the gate light up.
        onClose();
    }

    private void pressSecond() {
        if (GateClient.now().phase() == Phase.CALLED && host()) {
            GateClient.send(new GateActionPayload(Action.CALL_OFF));
            onClose();
        } else if (sure != Sure.NO) sure = Sure.NO;
        else if (host() && GateClient.now().left() != null) sure = Sure.START_OVER;
        else onClose();
    }

    @Override
    public void tick() {
        if (GateClient.now().phase() != Phase.QUIET) sure = Sure.NO;
        refresh();
    }

    @Override
    public void removed() {
        GateClient.send(new GateActionPayload(Action.CLOSED));
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (GateClient.READY.matches(key, scan)) {
            GateClient.toggleReady();
            return true;
        }
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** The server goes on, and the friends too. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- Drawing --------------------------------------------------------------------------------

    /** No blur: friends and the gate stay in sight around it. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Darker than other panels: Claude and his name stand right behind it.
        g.fill(x + 1, y + 1, x + w - 1, y + TALL - 1, 0xD0000000 | Ui.SLATE & 0xFFFFFF);
        Ui.panel(g, x, y, w, TALL, Ui.EDGE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        under = ItemStack.EMPTY;
        tip = List.of();
        says(g);
        List<Member> members = GateClient.now().members();
        int each = (inner + GAP) / SEATS - GAP;
        for (int i = 0; i < SEATS; i++) {
            int cx = x + PAD + i * (each + GAP);
            if (i < members.size()) card(g, members.get(i), cx, each, mouseX, mouseY);
            else Ui.edge(g, cx, cardsY(), each, CARD, Ui.SLATE_3);
        }
        label(g, "kit", x + PAD, kitY());
        label(g, "temperature", x + PAD, levelY());
        subagent(g, mouseX, mouseY);
        modifiers(g, mouseX, mouseY);
        if (!under.isEmpty()) g.renderTooltip(font, under, mouseX, mouseY);
        else if (!tip.isEmpty()) g.renderTooltip(font, tip, mouseX, mouseY);
    }

    private void label(GuiGraphics g, String key, int lx, int ly) {
        g.drawString(font, Fonts.small(Component.translatable("killclaude.gate." + key)), lx, ly - 1, Ui.OAT_DARK, false);
    }

    /** His face and what he says: the question, "are you sure", or how far it is. */
    private void says(GuiGraphics g) {
        int fx = x + PAD, fy = y + PAD, tx = fx + FACE + 6;
        Ui.claudeFace(g, SKIN, fx, fy, FACE);
        List<FormattedCharSequence> lines = font.split(Fonts.voice(line()), inner - FACE - 6);
        int ty = fy + (lines.size() == 1 ? 7 : 2);
        for (int i = 0; i < Math.min(2, lines.size()); i++) g.drawString(font, lines.get(i), tx, ty + i * 10, Ui.IVORY, false);
        if (GateClient.now().phase() == Phase.CALLED) Ui.line(g, fx, cardsY() - 4, inner, 2, GateClient.now().built() / 100f, Ui.CLAY, Ui.SLATE_3);
    }

    private Component line() {
        GatePayload now = GateClient.now();
        if (now.phase() == Phase.CALLED) return Component.translatable("killclaude.gate.says." + (now.built() < 100 ? "building" : "stands"));
        if (sure == Sure.START_OVER) return Component.translatable("killclaude.gate.says.sure_over");
        if (sure == Sure.START) return Component.translatable(Hub.line(minecraft.level, "2"));
        if (now.left() == null) return Component.translatable(Hub.line(minecraft.level, "1"));
        Layer world = Layers.find(now.left().world());
        return Component.translatable("killclaude.gate.says.left", world == null ? Component.empty() : world.title(),
                Component.translatable("killclaude.hub.left.wools." + Math.min(now.left().wools(), 3)), now.left().minutes());
    }

    /** Who, with what, and whether they are ready. */
    private void card(GuiGraphics g, Member member, int cx, int each, int mouseX, int mouseY) {
        int cy = cardsY();
        boolean mine = minecraft.player != null && member.id().equals(minecraft.player.getUUID()), called = GateClient.now().phase() != Phase.QUIET;
        g.fill(cx + 1, cy + 1, cx + each - 1, cy + CARD - 1, Ui.SLATE_2);
        Ui.edge(g, cx, cy, each, CARD, mine ? Ui.IVORY : Ui.EDGE);
        Ui.face(g, member.id(), cx + 5, cy + 5, 16);
        g.drawString(font, Ui.fit(font, member.name(), each - 38), cx + 25, cy + 5, Ui.IVORY, false);
        StartingSet set = StartingSet.byId(member.set());
        if (set != null) {
            g.drawString(font, Fonts.small(Ui.fit(font, set.displayName().getString(), each - 30)), cx + 25, cy + 14, Ui.OAT_DARK, false);
            List<ItemStack> stacks = items(set);
            int step = Math.min(SLOT, (each - 8) / Math.max(1, stacks.size()));
            for (int i = 0; i < stacks.size(); i++) {
                int sx = cx + 4 + i * step, sy = cy + 29;
                g.renderItem(stacks.get(i), sx, sy);
                g.renderItemDecorations(font, stacks.get(i), sx, sy);
                if (in(mouseX, mouseY, sx, sy, step, SLOT)) under = stacks.get(i);
            }
        }
        if (!called) return;
        if (member.ready()) Ui.star(g, cx + each - 12, cy + 5, 3, Ui.CLAY_LIGHT);
        else Ui.thinking(g, cx + each - 12, cy + 5, Ui.CLAY_LIGHT);
    }

    /** Yours. Which one comes along is picked at the ranch. */
    private void subagent(GuiGraphics g, int mouseX, int mouseY) {
        int sx = x + PAD + levelsWide() + 10, sy = levelY(), wide = socketsX() - 10 - sx;
        label(g, "subagent", sx, sy);
        Herd herd = MyProfile.get(Herd.PART);
        Herd.One one = herd.with().isEmpty() ? null : herd.get(herd.with());
        SubagentKind kind = one == null ? null : one.isA();
        g.fill(sx, sy + 11, sx + wide, sy + 11 + ROW, Ui.SLATE_2);
        Ui.edge(g, sx, sy + 11, wide, ROW, kind == null ? Ui.SLATE_3 : Ui.EDGE);
        String name = kind == null ? Component.translatable("killclaude.gate.subagent.none").getString() : one.name().isEmpty() ? kind.title().getString() : one.name();
        if (kind != null) Ui.star(g, sx + 6, sy + 17, 3, Ui.CLAY_LIGHT);
        g.drawString(font, Ui.fit(font, name, wide - (kind == null ? 10 : 22)), sx + (kind == null ? 6 : 17), sy + 17, kind == null ? Ui.PLATE : Ui.IVORY, false);
        if (in(mouseX, mouseY, sx, sy + 11, wide, ROW)) tip = font.split(Component.translatable("killclaude.gate.subagent.tip"), 170);
    }

    private int socketsX() {
        return x + w - PAD - SOCKETS * (ROW + 2) + 2;
    }

    /** The rules of the run (docs/MODIFIERS.md): everyone sees which are on, and the host switches them. Empty sockets are room for what isn't in the game yet. */
    private void modifiers(GuiGraphics g, int mouseX, int mouseY) {
        int mx = socketsX(), my = levelY();
        label(g, "modifiers", mx, my);
        RunModifier[] all = RunModifier.values();
        for (int i = 0; i < SOCKETS; i++) {
            int sx = mx + i * (ROW + 2);
            RunModifier modifier = i < all.length ? all[i] : null;
            boolean on = modifier != null && GateClient.now().modifiers().contains(modifier.id()), over = in(mouseX, mouseY, sx, my + 11, ROW, ROW);
            g.fill(sx, my + 11, sx + ROW, my + 11 + ROW, Ui.SLATE_2);
            Ui.edge(g, sx, my + 11, ROW, ROW, on ? modifier.colour : over && modifier != null && canSwitch() ? Ui.IVORY : Ui.SLATE_3);
            if (modifier == null) Ui.star(g, sx + 7, my + 18, 0, Ui.SLATE_3);
            else RunModifierIcon.draw(g, modifier, sx + 2, my + 13, 16, on);
            if (!over) continue;
            if (modifier == null) tip = font.split(Component.translatable("killclaude.gate.modifiers.tip"), 170);
            else tip = RunModifierIcon.tip(font, modifier, on, canSwitch() ? "switch" : host() ? "kept" : "host");
        }
    }

    /** The host, and not for a run that goes on: that keeps its own. */
    private static boolean canSwitch() {
        return host() && !GateClient.now().goesOn() && GateClient.now().phase() != Phase.LEAVING;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        RunModifier[] all = RunModifier.values();
        for (int i = 0; i < Math.min(SOCKETS, all.length); i++) {
            if (!in((int) mouseX, (int) mouseY, socketsX() + i * (ROW + 2), levelY() + 11, ROW, ROW) || !canSwitch()) continue;
            GateClient.send(new GateActionPayload(Action.MODIFIER, all[i].id()));
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean in(int mouseX, int mouseY, int ax, int ay, int wide, int tall) {
        return mouseX >= ax && mouseX < ax + wide && mouseY >= ay && mouseY < ay + tall;
    }

    private List<ItemStack> items(StartingSet set) {
        return items.computeIfAbsent(set, StartingSet::shown);
    }

    /** How hard. Everyone sees which one it is, and the host picks it. A run that goes on keeps its own. */
    private final class LevelButton extends Button {
        private final Temperature level;

        LevelButton(Temperature level, int bx, int by, int wide) {
            super(bx, by, wide, ROW, level.displayName(), b -> GateClient.send(new GateActionPayload(Action.TEMPERATURE, level.id())), DEFAULT_NARRATION);
            this.level = level;
            setTooltip(Tooltip.create(Component.translatable("killclaude.temperature", level.degrees, level.displayName()).append("\n").append(level.describe())));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            active = host() && !GateClient.now().goesOn();
            super.renderWidget(g, mouseX, mouseY, partialTick);
            if (!GateClient.now().temperature().equals(level.id())) return;
            Ui.edge(g, getX(), getY(), getWidth(), getHeight(), level.colour());
        }
    }

    /** Your own kit, up to the last moment. */
    private final class KitButton extends Button {
        private final StartingSet set;

        KitButton(StartingSet set, int bx, int by, int wide) {
            super(bx, by, wide, ROW, set.displayName(), b -> GateClient.send(new GateActionPayload(Action.CHOOSE, set.id())), DEFAULT_NARRATION);
            this.set = set;
            setTooltip(Tooltip.create(set.describe()));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            @Nullable Member me = GateClient.me();
            active = me != null;
            super.renderWidget(g, mouseX, mouseY, partialTick);
            g.renderItem(items(set).getFirst(), getX() + 4, getY() + 2);
            if (me == null || !set.id().equals(me.set())) return;
            Ui.edge(g, getX(), getY(), getWidth(), getHeight(), Ui.IVORY);
            Ui.star(g, getX() + getWidth() - 9, getY() + 2, 3, Ui.CLAY_LIGHT);
        }

        @Override
        public void renderString(GuiGraphics g, Font font, int colour) {
            g.drawString(font, Ui.fit(font, getMessage().getString(), getWidth() - 26), getX() + 23, getY() + (getHeight() - 8) / 2, colour);
        }
    }
}
