package com.killclaude.items.trade.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemText;
import com.killclaude.items.Passive;
import com.killclaude.items.trade.TradeInEntity;
import com.killclaude.items.trade.TradeInModule;
import com.killclaude.rooms.shrine.ShrineBlock;
import com.killclaude.rooms.shrine.client.ShrineRenderer;
import com.killclaude.rooms.text.client.FloatingBox;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The machine's model, what it makes, turning under the stamp, and close by its card: name, what it does, and what it costs. */
public final class TradeInRenderer extends ShrineRenderer<TradeInEntity> {
    private static final double CARD_FROM = 8, CARD_GONE = 11;
    /** The middle of the bed, in blocks: up, and out to the front. And the card, over the machine. */
    private static final double UP = 1.18, OUT = 0.125, CARD_UP = 2.65;
    private static final float SMALLER = 0.7f;
    private static final int LINE = 10, PAD = 5, WIDE = 200;

    private final Font font;

    private TradeInRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        font = context.getFont();
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(TradeInModule.ENTITY.get(), TradeInRenderer::new));
    }

    @Override
    public void render(TradeInEntity machine, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super.render(machine, partial, pose, buffers, light, overlay);
        Passive shown = machine.shown();
        if (shown == null || machine.getLevel() == null) return;
        Item item = ItemModule.item(shown);
        float time = machine.getLevel().getGameTime() % 24000 + partial;
        pose.pushPose();
        Direction front = ShrineBlock.facing(machine.getBlockState());
        pose.translate(0.5 + front.getStepX() * OUT, UP + Mth.sin(time / 14) * 0.03, 0.5 + front.getStepZ() * OUT);
        pose.mulPose(Axis.YP.rotationDegrees(time * 2.5f));
        pose.scale(0.7f, 0.7f, 0.7f);
        Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(item), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, overlay, pose, buffers, machine.getLevel(), 0);
        pose.popPose();

        double far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(Vec3.atLowerCornerWithOffset(machine.getBlockPos(), 0.5, 1.4, 0.5));
        float alpha = FloatingBox.alpha(far, CARD_FROM, CARD_GONE);
        if (alpha > 0) card(shown, item, pose, buffers, far, alpha);
    }

    private void card(Passive shown, Item item, PoseStack pose, MultiBufferSource buffers, double far, float alpha) {
        List<Component> lines = new ArrayList<>();
        lines.add(Fonts.display(item.getDescription()));
        // Cut into lines with their styles kept, or the keycaps would be lost.
        for (FormattedText line : font.getSplitter().splitLines(ItemText.line(item.getDescriptionId() + ".desc"), WIDE, Style.EMPTY)) {
            MutableComponent whole = Component.empty();
            line.visit((style, part) -> {
                whole.append(Component.literal(part).withStyle(style));
                return Optional.empty();
            }, Style.EMPTY);
            lines.add(whole);
        }
        lines.add(Component.translatable("killclaude.trade_in.costs", shown.tier.label()));
        int wide = lines.stream().mapToInt(font::width).max().orElse(0), high = lines.size() * LINE - 1 + PAD * 2;
        pose.pushPose();
        pose.translate(0.5, CARD_UP, 0.5);
        // You stand right in front of it, where a full-size card runs off the screen.
        pose.scale(SMALLER, SMALLER, SMALLER);
        FloatingBox.draw(pose, buffers, far, wide / 2 + PAD, -high, high, alpha, at -> {
            for (int i = 0; i < lines.size(); i++) {
                int ink = i == 0 ? 0xFF000000 | shown.tier.color : i == lines.size() - 1 ? Ui.OAT_DARK : Ui.IVORY;
                FloatingBox.write(font, lines.get(i), -font.width(lines.get(i)) / 2f, PAD + i * LINE, FloatingBox.fade(ink, alpha), at, buffers);
            }
        });
        pose.popPose();
    }
}
