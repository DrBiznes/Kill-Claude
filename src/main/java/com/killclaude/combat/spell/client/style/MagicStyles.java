package com.killclaude.combat.spell.client.style;

import com.killclaude.KcIds;
import com.killclaude.combat.spell.SpellItem;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.StaffItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.animation.layered.modifier.MirrorIfLeftHandModifier;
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
 * How a wand, a staff and a tome are held (docs/MAGIC.md §6): the body's stance for others and from behind, your own hands,
 * and the tome floating ({@link TomeBook}). All of it goes by {@code Spell.style()}, so a new spell has it. The casts
 * themselves are motions the server names, over the stance.
 */
public final class MagicStyles {
    private MagicStyles() {}

    /** Under the states (a ride) and the moves, over the steps. */
    private static final int STANCE_LAYER = 600;
    /** Ticks after a swing before the arms go back to the stance: longer than between two casts, so it does not flutter. */
    private static final int AFTER_SWING = 16;

    public static void init(IEventBus modBus) {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(KcIds.id("magic_stance"), STANCE_LAYER, Stance::new);
        CastClock.init();
        modBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            for (PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new TomeBook.Layer(renderer));
            }
        });
        modBus.addListener(MagicStyles::hands);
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
            addModifierLast(new MirrorIfLeftHandModifier());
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

    /**
     * Your own wand or staff: where the hand holds it, a staff laid across the view with its head up and away from the hand, and
     * the cast on top ({@link FirstPerson}). The turns are about the hand.
     */
    private static void hands(RegisterClientExtensionsEvent event) {
        Item[] items = SpellModule.spells().stream().map(SpellModule::item).filter(item -> !item.spell().style().equals("tome")).toArray(Item[]::new);
        event.registerItem(new IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                                   float partialTick, float equip, float swing) {
                float side = arm == HumanoidArm.RIGHT ? 1 : -1;
                boolean staff = stack.getItem() instanceof StaffItem;
                pose.translate(side * (staff ? 0.66f : 0.56f), (staff ? -0.5f : -0.52f) - equip * 0.6f, staff ? -0.9f : -0.72f);
                if (arm == player.getMainArm()) FirstPerson.apply(pose, player, staff ? "staff" : "wand", side, partialTick);
                // Where nothing may be cast, a click still swings it.
                float late = Mth.sin(Mth.sqrt(swing) * Mth.PI);
                pose.mulPose(Axis.XP.rotationDegrees(late * -50));
                if (staff) {
                    pose.mulPose(Axis.XP.rotationDegrees(-16));
                    pose.mulPose(Axis.ZP.rotationDegrees(side * 22));
                }
                return true;
            }
        }, items);
    }
}
