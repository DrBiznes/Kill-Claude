package com.killclaude.world.hub.study.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.net.StudyAnswerPayload;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/** Claude at the gate, before the first run: do you want to see my study? Closing it is no answer, and he asks again another day. */
final class StudyOfferScreen extends Screen {
    private static final int WIDE = 270, FACE = 40, PAD = 12;
    private static final ResourceLocation SKIN = KcIds.id("textures/entity/claude/host.png");

    private List<FormattedCharSequence> lines = List.of();
    private int top, tall;

    StudyOfferScreen() {
        super(Component.translatable("killclaude.study.offer.title"));
    }

    @Override
    protected void init() {
        lines = font.split(Fonts.voice(Component.translatable("killclaude.study.offer.text")), WIDE - FACE - 3 * PAD);
        tall = PAD * 2 + 14 + Math.max(FACE, lines.size() * 11) + 32;
        top = (height - tall) / 2;
        int x = (width - WIDE) / 2 + PAD, w = (WIDE - 2 * PAD - 6) / 2, y = top + tall - PAD - 20;
        setInitialFocus(addRenderableWidget(Button.builder(Component.translatable("killclaude.study.offer.go"), b -> answer(true)).bounds(x, y, w, 20).build()));
        addRenderableWidget(Button.builder(Component.translatable("killclaude.study.offer.no"), b -> answer(false)).bounds(x + w + 6, y, w, 20)
                .tooltip(Tooltip.create(Component.translatable("killclaude.study.offer.no.tip"))).build());
    }

    private void answer(boolean go) {
        PacketDistributor.sendToServer(new StudyAnswerPayload(go));
        onClose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int x = (width - WIDE) / 2;
        Ui.panel(g, x, top, WIDE, tall, Ui.EDGE);
        // His face, with the hat layer over it.
        g.blit(SKIN, x + PAD, top + PAD + 2, FACE, FACE, 8, 8, 8, 8, 64, 64);
        g.blit(SKIN, x + PAD, top + PAD + 2, FACE, FACE, 40, 8, 8, 8, 64, 64);
        int tx = x + PAD * 2 + FACE;
        g.drawString(font, Fonts.display(title), tx, top + PAD, Ui.CLAY_LIGHT);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), tx, top + PAD + 14 + i * 11, Ui.IVORY);
    }

    /** The server has to hear the answer. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
