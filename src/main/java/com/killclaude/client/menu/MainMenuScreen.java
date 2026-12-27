package com.killclaude.client.menu;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.world.Home;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CommonButtons;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.gui.ModListScreen;

/**
 * The main menu (docs/HUD_AND_UI.md §6). It has two looks, like the hub: until this save has beaten the
 * game it is a botched sign for ClaudeCraft, and afterwards a clean one for Kill Claude.
 */
public final class MainMenuScreen extends TitleScreen {
    private static final ResourceLocation LOGO_BEFORE = KcIds.id("textures/gui/title/logo_before.png");
    private static final ResourceLocation LOGO_AFTER = KcIds.id("textures/gui/title/logo_after.png");
    /** Pixels in the logo files; drawn at half size. */
    private static final int LOGO_W = 512, LOGO_H = 128;
    private static final int LEFT = 24, BUTTON_W = 150, ROW = 23;
    /** The camera drifts this far to each side of the tower, so it never leaves the picture. */
    private static final float DRIFT_DEGREES = 10;
    private static final double DRIFT_MS = 90_000;
    /** The tower stands right of the buttons. */
    private static final float YAW = 24, PITCH = -9;

    private final long opened = Util.getMillis();

    public MainMenuScreen() {
        Menus.refresh();
    }

    private boolean saved;
    private Component line = Component.empty();
    private int logoY, lineY;

    @Override
    protected void init() {
        // No super: that is Minecraft's own menu.
        saved = Menus.saved();
        line = pickLine();
        boolean small = height < 250;
        logoY = small ? -4 : height / 10;
        lineY = logoY + 54;
        int y = Math.min(lineY + 16, height - 22 - 6 * ROW - 14);

        Button play = addRenderableWidget(button("play", y, b -> Menus.play(Home.Door.SOLO)));
        if (Menus.runLeft()) {
            Button goOn = addRenderableWidget(button("continue", y, b -> Menus.play(Home.Door.CONTINUE)));
            goOn.setTooltip(Tooltip.create(Component.translatable("killclaude.menu.continue.tip")));
            halves(goOn, play);
        }
        Button host = addRenderableWidget(button("multiplayer", y += ROW, b -> Menus.play(Home.Door.LOBBY)));
        Button join = addRenderableWidget(button("join", y += ROW, b -> minecraft.setScreen(new JoinFriendScreen(this))));
        if (!minecraft.allowsMultiplayer()) {
            host.active = join.active = false;
            Tooltip why = Tooltip.create(Component.translatable("title.multiplayer.disabled"));
            host.setTooltip(why);
            join.setTooltip(why);
        } else {
            host.setTooltip(Tooltip.create(Component.translatable("killclaude.menu.multiplayer.tip")));
            join.setTooltip(Tooltip.create(Component.translatable("killclaude.menu.join.tip")));
        }
        addRenderableWidget(button("playground", y += ROW, b -> Menus.openPlayground()))
                .setTooltip(Tooltip.create(Component.translatable("killclaude.menu.playground.tip")));
        Button settings = addRenderableWidget(button("settings", y += ROW, b -> minecraft.setScreen(new OptionsScreen(this, minecraft.options))));
        Button quit = addRenderableWidget(button("quit", y, b -> minecraft.stop()));
        halves(settings, quit);

        y += ROW;
        SpriteIconButton language = addRenderableWidget(CommonButtons.language(20,
                b -> minecraft.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager())), true));
        language.setPosition(LEFT, y);
        SpriteIconButton accessibility = addRenderableWidget(CommonButtons.accessibility(20,
                b -> minecraft.setScreen(new AccessibilityOptionsScreen(this, minecraft.options)), true));
        accessibility.setPosition(LEFT + 23, y);
        addRenderableWidget(Button.builder(Component.translatable("fml.menu.mods"), b -> minecraft.setScreen(new ModListScreen(this)))
                .bounds(LEFT + 46, y, 50, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("killclaude.menu.credits"), b -> minecraft.setScreen(new CreditsAndAttributionScreen(this)))
                .bounds(LEFT + 99, y, BUTTON_W - 99, 20).build());

        if (!FMLEnvironment.production) {
            addRenderableWidget(Button.builder(Component.translatable("killclaude.menu.dev_worlds"), b -> minecraft.setScreen(new SelectWorldScreen(this)))
                    .bounds(width - 84, 4, 80, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("killclaude.menu.dev_flip"), b -> {
                Menus.flip();
                rebuildWidgets();
            }).bounds(width - 84, 27, 80, 20).build());
        }
    }

    /** Two buttons in one row. */
    private static void halves(Button left, Button right) {
        left.setWidth(BUTTON_W / 2 - 2);
        right.setWidth(BUTTON_W / 2 - 1);
        right.setX(LEFT + BUTTON_W / 2 + 1);
    }

    private Button button(String id, int y, Button.OnPress press) {
        return Button.builder(Component.translatable("killclaude.menu." + id), press).bounds(LEFT, y, BUTTON_W, 20).build();
    }

    /** A new line from the host each time the menu opens, kept when the window is resized. */
    private Component pickLine() {
        String key = "killclaude.menu.line." + (saved ? "after." : "before.");
        List<Component> lines = new ArrayList<>();
        for (int i = 1; I18n.exists(key + i); i++) lines.add(Component.translatable(key + i));
        return lines.isEmpty() ? Component.empty() : lines.get((int) Math.floorMod(opened, (long) lines.size()));
    }

    @Override
    public void tick() {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        double drift = Math.sin((now - opened) / DRIFT_MS * Math.PI * 2) * minecraft.options.panoramaSpeed().get();
        CUBE_MAP.render(minecraft, PITCH, YAW + (float) drift * DRIFT_DEGREES, 1);
        RenderSystem.disableDepthTest();
        if (!saved) g.fill(0, 0, width, height, 0x4A2A1448);
        // Dark behind the buttons, clear over the tower.
        for (int x = 0; x < 240; x += 4) g.fill(x, 0, x + 4, height, (int) (0xB0 * (1 - x / 240.0)) << 24 | 0x0B0A12);

        g.fillGradient(0, height - 60, width, height, 0x000B0A12, 0xC00B0A12);

        renderables.forEach(r -> r.render(g, mouseX, mouseY, partialTick));

        RenderSystem.enableBlend();
        g.blit(saved ? LOGO_AFTER : LOGO_BEFORE, LEFT - 4, logoY, LOGO_W / 2, LOGO_H / 2, 0, 0, LOGO_W, LOGO_H, LOGO_W, LOGO_H);
        g.drawString(font, line, LEFT, lineY, saved ? 0xFFE3B8 : 0xD9D4E8);

        String version = "Kill Claude " + ModList.get().getModContainerById(KillClaude.MODID).map(m -> m.getModInfo().getVersion().toString()).orElse("");
        g.drawString(font, version, LEFT, height - 14, 0xFFD0CCDA);
        List<FormattedCharSequence> legal = font.split(Component.translatable("killclaude.menu.legal"), Math.max(120, width - LEFT - BUTTON_W - 60));
        for (int i = 0; i < legal.size(); i++) {
            FormattedCharSequence text = legal.get(i);
            g.drawString(font, text, width - 6 - font.width(text), height - 14 - (legal.size() - 1 - i) * 10, 0xFFD0CCDA);
        }
    }
}
