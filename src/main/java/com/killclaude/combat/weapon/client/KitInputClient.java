package com.killclaude.combat.weapon.client;

import com.killclaude.client.ClientCombatState;
import com.killclaude.combat.ActionSlot;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.arsenal.client.MeleeHandClient;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.combat.weapon.KitRegistry.Weapon;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.combat.weapon.KitTuning;
import com.killclaude.items.tool.HookMotion;
import com.killclaude.net.ActionInputPayload;
import com.killclaude.net.CooldownPayload;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Captures the held weapon's LMB/RMB and sends press/release edges to the server. Also keeps the
 * HUD mirror the kit owns in {@link ClientCombatState}: the blade combo step.
 */
final class KitInputClient {
    private KitInputClient() {}

    private static final int SLOTS = ActionSlot.values().length;
    /** What the server currently believes is held, per slot. */
    private static final boolean[] sent = new boolean[SLOTS];

    private static Weapon weapon = Weapon.NONE;
    /** RMB was already down when the weapon was drawn; it must be released before it counts. */
    private static boolean secondaryStale;
    /** The held weapon changed last tick; the releases for the old one go out this tick. */
    private static boolean switchPending;
    private static int comboTicksLeft;

    static void reset() {
        Arrays.fill(sent, false);
        weapon = Weapon.NONE;
        secondaryStale = false;
        switchPending = false;
        comboTicksLeft = 0;
    }

    private static boolean inZone(LocalPlayer player) {
        return player != null && player.isAlive() && !player.isSpectator() && CombatZones.isCombatZone(player);
    }

    /** True while LMB/RMB belong to the kit instead of vanilla. */
    private static boolean weaponActive(LocalPlayer player) {
        return inZone(player) && KitRegistry.heldWeapon(player) != Weapon.NONE;
    }

    /** Vanilla attack, block breaking and item use are swallowed while a weapon is active. */
    static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if ((event.isAttack() || event.isUseItem()) && weaponActive(Minecraft.getInstance().player)) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    static void postTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            reset();
            return;
        }
        boolean zone = inZone(player);
        boolean free = mc.screen == null;
        Weapon held = zone ? KitRegistry.heldWeapon(player) : Weapon.NONE;

        boolean useDown = mc.options.keyUse.isDown();
        if (held != weapon) {
            // Say nothing this tick. A hotbar key changes the slot after this tick's carried-item packet
            // has gone, so a release sent now would reach the server while it still sees the old weapon.
            // Next tick the slot packet goes first.
            weapon = held;
            switchPending = true;
            secondaryStale = useDown;
            ClientCombatState.comboStep = 0;
            comboTicksLeft = 0;
        } else {
            if (switchPending) {
                // Release what was held under the old weapon; a still-held LMB re-presses just below.
                switchPending = false;
                send(ActionSlot.PRIMARY, false);
                send(ActionSlot.SECONDARY, false);
            }
            if (!useDown) secondaryStale = false;
            boolean armed = held != Weapon.NONE && free;
            send(ActionSlot.PRIMARY, armed && mc.options.keyAttack.isDown());
            send(ActionSlot.SECONDARY, armed && useDown && !secondaryStale);
        }

        tickCombo();
    }

    private static void send(ActionSlot slot, boolean pressed) {
        int i = slot.ordinal();
        if (sent[i] == pressed) return;
        sent[i] = pressed;
        PacketDistributor.sendToServer(new ActionInputPayload(slot, pressed));
    }

    private static void tickCombo() {
        if (comboTicksLeft > 0 && --comboTicksLeft == 0) ClientCombatState.comboStep = 0;
    }

    /**
     * The server sends one fresh PRIMARY cooldown per blade swing and one fresh SECONDARY cooldown per
     * rising slash, so both are counted from here rather than guessed from key presses.
     */
    static void onCooldown(CooldownPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || payload.totalTicks() <= 0 || payload.remainingTicks() != payload.totalTicks()) return;
        if (KitRegistry.heldWeapon(player) != Weapon.BLADE) return;

        if (payload.slot() == ActionSlot.PRIMARY) {
            int step = ClientCombatState.comboStep % 3 + 1;
            ClientCombatState.comboStep = step;
            MeleeHandClient.start(step == 1 ? MeleeHandClient.Swing.DOWN : step == 2 ? MeleeHandClient.Swing.BACK : MeleeHandClient.Swing.SPIN);
            // +1: this tick's countdown has not run yet when the payload arrives mid-tick.
            comboTicksLeft = KitTuning.comboResetTicks(payload.totalTicks()) + 1;
            if (step == 3) {
                Vec3 wish = HookMotion.wish(player.getYRot(), player.input.leftImpulse, player.input.forwardImpulse);
                player.setDeltaMovement(player.getDeltaMovement().add(KitTargeting.cleaveStep(wish)));
            }
        } else if (payload.slot() == ActionSlot.SECONDARY) {
            MeleeHandClient.start(MeleeHandClient.Swing.RISE);
            AirJumpClient.refill();
        }
    }
}
