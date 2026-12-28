package com.killclaude.ending.boss;

import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Everything stops, and Claude asks once more. Anybody can say yes, with a word or with a blow. */
final class AskAct extends Act {
    private static final Pattern YES = Pattern.compile("\\b(y|ye|yes|yea|yeah|yep|yup|sure|ok|okay|do it|please|ja|oui|si|da)\\b", Pattern.CASE_INSENSITIVE);
    private static final int ANSWER = 400, BURST = 24;

    /** The one question that is open, for the chat. */
    private static @Nullable AskAct open;
    private int burstAt = -1;
    private boolean said;

    AskAct(LastFight fight) {
        super(fight);
    }

    @Override
    boolean play(List<ServerPlayer> fighters) {
        ActorEntity core = this.fight.core;
        if (this.ticks == 0) {
            core.play("freeze");
            core.sound(SoundEvents.BEACON_DEACTIVATE, 2, 0.6f);
        }
        if (this.ticks == 30) {
            open = this;
            core.open(true);
            core.onHit((source, amount) -> {
                yes();
                return amount;
            });
            this.fight.title("sure", true);
            this.fight.say("sure");
        }
        if (this.ticks >= 30 + ANSWER) yes();
        if (this.burstAt < 0) return false;
        if (this.ticks == this.burstAt) {
            core.play("burst");
            core.sound(SoundEvents.BEACON_POWER_SELECT, 3, 1.4f);
        }
        if (this.ticks == this.burstAt + 11) {
            Vec3 at = core.position();
            this.fight.live.level.sendParticles(ParticleTypes.FLASH, at.x, at.y + 1, at.z, 2, 0, 0, 0, 0);
            this.fight.live.level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1, at.z, 120, 0.5, 0.5, 0.5, 0.4);
            core.sound(SoundEvents.GENERIC_EXPLODE.value(), 4, 0.7f);
        }
        return this.ticks >= this.burstAt + BURST;
    }

    private void yes() {
        if (this.burstAt >= 0) return;
        this.burstAt = this.ticks + 1;
        end();
        this.fight.core.open(false);
        this.fight.core.onHit(null);
    }

    static void heard(ServerPlayer player, String text) {
        if (open == null || open.fight.live.run.party().stream().noneMatch(p -> p == player)) return;
        if (YES.matcher(text).find()) open.yes();
        else if (!open.said) {
            open.said = true;
            open.fight.say("sure.wait");
        }
    }

    @Override
    void end() {
        if (open == this) open = null;
    }

    @Override
    float left() {
        return this.burstAt < 0 ? 1 : 0;
    }

    @Override
    String describe() {
        return "asks " + this.ticks + ", burst at " + this.burstAt;
    }
}
