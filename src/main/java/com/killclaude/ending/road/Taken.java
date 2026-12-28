package com.killclaude.ending.road;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Prop;
import com.killclaude.world.hub.ClaudeEntity;
import com.killclaude.world.hub.Hub;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Claude is taken from the party in the first seconds of the road (docs/FINALE.md §1): he sees the light of his house, runs ahead, a
 * box drops over him, and it is pulled up out of sight. Nobody has to watch, and nobody is held. {@link RoadShow} plays it, and without that one call the road works as well.
 */
final class Taken {
    /** Where he stands at first and where the box finds him, beside the way so that nobody walks into him. */
    private static final Vec3 FROM = new Vec3(-1.5, LongWay.HIGH + 1, 10.5), TO = new Vec3(-1.5, LongWay.HIGH + 1, 0.5);
    /** Ticks: he sees his house once the level's name is off the screen, runs, the box is let go, is down on him, is pulled up, is gone. */
    private static final int SEES = 58, RUNS = 78, DROPS = 105, DOWN = 112, PULLED = 165, GONE = 195;
    private static final float WIDE = 1.5f, HIGH = 2.3f, TAPE = 0.3f;
    private static final double ABOVE = 34;

    /** One part of the box, by its low corner from the middle of the bottom. */
    private record Part(Prop prop, Vec3 corner, Vector3f size) {}

    private final LiveSite site;
    private final List<Part> box = new ArrayList<>();
    private @Nullable ClaudeEntity claude;
    private int t;

    Taken(LiveSite site) {
        this.site = site;
    }

    boolean over() {
        return t > GONE;
    }

    /** Where he was last seen. */
    static Vec3 spot() {
        return TO.add(0, 1.2, 0);
    }

    void tick() {
        if (over()) return;
        if (t == 0) appear();
        if (t <= DOWN) run();
        switch (t) {
            case SEES -> say("home");
            case DROPS - 1 -> pack();
            case DROPS -> move(0, 0, DOWN - DROPS);
            case DOWN -> {
                if (claude != null) claude.discard();
                sound(SoundEvents.WOOD_BREAK, 1.6f, 0.6f);
                sound(SoundEvents.BARREL_CLOSE, 1.6f, 0.7f);
                Vec3 at = site.site.world(TO);
                site.level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.1, at.z, 24, 0.9, 0.05, 0.9, 0.04);
            }
            case DOWN + 14 -> say("dark");
            case PULLED -> {
                sound(SoundEvents.CHAIN_PLACE, 1.6f, 0.7f);
                move(0, ABOVE, GONE - PULLED);
            }
            case GONE -> end();
            default -> {
                // He knocks on it from inside.
                int knock = t - (DOWN + 30);
                if (knock >= 0 && knock < 12 && knock % 2 == 0) {
                    if (knock % 4 == 0) sound(SoundEvents.WOOD_HIT, 1.2f, 0.8f);
                    move(knock == 10 ? 0 : knock % 4 == 0 ? 0.07 : -0.07, 0, 2);
                }
            }
        }
        t++;
    }

    private void appear() {
        claude = Hub.guest(site.level, "host", site.site.world(FROM), 180);
        if (claude == null) return;
        claude.addTag(Site.RUN_TAG);
        // He goes where this says.
        claude.setNoAi(true);
    }

    private void run() {
        if (claude == null || claude.isRemoved()) return;
        // Two small hops for joy, and off. The box is faster.
        double hop = t >= SEES && t < SEES + 16 ? Math.abs(Math.sin((t - SEES) * Math.PI / 8)) * 0.45 : 0;
        Vec3 at = site.site.world(FROM.lerp(TO, Mth.clamp((t - RUNS) / (double) (DOWN - RUNS), 0, 1)).add(0, hop, 0));
        claude.setSprinting(t >= RUNS);
        claude.moveTo(at.x, at.y, at.z, 180, 0);
        claude.setYHeadRot(180);
        claude.setYBodyRot(180);
    }

    private void pack() {
        BlockState card = Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState(), tape = Blocks.WHITE_CONCRETE.defaultBlockState();
        // From inside a mushroom has the colour of cardboard, and no grain.
        for (BooleanProperty face : PipeBlock.PROPERTY_BY_DIRECTION.values()) card = card.setValue(face, false);
        part(card, WIDE, HIGH, WIDE, 0);
        // Tape over the top and down two sides.
        part(tape, TAPE, HIGH * 0.35f, WIDE + 0.04f, HIGH * 0.65f + 0.02f);
    }

    private void part(BlockState state, float wide, float high, float deep, float up) {
        Vec3 corner = new Vec3(-wide / 2, up, -deep / 2);
        Vector3f size = new Vector3f(wide, high, deep);
        box.add(new Part(Prop.block(site, "kc_road_box", state, TO.add(corner).add(0, ABOVE, 0), size), corner, size));
    }

    private void move(double aside, double up, int ticks) {
        for (Part part : box) part.prop().pose(TO.add(part.corner()).add(aside, up, 0), new Quaternionf(), part.size(), ticks);
    }

    private void say(String what) {
        site.run.say(Component.translatable("killclaude.long_way.taken." + what));
        sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.2f);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        site.sound(BlockPos.containing(TO), sound, volume, pitch);
    }

    void end() {
        if (claude != null) claude.discard();
        claude = null;
        box.forEach(p -> p.prop().discard());
        box.clear();
        t = Math.max(t, GONE);
    }
}
