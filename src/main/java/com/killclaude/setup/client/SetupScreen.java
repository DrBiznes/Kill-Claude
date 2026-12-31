package com.killclaude.setup.client;

import com.killclaude.ai.model.Address;
import com.killclaude.ai.model.Key;
import com.killclaude.ai.model.Keys;
import com.killclaude.ai.model.Setup;
import com.killclaude.camera.client.CameraClient;
import com.killclaude.camera.client.CameraScreen;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.HudLayoutScreen;
import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.Ui;
import com.killclaude.voice.client.MicMeter;
import com.killclaude.voice.client.Voice;
import com.killclaude.voice.client.VoiceClient;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

/**
 * The first-time setup (docs/HUD_AND_UI.md §6e): a few pages of controls, with one plain line at most; the rest is in tooltips. Claude and his key, the size of
 * everything on screen, how the game is seen and heard, and voice chat. What a page sets is set at once, so going back or leaving loses
 * nothing. The same pages open from the options later.
 */
public final class SetupScreen extends Screen {
    private static final int HALF = 152, GAP = 6, WIDE = HALF * 2 + GAP, ROW = 23, HIGH = 150, LINE = 10;
    /** Where an Anthropic key is made. */
    private static final String KEYS = "https://platform.claude.com/settings/keys";
    private static final String KEY_START = "sk-ant-";

    private enum Page { CLAUDE, SCREEN, COMFORT, VOICE }

    private final @Nullable Screen parent;
    /** The real first start: there is no way out but through. */
    private final boolean first;
    private final List<Page> pages = new ArrayList<>();
    private int at;
    private boolean voiceOn, openMic;
    private Component status = Component.empty();
    private boolean bad;
    private @Nullable EditBox key;
    /** The microphone being shown on the voice page, and only while that page is up. */
    private @Nullable MicMeter meter;
    private int top, y;

    public SetupScreen(@Nullable Screen parent, boolean first, int page) {
        super(text("title"));
        this.parent = parent;
        this.first = first;
        pages.add(Page.CLAUDE);
        pages.add(Page.SCREEN);
        pages.add(Page.COMFORT);
        if (Voice.installed()) pages.add(Page.VOICE);
        at = Math.min(Math.max(page, 0), pages.size() - 1);
        // What we recommend, until somebody has been asked once.
        voiceOn = !Voice.installed() || !Voice.wasIntroduced() || !Voice.off();
        openMic = !Voice.installed() || !Voice.wasIntroduced() || Voice.openMic();
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("killclaude.setup." + key, with);
    }

    private int left() {
        return (width - WIDE) / 2;
    }

    private int right() {
        return left() + HALF + GAP;
    }

    private int bottom() {
        return Math.min(height - 4, top + HIGH);
    }

    @Override
    protected void init() {
        top = Math.max(4, (height - HIGH) / 2);
        y = top + 36;
        key = null;
        Page page = pages.get(at);
        if (page != Page.VOICE || !voiceOn) deafen();
        switch (page) {
            case CLAUDE -> claude();
            case SCREEN -> screen();
            case COMFORT -> comfort();
            case VOICE -> voice();
        }
        int low = bottom() - 26;
        boolean last = at == pages.size() - 1;
        if (at > 0) addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, b -> go(at - 1)).bounds(left(), low, 70, 20).build());
        else if (!first) addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> leave()).bounds(left(), low, 70, 20).build());
        Component next = last ? text(first ? "start" : "done") : page == Page.CLAUDE && !hasKey() ? text("claude.later") : text("next");
        addRenderableWidget(Button.builder(next, b -> {
            if (page == Page.CLAUDE && !typedKey()) return;
            if (last) finish();
            else go(at + 1);
        }).bounds(left() + WIDE - 110, low, 110, 20).build());
    }

    private void go(int to) {
        if (pages.get(at) == Page.VOICE) VoiceClient.chosen(voiceOn, openMic);
        at = to;
        status = Component.empty();
        rebuildWidgets();
    }

    /** For robots: to this page. */
    public void show(int page) {
        go(Math.min(Math.max(page, 0), pages.size() - 1));
    }

    // ---- The pages ------------------------------------------------------------------------------

    private void claude() {
        Setup setup = Setup.get();
        words(text("claude.line", Setup.Choice.NORMAL.layer, money(setup.capRun), money(setup.capMonth)), Ui.OAT);
        if (setup.provider != Setup.Provider.ANTHROPIC) {
            words(text("claude.other"), Ui.OAT_DARK);
            return;
        }
        Key saved = Keys.of(Address.ANTHROPIC);
        addRenderableWidget(Button.builder(text("claude.get"), b -> Util.getPlatform().openUri(URI.create(KEYS))).bounds(left(), y, 100, 20).tooltip(Tooltip.create(text("claude.get.tip", KEYS))).build());
        key = new EditBox(font, left() + 104, y, WIDE - 104 - 54, 20, text("claude.key")) {
            @Override
            protected MutableComponent createNarrationMessage() {
                return text("claude.key");
            }

            @Override
            public String getHighlighted() {
                return "";
            }
        };
        key.setMaxLength(400);
        key.setFormatter((shown, from) -> FormattedCharSequence.forward("*".repeat(shown.length()), Style.EMPTY));
        key.setHint((saved == null ? text("claude.key.none") : text("claude.key.saved", saved.lastFour())).withColor(Ui.PLATE));
        key.setTooltip(Tooltip.create(text("claude.key.tip")));
        addRenderableWidget(key);
        addRenderableWidget(Button.builder(text("claude.key.save"), b -> {
            if (typedKey()) rebuildWidgets();
        }).bounds(left() + WIDE - 50, y, 50, 20).build());
        y += ROW + 2;
        if (status.getString().isEmpty() && saved != null) say(text(setup.on ? "claude.live" : "claude.has_key"), false);
    }

    private boolean hasKey() {
        return Setup.get().provider == Setup.Provider.ANTHROPIC && Keys.of(Address.ANTHROPIC) != null;
    }

    /**
     * Keeps a key that stands in the box, and with it switches the live Claude on: somebody who pasted one wants him.
     *
     * @return false if what stands there can't be a key; the page then says so and stays
     */
    private boolean typedKey() {
        if (key == null || key.getValue().isBlank()) return true;
        String typed = key.getValue().strip();
        if (!typed.startsWith(KEY_START)) {
            say(text("claude.not_a_key", KEY_START), true);
            return false;
        }
        Setup setup = Setup.get();
        setup.on = true;
        if (!Keys.set(Address.ANTHROPIC, typed) || !setup.save()) {
            say(text("claude.cant_save"), true);
            return false;
        }
        key.setValue("");
        say(text("claude.live"), false);
        return true;
    }

    private void screen() {
        int now = SetupClient.scale(), best = SetupClient.recommended(), most = SetupClient.biggest();
        Button smaller = addRenderableWidget(Button.builder(Component.literal("-"), b -> SetupClient.scale(now - 1)).bounds(left(), y, 20, 20).build());
        smaller.active = now > 1;
        Button bigger = addRenderableWidget(Button.builder(Component.literal("+"), b -> SetupClient.scale(now + 1)).bounds(left() + HALF - 20, y, 20, 20).build());
        bigger.active = now < most;
        int row = y;
        addRenderableOnly((g, mx, my, pt) -> g.drawCenteredString(font, text(now == best ? "screen.size.best" : "screen.size", now), left() + HALF / 2, row + 6, now == best ? Ui.HEALTH : Ui.IVORY));
        Button back = addRenderableWidget(Button.builder(text("screen.best", best), b -> SetupClient.scale(best)).bounds(right(), y, HALF, 20).tooltip(Tooltip.create(text("screen.best.tip"))).build());
        back.active = now != best;
        y += ROW;
        addRenderableWidget(minecraft.options.fullscreen().createButton(minecraft.options, left(), y, HALF));
        addRenderableWidget(minecraft.options.gamma().createButton(minecraft.options, right(), y, HALF));
        y += ROW;
        addRenderableWidget(Button.builder(text("screen.preview"), b -> minecraft.setScreen(new HudLayoutScreen(this))).bounds(left(), y, WIDE, 20).tooltip(Tooltip.create(text("screen.preview.tip"))).build());
        y += ROW;
    }

    private void comfort() {
        addRenderableWidget(CycleButton.booleanBuilder(text("comfort.view.behind"), text("comfort.view.eyes")).withInitialValue(CameraClient.behind())
                .withTooltip(behind -> Tooltip.create(text("comfort.view.tip", KeyCaps.of(CameraClient.VIEW)))).create(left(), y, HALF, 20, text("comfort.view"), (b, behind) -> CameraClient.view(behind)));
        addRenderableWidget(minecraft.options.fov().createButton(minecraft.options, right(), y, HALF));
        y += ROW;
        addRenderableWidget(minecraft.options.getSoundSourceOptionInstance(SoundSource.MASTER).createButton(minecraft.options, left(), y, HALF));
        addRenderableWidget(minecraft.options.getSoundSourceOptionInstance(SoundSource.MUSIC).createButton(minecraft.options, right(), y, HALF));
        y += ROW;
        addRenderableWidget(minecraft.options.sensitivity().createButton(minecraft.options, left(), y, HALF));
        addRenderableWidget(Button.builder(text("comfort.camera"), b -> minecraft.setScreen(new CameraScreen(this))).bounds(right(), y, HALF, 20).tooltip(Tooltip.create(text("comfort.camera.tip"))).build());
        y += ROW;
    }

    private void voice() {
        words(text("voice.what"), Ui.OAT);
        addRenderableWidget(CycleButton.onOffBuilder(voiceOn).withTooltip(on -> Tooltip.create(text("voice.on.tip", cap(Voice.muteKey()), cap(Voice.menuKey())))).create(left(), y, HALF, 20, text("voice.on"), (b, on) -> {
            voiceOn = on;
            rebuildWidgets();
        }));
        Component talkKey = key(Voice.talkKey());
        CycleButton<Boolean> talk = addRenderableWidget(CycleButton.booleanBuilder(text("voice.open"), text("voice.hold", talkKey)).withInitialValue(openMic)
                .withTooltip(open -> Tooltip.create(text("voice.talk.tip", cap(Voice.talkKey())))).create(right(), y, HALF, 20, text("voice.talk"), (b, open) -> openMic = open));
        talk.active = voiceOn;
        y += ROW;
        microphone();
    }

    /** Which microphone, and a bar that moves when it hears you. */
    private void microphone() {
        List<String> names = Voice.microphones();
        String chosen = names.contains(Voice.microphone()) ? Voice.microphone() : "";
        CycleButton<String> mic = addRenderableWidget(CycleButton.<String>builder(name -> name.isEmpty() ? text("voice.mic.default") : Component.literal(Ui.fit(font, Voice.shortName(name), WIDE - 90)))
                .withValues(names).withInitialValue(chosen).withTooltip(name -> Tooltip.create(text("voice.mic.tip"))).create(left(), y, WIDE, 20, text("voice.mic"), (b, name) -> {
                    Voice.microphone(name);
                    deafen();
                    if (voiceOn) meter = Voice.listen();
                }));
        mic.active = voiceOn && names.size() > 1;
        y += ROW;
        if (!voiceOn) return;
        if (meter == null) meter = Voice.listen();
        int row = y;
        addRenderableOnly((g, mx, my, pt) -> {
            if (meter == null) return;
            if (meter.failed()) {
                Ui.fitted(g, font, text("voice.mic.failed"), left(), row, WIDE, 1, Ui.RED, false);
                return;
            }
            g.fill(left(), row + 1, left() + WIDE, row + 5, Ui.SLATE_3);
            g.fill(left(), row + 1, left() + (int) Math.round(WIDE * meter.level()), row + 5, Ui.HEALTH);
        });
        y += 10;
    }

    private void deafen() {
        if (meter != null) meter.close();
        meter = null;
    }

    /** Whatever takes this screen's place, the microphone is let go. */
    @Override
    public void removed() {
        deafen();
    }

    private static Component key(@Nullable KeyMapping key) {
        return key == null || key.isUnbound() ? text("voice.no_key") : key.getTranslatedKeyMessage();
    }

    /** The same in a tooltip, where it is drawn as a cap: a button keeps the name. */
    private static Component cap(@Nullable KeyMapping key) {
        return key == null || key.isUnbound() ? text("voice.no_key") : KeyCaps.of(key);
    }

    private static String money(double dollars) {
        return dollars == Math.rint(dollars) ? String.valueOf((long) dollars) : String.format(java.util.Locale.ROOT, "%.2f", dollars);
    }

    /** A paragraph at the page's cursor, which it moves past it. */
    private void words(Component text, int colour) {
        List<FormattedCharSequence> lines = font.split(text, WIDE);
        int from = y;
        addRenderableOnly((g, mx, my, pt) -> {
            for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), left(), from + i * LINE, colour, false);
        });
        y += lines.size() * LINE + 6;
    }

    private void say(Component what, boolean isBad) {
        status = what;
        bad = isBad;
    }

    // ---- Leaving --------------------------------------------------------------------------------

    private void finish() {
        if (pages.get(at) == Page.VOICE) VoiceClient.chosen(voiceOn, openMic);
        minecraft.options.save();
        if (first) SetupClient.done();
        leave();
    }

    private void leave() {
        minecraft.setScreen(first ? new TitleScreen(true) : parent);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return !first;
    }

    @Override
    public void onClose() {
        minecraft.options.save();
        leave();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Before the first main menu there is nothing behind it to show.
        if (minecraft.level == null) g.fill(0, 0, width, height, Ui.SLATE);
        else super.renderBackground(g, mouseX, mouseY, partialTick);
        Ui.panel(g, left() - 12, top, WIDE + 24, bottom() - top, Ui.EDGE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Page page = pages.get(at);
        Ui.star(g, left(), top + 10, 3, Ui.CLAY);
        Ui.fitted(g, font, Fonts.display(text(page.name().toLowerCase(java.util.Locale.ROOT) + ".title")), left() + 12, top + 11, WIDE - 12 - 40, 1, Ui.IVORY, false);
        Component count = Fonts.small(text("page", at + 1, pages.size()));
        g.drawString(font, count, left() + WIDE - font.width(count), top + 9, Ui.OAT_DARK, false);
        g.fill(left(), top + 24, left() + WIDE, top + 25, Ui.SLATE_3);
        // Where this page is among the others.
        int share = WIDE / pages.size();
        g.fill(left() + at * share, top + 24, left() + (at + 1) * share, top + 25, Ui.CLAY);
        if (!status.getString().isEmpty()) Ui.fitted(g, font, status, left(), bottom() - 40, WIDE, 1, bad ? Ui.RED : Ui.HEALTH, false);
    }
}
