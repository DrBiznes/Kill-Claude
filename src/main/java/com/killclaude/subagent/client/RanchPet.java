package com.killclaude.subagent.client;

import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.subagent.Errand;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentModule;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Things;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A Subagent at home. It is only in its owner's game, and {@link RanchLife} tells it what to do. */
final class RanchPet extends SubagentEntity {
    /** What it is busy with. */
    enum Doing { ROAM, GREET, BALL, SEESAW, BARREL, JUMP, NAP }

    /** Far from any number the server gives out. */
    private static int nextId = -1_000_000;

    private static final Map<Errand, ItemStack> PARCELS = Map.of(Errand.SHOPPING, new ItemStack(Items.CHEST), Errand.DIGGING, new ItemStack(Items.BRUSH), Errand.TRAVELLING, new ItemStack(Items.PAPER));

    private final String key;
    private @Nullable Errand brings;
    private Herd.One one;
    Doing doing = Doing.ROAM;
    /** Ticks until it has another idea. */
    int rest;
    /** On a toy, which moves it. */
    boolean seated;
    private @Nullable Vec3 goal;
    private double speed, fall;
    private int still;
    private Component says = Component.empty();
    private int saysSince, quietAt;

    RanchPet(ClientLevel level, Herd.One one, Vec3 at) {
        super(SubagentModule.SUBAGENT.get(), level);
        setId(nextId--);
        this.key = one.key();
        moveTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
        yBodyRot = yBodyRotO = yHeadRot = yHeadRotO = getYRot();
        wear(one);
    }

    String key() {
        return key;
    }

    /** What it has brought and not handed over yet, or null. It holds it up until you take it. */
    void brings(Things.@Nullable News now) {
        Errand errand = now == null ? null : now.from();
        if (errand == brings) return;
        if (errand == null) {
            hop(0.42);
            say(Component.translatable("killclaude.errand." + brings.id() + ".given"));
        }
        brings = errand;
    }

    @Nullable Errand brings() {
        return brings;
    }

    @Override
    public ItemStack held() {
        return brings == null ? ItemStack.EMPTY : PARCELS.get(brings);
    }

    /** What it is painted with, wears and is called can change while it is here. */
    void wear(Herd.One now) {
        if (now.equals(one)) return;
        boolean opened = one != null && one.wrapped() && !now.wrapped();
        one = now;
        if (now.wrapped()) {
            look(now.isA(), SubagentSkin.CLAY);
            setCustomName(Component.translatable("killclaude.ranch.wrapped", Component.keybind("key.use")));
            return;
        }
        if (opened) {
            hop(0.42);
            say(Component.translatable("killclaude.ranch.opened"));
        }
        look(now.isA(), now.look());
        wear(now.outfit());
        setCustomName((now.name().isEmpty() ? Component.translatable("killclaude.ranch.name", now.isA().title(), now.look().title())
                : Component.translatable("killclaude.ranch.named", now.name(), now.isA().title(), now.look().title())).withStyle(now.found() == SubagentSkin.STARRY ? ChatFormatting.GOLD : ChatFormatting.WHITE));
    }

    /** Somebody is nice to it. Only its owner's game has it, so nothing is sent. */
    void petted(net.minecraft.world.entity.player.Player by) {
        if (one.wrapped()) return;
        RanchLife.petted++;
        stop();
        turn(by.position(), 180);
        hop(0.3);
        for (int i = 0; i < 5; i++) level().addParticle(ParticleTypes.HEART, getRandomX(0.7), getY() + 0.7 + random.nextDouble() * 0.4, getRandomZ(0.7), 0, 0.02, 0);
        level().playLocalSound(getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.ALLAY_AMBIENT_WITH_ITEM, net.minecraft.sounds.SoundSource.NEUTRAL, 0.6f, 1.3f + random.nextFloat() * 0.3f, false);
        // Its trick now and then, if it knows one.
        if (one.trick() != null && random.nextInt(3) == 0) play(one.trick());
        else play("wave");
        say(Component.translatable("killclaude.ranch.petted." + (1 + random.nextInt(6))));
    }

    /** Its trick, if it knows one. Only its owner's game has it, so nothing is sent. */
    void showOff() {
        if (one.trick() != null && !one.wrapped()) play(one.trick());
    }

    /** What its kind does, acted out on the spot. */
    void perform() {
        if (!one.wrapped()) play(one.kind());
    }

    @Override
    public boolean wrapped() {
        return one.wrapped();
    }

    void nap() {
        doing = Doing.NAP;
        pose(Mode.RIDE);
    }

    // ---- Getting around ------------------------------------------------------------------------------

    void go(Vec3 to, double fast) {
        goal = to;
        speed = fast;
    }

    void stop() {
        goal = null;
        still = 0;
    }

    boolean going() {
        return goal != null;
    }

    /** Stuck behind something for a while. */
    boolean stuck() {
        return still > 25;
    }

    double from(Vec3 at) {
        return Math.hypot(at.x - getX(), at.z - getZ());
    }

    void turn(Vec3 to, float most) {
        if (from(to) > 0.05) setYRot(Mth.approachDegrees(getYRot(), KcEnemyEntity.yawOf(to.x - getX(), to.z - getZ()), most));
    }

    /** Off the ground and down again by itself. */
    void hop(double up) {
        fall = up;
    }

    @Override
    public void tick() {
        if (!seated && doing != Doing.NAP) step();
        super.tick();
        yHeadRot = getYRot();
        if (tickCount >= quietAt) says = Component.empty();
    }

    private void step() {
        Vec3 way = Vec3.ZERO;
        if (goal != null) {
            double far = from(goal);
            if (far < 0.3) stop();
            else {
                turn(goal, 24);
                float off = Math.abs(Mth.degreesDifference(getYRot(), KcEnemyEntity.yawOf(goal.x - getX(), goal.z - getZ())));
                way = KcEnemyEntity.dirOfYaw(getYRot()).scale(Math.min(far, off < 60 ? speed : speed * 0.3));
            }
        }
        fall = onGround() && fall <= 0 ? -0.08 : fall - 0.06;
        Vec3 before = position();
        move(MoverType.SELF, new Vec3(way.x, fall, way.z));
        still = goal != null && position().subtract(before).horizontalDistance() < speed * 0.25 ? still + 1 : 0;
    }

    void puff() {
        for (int i = 0; i < 6; i++) level().addParticle(ParticleTypes.POOF, getRandomX(0.6), getY() + random.nextDouble() * 0.6, getRandomZ(0.6), 0, 0.02, 0);
    }

    // ---- Talking -------------------------------------------------------------------------------------

    void say(Component line) {
        says = line;
        saysSince = tickCount;
        quietAt = tickCount + 60 + line.getString().length();
    }

    String says() {
        return says.getString();
    }

    int saysFor() {
        return tickCount - saysSince;
    }

    @Override
    public boolean isPickable() {
        return true;
    }
}
