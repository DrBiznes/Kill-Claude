package com.killclaude.combat.kit.client;

import com.killclaude.client.ClientCombatState;
import com.killclaude.combat.ActionSlot;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.kit.KitFx;
import com.killclaude.combat.kit.KitRegistry;
import com.killclaude.combat.kit.KitRegistry.Weapon;
import com.killclaude.combat.kit.KitTargeting;
import com.killclaude.combat.kit.KitTuning;
import com.killclaude.net.ActionInputPayload;
import com.killclaude.net.CooldownPayload;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Captures weapon and ability inputs and sends press/release edges to the server. Also keeps the
 * HUD mirrors the kit owns in {@link ClientCombatState}: charge progress and the blade combo step.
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
    private static int chargeTicks;
    private static int comboTicksLeft;

    static void reset() {
        Arrays.fill(sent, false);
        weapon = Weapon.NONE;
        secondaryStale = false;
        switchPending = false;
        chargeTicks = 0;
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

    static void preTick() {
        Minecraft mc = Minecraft.getInstance();
        if (weaponActive(mc.player)) {
            // F is also swap-offhand by default; a weapon must not end up in the off hand mid-fight.
            while (mc.options.keySwapOffhand.consumeClick()) { }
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
        boolean secondaryWasSent = sent[ActionSlot.SECONDARY.ordinal()];
        if (held != weapon) {
            // Say nothing this tick. A hotbar key changes the slot after this tick's carried-item packet
            // has gone, so a release sent now would reach the server while it still sees the old weapon
            // (and a Repeater charge would fire). Next tick the slot packet goes first.
            weapon = held;
            switchPending = true;
            secondaryStale = useDown;
            chargeTicks = 0;
            ClientCombatState.comboStep = 0;
            comboTicksLeft = 0;
        } else {
            if (switchPending) {
                // Release what was held under the old weapon; a still-held LMB re-presses just below.
                switchPending = false;
                send(ActionSlot.PRIMARY, false);
                send(ActionSlot.SECONDARY, false);
                secondaryWasSent = false;
            }
            if (!useDown) secondaryStale = false;
            boolean armed = held != Weapon.NONE && free;
            send(ActionSlot.PRIMARY, armed && mc.options.keyAttack.isDown());
            send(ActionSlot.SECONDARY, armed && useDown && !secondaryStale);
        }

        send(ActionSlot.ABILITY, zone && free && KitClient.ABILITY.isDown());
        send(ActionSlot.TOOL, zone && free && KitClient.TOOL.isDown());
        send(ActionSlot.MOVEMENT, zone && free && KitClient.MOVEMENT.isDown());

        tickCharge(player, secondaryWasSent);
        tickCombo();
    }

    private static void send(ActionSlot slot, boolean pressed) {
        int i = slot.ordinal();
        if (sent[i] == pressed) return;
        sent[i] = pressed;
        PacketDistributor.sendToServer(new ActionInputPayload(slot, pressed));
    }

    /** Mirrors the server's charge rule: charging while RMB is held on the Repeater and the secondary is ready. */
    private static void tickCharge(LocalPlayer player, boolean secondaryWasSent) {
        boolean holding = weapon == Weapon.REPEATER && !switchPending && sent[ActionSlot.SECONDARY.ordinal()];
        if (holding && ClientCombatState.cooldownRemainingTicks(ActionSlot.SECONDARY) == 0) {
            chargeTicks++;
            float progress = Math.min(1f, chargeTicks / (float) KitTuning.CHARGE_FULL_TICKS);
            ClientCombatState.chargeProgress = progress;
            if (chargeTicks == KitTuning.CHARGE_FULL_TICKS) {
                player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.8f);
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6.0;
                    player.level().addParticle(KitFx.TEAL_BIG, player.getX() + Math.cos(angle) * 0.7, player.getY() + 1.0,
                            player.getZ() + Math.sin(angle) * 0.7, 0, 0, 0);
                }
            } else if (chargeTicks < KitTuning.CHARGE_FULL_TICKS && chargeTicks % 3 == 1) {
                player.playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 0.35f, 0.6f + progress * 1.3f);
            }
            return;
        }
        if (chargeTicks >= KitTuning.CHARGE_MIN_TICKS && secondaryWasSent && !holding && weapon == Weapon.REPEATER) {
            // Released a valid charge: show the cooldown now. The server's payload replaces it (or
            // clears it if the server refused the shot).
            int predicted = (int) KitTuning.CHARGED_COOLDOWN;
            ClientCombatState.setCooldown(ActionSlot.SECONDARY, predicted, predicted);
        }
        chargeTicks = 0;
        ClientCombatState.chargeProgress = 0f;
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
            // +1: this tick's countdown has not run yet when the payload arrives mid-tick.
            comboTicksLeft = KitTuning.comboResetTicks(payload.totalTicks()) + 1;
            if (step == 3) {
                Vec3 forward = KitTargeting.horizontalLook(player);
                player.setDeltaMovement(player.getDeltaMovement().add(forward.scale(KitTuning.BLADE_CLEAVE_STEP)));
            }
        } else if (payload.slot() == ActionSlot.SECONDARY) {
            AirJumpClient.refill();
        }
    }
}
