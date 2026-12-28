package com.killclaude.combat.loot.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.combat.loot.ShrinePayload;
import com.killclaude.combat.loot.ShrinePlate;
import com.killclaude.combat.loot.WeaponLootModule;
import com.killclaude.combat.loot.WeaponShrine;
import com.killclaude.combat.loot.WeaponVersions;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import com.killclaude.items.client.ItemHud;
import com.killclaude.rooms.text.client.FloatingBox;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** A small card over each plate of the weapon shrine: what it would do with the weapon in your hand, and for how much. */
public final class ShrineCards implements BlockEntityRenderer<ShrinePlate.Card> {
    private static final double FROM = 6, GONE = 8;
    /** Small enough that the two cards, two blocks apart, never touch. */
    private static final float SMALLER = 0.55f;
    private static final double ASIDE = 0.5;
    private static final int LINE = 10, PAD = 5, WIDE = 104, SHORT = 0xFFFF7A6B;

    private final Font font;

    private ShrineCards(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(WeaponLootModule.plateCard(), ShrineCards::new));
    }

    private record Line(String text, int ink) {}

    @Override
    public void render(ShrinePlate.Card card, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(card.getBlockState().getBlock() instanceof ShrinePlate plate)) return;
        double far = mc.gameRenderer.getMainCamera().getPosition().distanceTo(Vec3.atLowerCornerWithOffset(card.getBlockPos(), 0.5, 1.4, 0.5));
        float alpha = FloatingBox.alpha(far, FROM, GONE);
        if (alpha <= 0) return;
        List<Line> lines = lines(plate.update, mc.player.getMainHandItem());
        int wide = lines.stream().mapToInt(line -> font.width(line.text)).max().orElse(0), high = lines.size() * LINE - 1 + PAD * 2;
        pose.pushPose();
        // Off to the side the plate is on, so that the box and what it shows stay in view.
        BlockPos plateAt = card.getBlockPos(), box = ShrinePlate.box(mc.level, plateAt);
        double outX = box == null ? 0 : plateAt.getX() - box.getX(), outZ = box == null ? 0 : plateAt.getZ() - box.getZ();
        pose.translate(0.5 + outX * ASIDE, 1.1, 0.5 + outZ * ASIDE);
        pose.scale(SMALLER, SMALLER, SMALLER);
        FloatingBox.draw(pose, buffers, far, wide / 2 + PAD, -high, high, alpha, at -> {
            for (int i = 0; i < lines.size(); i++) {
                Line line = lines.get(i);
                FloatingBox.write(font, Component.literal(line.text), -font.width(line.text) / 2f, PAD + i * LINE, FloatingBox.fade(line.ink, alpha), at, buffers);
            }
        });
        pose.popPose();
    }

    private List<Line> lines(boolean update, ItemStack held) {
        ShrinePayload shrine = ShrinePayload.latest;
        List<Line> out = new ArrayList<>();
        out.add(new Line(Component.translatable(update ? "killclaude.shrine.card.update" : "killclaude.shrine.card.gamble").getString(), Ui.IVORY));
        String no = update ? WeaponShrine.noUpdate(held, shrine.layer()) : WeaponShrine.noGamble(held);
        if (no != null) {
            wrap(out, Component.translatable(no), Ui.OAT_DARK);
            return out;
        }
        Tier tier = ItemTiers.of(held);
        int color = 0xFF000000 | (tier == null ? Tier.COMMON : tier).color, price;
        if (update) {
            wrap(out, WeaponVersions.plainName(held), color);
            wrap(out, Component.translatable("killclaude.shrine.card.versions", WeaponVersions.of(held), WeaponVersions.ofLayer(shrine.layer())), Ui.IVORY);
            price = WeaponShrine.updatePrice(shrine.layer(), WeaponVersions.of(held));
        } else {
            wrap(out, Component.translatable("killclaude.shrine.card.another", (tier == null ? Tier.COMMON : tier).label()), color);
            price = WeaponShrine.gamblePrice(shrine.layer(), shrine.gambles());
        }
        wrap(out, Component.translatable("killclaude.shrine.card.price", price), ItemHud.tokens() < price ? SHORT : Ui.OAT_DARK);
        return out;
    }

    private void wrap(List<Line> out, Component text, int ink) {
        font.getSplitter().splitLines(text, WIDE, Style.EMPTY).forEach(line -> out.add(new Line(line.getString(), ink)));
    }

    @Override
    public AABB getRenderBoundingBox(ShrinePlate.Card card) {
        return new AABB(card.getBlockPos()).inflate(2, 2, 2);
    }
}
