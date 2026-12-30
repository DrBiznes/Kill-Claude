package com.killclaude.combat.loot.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.combat.loot.ShrinePayload;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.loot.ShrinePlate;
import com.killclaude.combat.loot.WeaponLootModule;
import com.killclaude.combat.loot.WeaponShrine;
import com.killclaude.combat.loot.WeaponVersions;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import com.killclaude.items.client.ItemHud;
import com.killclaude.rooms.shrine.client.ShrineRenderer;
import com.killclaude.rooms.text.client.FloatingBox;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** A small card over each machine of the weapon shrine: what it would do with the weapon in your hand, and for how much. */
public final class ShrineCards extends ShrineRenderer<ShrinePlate.Card> {
    /** From as far off as a chest shows its price, so that nobody has to walk up and try. */
    private static final double FROM = 10, GONE = 13;
    private static final float SMALLER = 0.8f;
    /** Over the machine, in blocks, and out to its side, so that the box and what it shows stay in view. */
    private static final double UP = 2.65, ASIDE = 0.25;
    private static final int LINE = 10, PAD = 5, WIDE = 112, SHORT = 0xFFFF7A6B, GOLD = 0xFFFFD98A;

    private final Font font;

    private ShrineCards(BlockEntityRendererProvider.Context context) {
        super(context);
        font = context.getFont();
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(WeaponLootModule.plateCard(), ShrineCards::new));
    }

    private record Line(Component text, int ink) {}

    @Override
    public void render(ShrinePlate.Card card, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super.render(card, partial, pose, buffers, light, overlay);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(card.getBlockState().getBlock() instanceof ShrinePlate plate)) return;
        double far = mc.gameRenderer.getMainCamera().getPosition().distanceTo(Vec3.atLowerCornerWithOffset(card.getBlockPos(), 0.5, 1.4, 0.5));
        float alpha = FloatingBox.alpha(far, FROM, GONE);
        if (alpha <= 0) return;
        List<Line> lines = lines(plate.update, mc.player.getMainHandItem());
        int wide = lines.stream().mapToInt(line -> font.width(line.text)).max().orElse(0), high = lines.size() * LINE - 1 + PAD * 2;
        pose.pushPose();
        BlockPos plateAt = card.getBlockPos(), box = ShrinePlate.box(mc.level, plateAt);
        double outX = box == null ? 0 : Integer.signum(plateAt.getX() - box.getX()), outZ = box == null ? 0 : Integer.signum(plateAt.getZ() - box.getZ());
        pose.translate(0.5 + outX * ASIDE, UP, 0.5 + outZ * ASIDE);
        pose.scale(SMALLER, SMALLER, SMALLER);
        FloatingBox.draw(pose, buffers, far, wide / 2 + PAD, -high, high, alpha, at -> {
            for (int i = 0; i < lines.size(); i++) {
                Line line = lines.get(i);
                FloatingBox.write(font, line.text, -font.width(line.text) / 2f, PAD + i * LINE, FloatingBox.fade(line.ink, alpha), at, buffers);
            }
        });
        pose.popPose();
    }

    private List<Line> lines(boolean update, ItemStack held) {
        ShrinePayload shrine = ShrinePayload.latest;
        List<Line> out = new ArrayList<>();
        out.add(new Line(Fonts.display(Component.translatable(update ? "killclaude.shrine.card.update" : "killclaude.shrine.card.gamble")), Ui.IVORY));
        String no = update ? WeaponShrine.noUpdate(held, shrine.layer()) : WeaponShrine.noGamble(held);
        int gamble = WeaponShrine.gamblePrice(shrine.layer(), shrine.gambles(), shrine.step());
        if (no != null) {
            wrap(out, Component.translatable(no), Ui.OAT_DARK);
            // What it would cost is there to read before they fetch a weapon for it. Nothing is newer than the newest.
            if (!update) wrap(out, Component.translatable("killclaude.shrine.card.costs", gamble), GOLD);
            else if (!WeaponLoot.isWeapon(held)) wrap(out, Component.translatable("killclaude.shrine.card.each", WeaponShrine.updatePrice(shrine.layer(), WeaponVersions.ofLayer(shrine.layer()) - 1)), GOLD);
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
            price = gamble;
        }
        boolean poor = ItemHud.tokens() < price;
        wrap(out, Component.translatable("killclaude.shrine.card.costs", price), poor ? SHORT : GOLD);
        if (poor) wrap(out, Component.translatable("killclaude.shrine.card.have", ItemHud.tokens()), SHORT);
        // So that the jump after the last cheap one is no surprise.
        if (!update) wrap(out, Component.translatable("killclaude.shrine.card.next", WeaponShrine.gamblePrice(shrine.layer(), shrine.gambles() + 1, shrine.step())), Ui.OAT_DARK);
        return out;
    }

    private void wrap(List<Line> out, Component text, int ink) {
        font.getSplitter().splitLines(text, WIDE, Style.EMPTY).forEach(line -> out.add(new Line(Component.literal(line.getString()), ink)));
    }
}
