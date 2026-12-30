package com.killclaude.client.menu;

import com.killclaude.KillClaude;
import com.killclaude.ai.ModelBrain;
import com.killclaude.ai.model.Address;
import com.killclaude.ai.model.Key;
import com.killclaude.ai.model.Keys;
import com.killclaude.ai.model.Money;
import com.killclaude.ai.model.Setup;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The page "Claude" in the options (docs/AI_DIRECTOR.md §8): whether a real model plays him, which one, on whose key, and what it may cost.
 * Only for whoever hosts. Everything stays on this machine; a friend's game never asks for it.
 */
public final class ClaudeScreen extends Screen {
    private static final int HALF = 152, GAP = 6, WIDE = HALF * 2 + GAP, ROW = 23, LABEL = 52;

    private final Screen parent;
    private final Setup setup = Setup.get();
    /** Survives the page being laid out anew. The key typed so far does not: it goes when the page does. */
    private Component status = Component.empty();
    private boolean bad;
    private @Nullable EditBox key;
    private @Nullable CompletableFuture<?> asking;
    private int y;

    public ClaudeScreen(Screen parent) {
        super(Component.translatable("killclaude.claude.title"));
        this.parent = parent;
    }

    /** Puts the way here into Minecraft's options, for whoever hosts. */
    static void onOptions(ScreenEvent.Init.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getScreen().getClass() != OptionsScreen.class || mc.level != null && !mc.isLocalServer()) return;
        event.addListener(Button.builder(Component.translatable("killclaude.claude.open"), b -> mc.setScreen(new ClaudeScreen(event.getScreen())))
                .bounds(event.getScreen().width - 84, 6, 78, 20).build());
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("killclaude.claude." + key, with);
    }

    private int left() {
        return (width - WIDE) / 2;
    }

    private int right() {
        return left() + HALF + GAP;
    }

    @Override
    protected void init() {
        y = Math.max(20, height / 2 - 100);
        boolean other = setup.provider == Setup.Provider.OPENAI_STYLE;
        addRenderableWidget(CycleButton.onOffBuilder(setup.on).withTooltip(on -> Tooltip.create(text("on.tip"))).create(left(), y, HALF, 20, text("on"), (b, on) -> {
            setup.on = on;
            save();
        }));
        addRenderableWidget(CycleButton.<Setup.Provider>builder(p -> text("provider." + p.name().toLowerCase(Locale.ROOT))).withValues(Setup.Provider.values()).withInitialValue(setup.provider)
                .withTooltip(p -> Tooltip.create(text("provider.tip"))).create(right(), y, HALF, 20, text("provider"), (b, p) -> {
                    setup.provider = p;
                    save();
                    status = Component.empty();
                    rebuildWidgets();
                }));
        y += ROW;
        if (other) {
            box("address", left(), WIDE, setup.address, "address.hint", null, typed -> {
                setup.address = typed.strip();
                save();
            }).setMaxLength(200);
            y += ROW;
        }
        keyRow();
        y += ROW;
        if (other) {
            box("plan_model", left(), HALF, setup.planModel, "model.hint", null, typed -> {
                setup.planModel = typed.strip();
                save();
            });
            box("talk_model", right(), HALF, setup.talkModel, "talk_model.hint", null, typed -> {
                setup.talkModel = typed.strip();
                save();
            });
            y += ROW;
            box("price_in", left(), HALF, number(setup.priceIn), "price.hint", "price.tip", typed -> amount(typed, true, v -> setup.priceIn = v));
            box("price_out", right(), HALF, number(setup.priceOut), "price.hint", "price.tip", typed -> amount(typed, true, v -> setup.priceOut = v));
        } else {
            addRenderableWidget(CycleButton.<Setup.Choice>builder(c -> text("choice." + c.name().toLowerCase(Locale.ROOT), c.layer)).withValues(Setup.Choice.values()).withInitialValue(setup.choice)
                    .withTooltip(c -> Tooltip.create(text("choice.tip", c.plan, c.talk))).create(left(), y, WIDE, 20, text("choice"), (b, c) -> {
                        setup.choice = c;
                        save();
                    }));
        }
        y += ROW;
        box("cap_run", left(), HALF, number(setup.capRun), null, "cap.tip", typed -> amount(typed, false, v -> setup.capRun = v));
        box("cap_month", right(), HALF, number(setup.capMonth), null, "cap.tip", typed -> amount(typed, false, v -> setup.capMonth = v));
        y += ROW;
        Button test = addRenderableWidget(Button.builder(text("test"), b -> test()).bounds(left(), height - 25, HALF, 20).tooltip(Tooltip.create(text("test.tip"))).build());
        test.active = asking == null;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(right(), height - 25, HALF, 20).build());
    }

    /** What was typed is hidden, is never read aloud, and is gone from the page as soon as it is saved. */
    private void keyRow() {
        Address where = setup.where();
        Key saved = where == null ? null : Keys.of(where);
        key = new EditBox(font, left() + LABEL, y, WIDE - LABEL - 2 * 54, 20, text("key")) {
            @Override
            protected MutableComponent createNarrationMessage() {
                return text("key");
            }

            @Override
            public String getHighlighted() {
                return "";
            }
        };
        key.setMaxLength(400);
        key.setFormatter((shown, from) -> FormattedCharSequence.forward("*".repeat(shown.length()), Style.EMPTY));
        key.setHint((saved == null ? text("key.none") : text(Keys.fromComputer(where) ? "key.computer" : "key.saved", saved.lastFour())).withColor(0x8E8D94));
        key.setTooltip(Tooltip.create(text("key.tip")));
        addRenderableOnly((g, mx, my, pt) -> label(g, text("key"), left(), key.getY()));
        addRenderableWidget(key);
        addRenderableWidget(Button.builder(text("key.save"), b -> saveKey()).bounds(left() + WIDE - 106, y, 52, 20).build());
        addRenderableWidget(Button.builder(text("key.forget"), b -> {
            if (where != null && !Keys.set(where, "")) say(text("cant_save"), true);
            rebuildWidgets();
        }).bounds(left() + WIDE - 52, y, 52, 20).build()).active = saved != null && !Keys.fromComputer(where);
    }

    private void saveKey() {
        if (key == null || key.getValue().isBlank()) return;
        Address where = setup.where();
        if (where == null) {
            say(text("bad_address"), true);
            return;
        }
        boolean kept = Keys.set(where, key.getValue());
        say(kept ? Component.empty() : text("cant_save"), !kept);
        rebuildWidgets();
    }

    private EditBox box(String id, int x, int w, String value, @Nullable String hint, @Nullable String tip, Consumer<String> typed) {
        int at = y;
        addRenderableOnly((g, mx, my, pt) -> label(g, text(id), x, at));
        EditBox box = new EditBox(font, x + LABEL, y, w - LABEL, 20, text(id));
        box.setMaxLength(100);
        box.setValue(value);
        box.moveCursorToStart(false);
        if (hint != null) box.setHint(text(hint).withColor(0x8E8D94));
        if (tip != null) box.setTooltip(Tooltip.create(text(tip)));
        box.setResponder(typed);
        return addRenderableWidget(box);
    }

    private void label(GuiGraphics g, Component text, int x, int at) {
        g.drawString(font, text, x, at + 6, Ui.OAT);
    }

    private static String number(@Nullable Double value) {
        if (value == null) return "";
        return value == Math.rint(value) ? String.valueOf(value.longValue()) : String.valueOf(value);
    }

    private void amount(String typed, boolean mayBeEmpty, Consumer<@Nullable Double> set) {
        String s = typed.strip().replace(',', '.');
        if (s.isEmpty() && mayBeEmpty) {
            set.accept(null);
            save();
            return;
        }
        // Nothing that Java would also read as a number, such as 1e9 or NaN.
        if (!s.matches("\\d{1,4}(\\.\\d{0,4})?")) {
            say(text("bad_number"), true);
            return;
        }
        set.accept(Double.valueOf(s));
        save();
    }

    private void save() {
        boolean kept = setup.save();
        say(kept ? Component.empty() : text("cant_save"), !kept);
    }

    private void say(Component what, boolean isBad) {
        status = what;
        bad = isBad;
    }

    private void test() {
        // Somebody who typed a key and went straight for Test.
        saveKey();
        if (bad) return;
        if (setup.where() == null) {
            say(text("bad_address"), true);
            return;
        }
        if (!setup.complete()) {
            say(text("incomplete"), true);
            return;
        }
        say(text("testing"), false);
        CompletableFuture<String> ask;
        try {
            ask = ModelBrain.host().test();
        } catch (RuntimeException e) {
            ask = CompletableFuture.failedFuture(e);
        }
        asking = ask;
        rebuildWidgets();
        ask.whenCompleteAsync((line, e) -> {
            asking = null;
            if (e == null) say(text("works", line), false);
            else {
                var problem = ModelBrain.problem(e);
                KillClaude.LOGGER.warn("[claude] the test failed: {}", e.getCause() == null ? e : String.valueOf(e.getCause()));
                String words = Component.translatable(problem.key()).getString();
                say(Component.literal(words.substring(0, 1).toUpperCase(Locale.ROOT) + words.substring(1)), true);
            }
            if (minecraft != null && minecraft.screen == this) rebuildWidgets();
        }, Minecraft.getInstance());
    }

    /** What the page says at the bottom, for the self-test. */
    public String status() {
        return status.getString();
    }

    /** Small print over a moving picture can't be read. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int top = Math.max(1, height / 2 - 123);
        Ui.panel(g, left() - 10, top, WIDE + 20, height - 29 - top, Ui.EDGE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, Fonts.display(title), width / 2, Math.max(7, height / 2 - 115), Ui.IVORY);
        Money money = Money.host();
        int at = y + 2;
        g.drawCenteredString(font, Fonts.small(text("spent", Money.text(money.run()), Money.text(money.month()), Money.text(money.total()))), width / 2, at - 1, Ui.OAT_DARK);
        Component below = status.getString().isEmpty() && minecraft.level != null ? text("next_run") : status;
        List<FormattedCharSequence> lines = font.split(below, WIDE);
        for (int i = 0; i < Math.min(3, lines.size()); i++) g.drawCenteredString(font, lines.get(i), width / 2, at + 13 + i * 10, bad ? Ui.RED : Ui.HEALTH);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
