package com.killclaude.combat.spell.client.style;

import com.killclaude.KcIds;
import com.killclaude.combat.spell.SpellItem;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.StaffItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * How a wand, a staff and a tome are held (docs/MAGIC.md §6): the body's stance for others and from behind, the staff laid
 * across your own view, and the tome floating ({@link TomeBook}). All of it goes by {@code Spell.style()}, so a new spell has it.
 * A cast is still Minecraft's swing of the arm; while somebody swings, the stance lets go of the arms so that it shows.
 */
public final class MagicStyles {
    private MagicStyles() {}

    /** Under the states (a ride) and the moves, over the steps. */
    private static final int STANCE_LAYER = 600, BOOK_LAYER = 610;
    /** Ticks after a swing before the arms go back to the stance: longer than between two casts, so it does not flutter. */
    private static final int AFTER_SWING = 16;

    public static void init(IEventBus modBus) {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(KcIds.id("magic_stance"), STANCE_LAYER, Stance::new);
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(KcIds.id("magic_book_hidden"), BOOK_LAYER, BookHand::new);
        modBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            for (PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new TomeBook.Layer(renderer));
            }
        });
        modBus.addListener(MagicStyles::staffHands);
        NeoForge.EVENT_BUS.addListener(TomeBook::onHand);
        NeoForge.EVENT_BUS.addListener(TomeBook::tick);
    }

    /** The style of what is in the main hand, or "" for no magic weapon. */
    static String style(AbstractClientPlayer player) {
        return player.getMainHandItem().getItem() instanceof SpellItem item ? item.spell().style() : "";
    }

    /** One animation for as long as something is so, faded in and out. */
    private abstract static class Lasts extends PlayerAnimationController {
        private String playing = "";

        Lasts(AbstractClientPlayer player) {
            super(player, (controller, data, setter) -> PlayState.STOP);
        }

        abstract String now();

        @Override
        public void tick(com.zigythebird.playeranimcore.animation.AnimationData data) {
            String now = now();
            if (!now.equals(playing)) {
                playing = now;
                Animation animation = PlayerAnimResources.getAnimation(KcIds.id(now.isEmpty() ? "rest" : now));
                // "rest" moves nothing: only while something plays does the library fade into it.
                if (animation != null && (!now.isEmpty() || isActive())) {
                    replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, EasingType.EASE_IN_OUT_SINE), animation, true);
                }
            }
            super.tick(data);
        }
    }

    /** The arms of somebody who stands or walks with a magic weapon and is not casting. */
    private static final class Stance extends Lasts {
        private int swung;

        Stance(AbstractClientPlayer player) {
            super(player);
        }

        @Override
        String now() {
            AbstractClientPlayer player = (AbstractClientPlayer) this.player;
            if (player.swinging) swung = AFTER_SWING;
            else if (swung > 0) swung--;
            if (swung > 0 || player.getVehicle() != null || player.isUsingItem() || player.isSwimming() || player.isFallFlying() || player.isSleeping()) return "";
            String style = style(player);
            return style.isEmpty() ? "" : "magic_" + style + "_idle";
        }
    }

    /** A tome is never drawn in the hand, casting or not. */
    private static final class BookHand extends Lasts {
        BookHand(AbstractClientPlayer player) {
            super(player);
        }

        @Override
        String now() {
            return style((AbstractClientPlayer) player).equals("tome") ? "magic_tome_hidden" : "";
        }
    }

    /** Your own staff, laid across the view with its head up and away from the hand, instead of upright like a wand. */
    private static void staffHands(RegisterClientExtensionsEvent event) {
        Item[] staffs = SpellModule.spells().stream().map(SpellModule::item).filter(item -> item instanceof StaffItem).toArray(Item[]::new);
        event.registerItem(new IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                                   float partialTick, float equip, float swing) {
                float side = arm == HumanoidArm.RIGHT ? 1 : -1;
                float early = Mth.sin(swing * swing * Mth.PI), late = Mth.sin(Mth.sqrt(swing) * Mth.PI);
                pose.translate(side * -0.4f * late, 0.2f * Mth.sin(Mth.sqrt(swing) * Mth.PI * 2), -0.2f * Mth.sin(swing * Mth.PI));
                pose.translate(side * 0.42f, -0.5f - equip * 0.6f, -0.78f);
                // The swing, both hands' worth: down and across.
                pose.mulPose(Axis.YP.rotationDegrees(side * early * -20));
                pose.mulPose(Axis.ZP.rotationDegrees(side * late * -25));
                pose.mulPose(Axis.XP.rotationDegrees(late * -70));
                pose.mulPose(Axis.XP.rotationDegrees(-16));
                pose.mulPose(Axis.ZP.rotationDegrees(side * 34));
                return true;
            }
        }, staffs);
    }
}
