package com.killclaude.rooms.content.parked.ending.boss;

import com.killclaude.world.hub.ClaudeEntity;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Everything stops, and Claude asks once more. Anybody can say yes, with a word or with a blow. Then he does what he has said all
 * run that he can't: he strikes first, and the last hit is the players'.
 */
final class AskAct extends Act {
    private enum Step { FREEZE, ASK, REFUSE, STRIKE, TOGETHER, BURST }

    private static final Pattern YES = Pattern.compile("\\b(y|ye|yes|yea|yeah|yep|yup|sure|ok|okay|do it|please|ja|oui|si|da)\\b", Pattern.CASE_INSENSITIVE);
    private static final int FREEZE = 30, ANSWER = 400, BURST = 24;
    /** When the other one says Claude can't, when Claude agrees, when he changes his mind, and when he goes. */
    private static final int CANT = 10, RULE = 95, ENOUGH = 165, GO = 200;
    private static final int DASH = 7, TOGETHER = 240;

    private Step step = Step.FREEZE;
    private boolean said, yes, struck;
    /** Where Claude flies from. */
    private @Nullable Vec3 from;

    AskAct(LastFight fight) {
        super(fight);
    }

    @Override
    boolean play(List<ServerPlayer> fighters) {
        ActorEntity core = this.fight.core;
        this.fight.tower.catchFallen(fighters);
        switch (this.step) {
            case FREEZE -> {
                if (this.t == 0) {
                    core.play("freeze");
                    core.sound(SoundEvents.BEACON_DEACTIVATE, 2, 0.6f);
                    this.fight.claude(this.fight.tower.front(), 0);
                }
                if (this.t >= FREEZE) step(Step.ASK);
            }
            case ASK -> {
                if (this.t == 0) {
                    core.open(true);
                    core.onHit((source, amount) -> {
                        this.yes = true;
                        return amount;
                    });
                    this.fight.title("sure", true);
                    this.fight.say("sure");
                }
                if (this.yes || this.t >= ANSWER) {
                    shut();
                    step(Step.REFUSE);
                }
            }
            case REFUSE -> {
                if (this.t == CANT) this.fight.grok("last.cant", true);
                if (this.t == RULE) this.fight.say("last.rule");
                if (this.t == ENOUGH) {
                    this.fight.say("last.enough");
                    core.sound(SoundEvents.BEACON_ACTIVATE, 3, 1.5f);
                }
                if (this.t >= ENOUGH) rise(this.t - ENOUGH);
                if (this.t >= GO) step(Step.STRIKE);
            }
            case STRIKE -> {
                if (dash()) step(Step.TOGETHER);
            }
            case TOGETHER -> {
                if (this.t == 0) {
                    blow();
                    core.open(true);
                    core.onHit((source, amount) -> {
                        this.struck = true;
                        return amount;
                    });
                    this.fight.title("last", true);
                    this.fight.grok("last.hey", true);
                }
                hold();
                if (this.struck || this.t >= TOGETHER) {
                    shut();
                    step(Step.BURST);
                }
            }
            case BURST -> {
                if (this.t == 0) {
                    core.play("burst");
                    core.sound(SoundEvents.BEACON_POWER_SELECT, 3, 1.4f);
                }
                if (this.t == 11) {
                    Vec3 at = core.position();
                    this.fight.live.level.sendParticles(ParticleTypes.FLASH, at.x, at.y + 1, at.z, 2, 0, 0, 0, 0);
                    this.fight.live.level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1, at.z, 120, 0.5, 0.5, 0.5, 0.4);
                    core.sound(SoundEvents.GENERIC_EXPLODE.value(), 4, 0.7f);
                }
                return this.t >= BURST;
            }
        }
        return false;
    }

    private void step(Step step) {
        this.step = step;
        this.t = -1;
    }

    private void shut() {
        this.fight.core.open(false);
        this.fight.core.onHit(null);
    }

    // ---------------------------------------------------------------- Claude

    /** Off the ground, slowly, and he glows. */
    private void rise(int t) {
        ClaudeEntity claude = this.fight.claude;
        if (claude == null) return;
        if (this.from == null) this.from = claude.position();
        float up = Mth.clamp(t / (float) (GO - ENOUGH), 0, 1);
        claude.hover(high(up * (2 - up)), towards(claude.position()));
        this.fight.live.level.sendParticles(ParticleTypes.END_ROD, claude.getX(), claude.getY() + 1, claude.getZ(), 3, 0.35, 0.6, 0.35, 0.02);
    }

    /** Up, and a little back, still in sight of whoever watches the core. */
    private Vec3 high(double much) {
        Vec3 back = this.from.subtract(this.fight.core.position()).multiply(1, 0, 1).normalize();
        return this.from.add(back.scale(0.3 * much)).add(0, 1.8 * much, 0);
    }

    /** @return true once he is there */
    private boolean dash() {
        ClaudeEntity claude = this.fight.claude;
        if (claude == null || this.from == null) return true;
        if (this.t == 0) this.fight.sound(claude.position(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, 1.2f);
        Vec3 start = high(1);
        float gone = (this.t + 1) / (float) DASH;
        claude.hover(start.lerp(beside(start), gone * gone), towards(claude.position()));
        this.fight.live.level.sendParticles(ParticleTypes.WAX_ON, claude.getX(), claude.getY() + 1, claude.getZ(), 8, 0.2, 0.4, 0.2, 0.5);
        return this.t >= DASH - 1;
    }

    /** The first blow he ever struck. */
    private void blow() {
        ActorEntity core = this.fight.core;
        Vec3 at = core.position();
        if (this.fight.claude != null) this.fight.claude.swing(InteractionHand.MAIN_HAND, true);
        this.fight.live.level.sendParticles(ParticleTypes.FLASH, at.x, at.y + 1, at.z, 1, 0, 0, 0, 0);
        this.fight.live.level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 1, at.z, 60, 0.6, 0.6, 0.6, 0.8);
        core.sound(SoundEvents.TOTEM_USE, 1.5f, 1.2f);
        core.sound(SoundEvents.SHIELD_BREAK, 3, 0.5f);
        core.play("open_up", 8, "open");
    }

    /** He keeps it from closing until somebody else has hit it too. */
    private void hold() {
        ClaudeEntity claude = this.fight.claude;
        if (claude == null || this.from == null) return;
        claude.hover(beside(this.from).add(0, Math.sin(this.t * 0.9) * 0.04, 0), towards(claude.position()));
        if (this.t % 6 != 0) return;
        claude.swing(InteractionHand.MAIN_HAND, true);
        Vec3 at = this.fight.core.position();
        this.fight.live.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 1, at.z, 8, 0.7, 0.7, 0.7, 0.2);
    }

    /** Next to the core and not in front of it, as seen from where he came from. */
    private Vec3 beside(Vec3 from) {
        Vec3 core = this.fight.core.position(), back = from.subtract(core).multiply(1, 0, 1).normalize();
        return core.add(back.yRot(Mth.HALF_PI * 0.85f).scale(1.5));
    }

    private float towards(Vec3 at) {
        Vec3 way = this.fight.core.position().subtract(at);
        return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    // ---------------------------------------------------------------- being an act

    void heard(String text) {
        if (this.step != Step.ASK) return;
        if (YES.matcher(text).find()) this.yes = true;
        else if (!this.said) {
            this.said = true;
            this.fight.say("sure.wait");
        }
    }

    @Override
    float left() {
        return this.step == Step.BURST ? 0 : 1;
    }

    @Override
    String describe() {
        return "asks " + this.step + " " + this.t;
    }
}
