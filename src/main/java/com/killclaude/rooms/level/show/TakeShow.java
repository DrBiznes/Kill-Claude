package com.killclaude.rooms.level.show;

import com.killclaude.layout.Wings;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A wool is taken: the flower under its stand gets its colour back, the wool comes out of the gate and winds itself up,
 * goes off with fireworks and flies to whoever took it.
 */
public final class TakeShow extends Show {
    private static final int OUT = 22, POP = 42, HOME = 58, LAND = 72, STEP = 2;

    private final Wings.Wing wing;
    private final Site.Stand stand;
    private final UUID taker;
    private final Runnable onLanded;
    private final Vec3 start, stage;
    private final Prop wool;
    private boolean landed;

    /** @param onLanded once, when the wool reaches the player, or right away if they have gone */
    public TakeShow(LiveSite site, String wing, Site.Stand stand, ServerPlayer taker, Runnable onLanded) {
        super(site);
        this.wing = Wings.get(wing);
        this.stand = stand;
        this.taker = taker.getUUID();
        this.onLanded = onLanded;
        this.start = Vec3.atCenterOf(stand.wool());
        // Out from under the sign and up, in front of the gate.
        this.stage = start.add(stand.front().getStepX() * 1.6, 1.9, stand.front().getStepZ() * 1.6);
        this.wool = keep(Prop.item(site, "kc_show_take_" + wing, new ItemStack(this.wing.wool()), start, IdleWool.SIZE));
    }

    /** Quicker and quicker until it goes off, then slower. */
    private static double spin(double t) {
        return t < POP ? t * t * 0.011 : POP * POP * 0.011 + (t - POP) * 0.25;
    }

    @Override
    protected boolean play() {
        ServerPlayer player = site.level.getServer().getPlayerList().getPlayer(taker);
        if (!landed && (player == null || site.run.siteOf(player) != site || player.isSpectator() || player.position().distanceTo(site.site.world(stage)) > 40)) land();
        if (landed) {
            wool.discard();
            return true;
        }
        int color = wing.color();
        BlockPos spot = stand.wool();
        if (t == 0) site.sound(spot, SoundEvents.BEACON_ACTIVATE, 0.7f, 1.5f);
        if (t < stand.petals().size() * 2 && t % 2 == 0) {
            BlockPos petal = stand.petals().get(t / 2);
            site.set(petal, Dyed.block(wing, "concrete"));
            particles(dust(color, 1.2f), Vec3.atBottomCenterOf(petal.above()), 5, 0.25, 0);
        }
        if (t < POP && t % 4 == 0) site.sound(spot, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.9f, (float) Math.pow(2, (t / 4 * 2 - 10) / 12.0));

        Vec3 at = where(t, player);
        if (t < POP) {
            // Two threads winding round it, tighter as it goes.
            double r = 1.3 - 0.8 * t / POP;
            for (int i = 0; i < 2; i++) {
                double a = t * 0.45 + i * Math.PI;
                particles(dust(i == 0 ? color : 0xFFF6DC, 1.1f), at.add(Math.cos(a) * r, Math.sin(t * 0.3 + i) * 0.4, Math.sin(a) * r), 2, 0.03, 0);
            }
        } else if (t > HOME) {
            particles(dust(color, 1f), at, 4, 0.12, 0);
            particles(ParticleTypes.END_ROD, at, 1, 0.1, 0.01);
        }
        if (t % STEP == 0) {
            float size = t < POP ? 0.8f + 0.25f * ease(t / (double) POP) : t < POP + 4 ? 1.7f : t < HOME ? 1.1f : 1.1f - 0.75f * ease((t - HOME) / (double) (LAND - HOME));
            wool.pose(where(t + STEP, player), new Quaternionf().rotateY((float) spin(t + STEP)).rotateX(t < POP ? 0 : 0.3f), new Vector3f(size), STEP);
        }

        if (t == POP) {
            boolean sky = headroom(stage, 14) > 12;
            burst(stage, bang(sky ? FireworkExplosion.Shape.LARGE_BALL : FireworkExplosion.Shape.SMALL_BALL, color, sky ? 0xFFFFFF : color, sky, false));
            particles(ParticleTypes.END_ROD, stage, 24, 0.2, 0.15);
            site.sound(spot, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
            Vec3 side = Vec3.atLowerCornerOf(stand.front().getClockWise().getNormal());
            for (int i = 0; i < (sky ? 6 : 4); i++) {
                double a = (i % 2 == 0 ? 1 : -1) * (3 + i / 2);
                FireworkExplosion.Shape shape = i % 3 == 0 ? FireworkExplosion.Shape.STAR : i % 3 == 1 ? FireworkExplosion.Shape.SMALL_BALL : FireworkExplosion.Shape.BURST;
                // Under a ceiling there is no room for tails and sparks.
                rocket(4 + i * 7, start.add(side.scale(a)), side.x * a * 0.3, side.z * a * 0.3, 12, bang(shape, color, 0xFFE9A8, sky && i % 2 == 0, sky && i % 2 == 1));
            }
        }
        if (t == HOME) site.sound(spot, SoundEvents.PHANTOM_FLAP, 0.6f, 1.6f);
        if (t >= LAND) land();
        return false;
    }

    private Vec3 where(double at, ServerPlayer player) {
        if (at <= OUT) {
            float k = ease(at / OUT);
            // Forward first, then up: the sign hangs right over it.
            return new Vec3(start.x + (stage.x - start.x) * ease(k * 1.4), start.y + (stage.y - start.y) * k * k, start.z + (stage.z - start.z) * ease(k * 1.4));
        }
        if (at <= HOME) return stage.add(0, Math.sin((at - OUT) * 0.18) * 0.12, 0);
        double k = Math.pow(Math.min(1, (at - HOME) / (LAND - HOME)), 2);
        BlockPos o = site.site.origin;
        Vec3 chest = player.position().add(-o.getX(), player.getBbHeight() * 0.6 - o.getY(), -o.getZ());
        return stage.lerp(chest, k).add(0, Math.sin(k * Math.PI) * 0.6, 0);
    }

    /** How a stand looks once its wool is gone. */
    public static void bloomed(LiveSite site, Site.Stand stand, Wings.Wing wing) {
        for (BlockPos petal : stand.petals()) site.set(petal, Dyed.block(wing, "concrete"));
    }

    private void land() {
        if (landed) return;
        landed = true;
        site.run.branchPassed(wing);
        // Whatever was still gray.
        bloomed(site, stand, wing);
        onLanded.run();
    }
}
