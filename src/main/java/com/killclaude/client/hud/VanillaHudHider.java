package com.killclaude.client.hud;

import com.killclaude.combat.CombatZones;
import java.util.Set;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Hides the parts of the vanilla HUD that mean nothing in a combat zone (XP, armour, and the player list, which ours replaces; hearts, food
 * and air stay, HUD_AND_UI §1): whole layers are cancelled by id. The
 * attack-cooldown indicator has no layer of its own (it is drawn inside the crosshair and hotbar
 * layers), so for exactly those two layers the attack-indicator option is switched to OFF before
 * the layer draws and put back right after. The option is never left changed across a frame.
 */
final class VanillaHudHider {
    private VanillaHudHider() {}

    private static final Set<ResourceLocation> HIDDEN = Set.of(
            VanillaGuiLayers.ARMOR_LEVEL,
            VanillaGuiLayers.EXPERIENCE_BAR,
            VanillaGuiLayers.EXPERIENCE_LEVEL,
            VanillaGuiLayers.TAB_LIST);

    /** Non-null only between a Pre and its Post for the crosshair/hotbar layer. */
    private static AttackIndicatorStatus savedIndicator;

    private static boolean carriesAttackIndicator(ResourceLocation name) {
        return name.equals(VanillaGuiLayers.CROSSHAIR) || name.equals(VanillaGuiLayers.HOTBAR);
    }

    static void onLayerPre(RenderGuiLayerEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!CombatZones.isCombatZone(mc.player)) return;
        ResourceLocation name = event.getName();
        if (HIDDEN.contains(name)) {
            event.setCanceled(true);
        } else if (carriesAttackIndicator(name)) {
            restoreIndicator();
            OptionInstance<AttackIndicatorStatus> option = mc.options.attackIndicator();
            if (option.get() != AttackIndicatorStatus.OFF) {
                savedIndicator = option.get();
                option.set(AttackIndicatorStatus.OFF);
            }
        }
    }

    static void onLayerPost(RenderGuiLayerEvent.Post event) {
        if (savedIndicator != null && carriesAttackIndicator(event.getName())) restoreIndicator();
    }

    /** Failsafe in case another listener cancelled the layer after us (then no Post fires). */
    static void onGuiPost(RenderGuiEvent.Post event) {
        restoreIndicator();
    }

    static void restoreIndicator() {
        if (savedIndicator != null) {
            Minecraft.getInstance().options.attackIndicator().set(savedIndicator);
            savedIndicator = null;
        }
    }
}
