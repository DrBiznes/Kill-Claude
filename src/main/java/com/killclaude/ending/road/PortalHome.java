package com.killclaude.ending.road;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Prop;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.world.hub.ClaudeEntity;
import com.killclaude.world.hub.Hub;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The last layer is done and the portal home opens on the floor of its last fight. Claude sees his house in it and runs ahead, and it
 * snaps behind him (docs/STORY.md §2, docs/FINALE.md §1). The party goes on to the road without him. Only to look at: nobody is held,
 * and the way to the next stage doesn't wait for it.
 */
public final class PortalHome extends Show {
    /** Ticks from the win: it opens once the words of the win are off the screen, he sees it, runs, is through, it snaps, its pieces are gone. */
    private static final int OPENS = 110, SEES = OPENS + 24, RUNS = SEES + 22, THROUGH = RUNS + 26, SNAPS = THROUGH + 5, GONE = SNAPS + 34;
    /** How long the party has to stay for all of it. */
    public static final int LENGTH = GONE + 6;

    private static final double RADIUS = 2.9, MIDDLE = 3.1, RUN = 7.5;
    private static final int STONES = 18;

    /** Something of the portal: its middle counted from the middle of the ring (aside, up, along the way through), and its size. */
    private record Piece(Prop prop, Vec3 middle, Vec3 size) {}

    private record Place(Vec3 foot, Direction way, double score) {}

    private final List<Piece> stones = new ArrayList<>(), picture = new ArrayList<>();
    private @Nullable Place place;
    private @Nullable ClaudeEntity claude;

    public PortalHome(LiveSite site) {
        super(site);
    }

    @Override
    protected boolean play() {
        if (site.site.examFloor == null || t > GONE) return true;
        if (t == OPENS) {
            place = find();
            build();
            claude = come();
            sound(SoundEvents.BEACON_ACTIVATE, 1);
        }
        if (place == null) return false;
        if (t == OPENS + 1) {
            stones.forEach(p -> pose(p, 1, 14));
            picture.forEach(p -> pose(p, 1, 14));
        }
        if (t == SEES) {
            site.run.say(Component.translatable("killclaude.long_way.portal"));
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f);
        }
        if (t < THROUGH) run();
        if (t > OPENS && t < SNAPS && t % 3 == 0) particles(ParticleTypes.END_ROD, at(new Vec3(0, 0, -0.2)), 2, 1.3, 0.02);
        if (t == THROUGH) {
            site.run.claudeGone(true);
            if (claude != null) claude.discard();
            particles(ParticleTypes.FLASH, at(new Vec3(0, -1.5, -0.3)), 1, 0, 0);
            sound(SoundEvents.ENDERMAN_TELEPORT, 1.3f);
        }
        if (t == SNAPS) snap();
        if (t == SNAPS + 5) picture.forEach(p -> p.prop().discard());
        return false;
    }

    // ---- Where ----------------------------------------------------------------------------------

    /** On the floor, with room for it and for his run, and with its picture to whoever is in front. */
    private Place find() {
        Vec3 middle = site.site.examFloor.centre();
        double radius = site.site.examFloor.radius();
        List<ServerPlayer> here = site.playersHere().stream().filter(p -> !p.isSpectator()).toList();
        Vec3 from = here.isEmpty() ? middle : here.get(0).position().subtract(Vec3.atLowerCornerOf(site.site.origin));
        // Somebody may still be on the way back from outside.
        Vec3 off = new Vec3(from.x - middle.x, 0, from.z - middle.z);
        Vec3 near = middle.add(off.length() > radius ? off.scale(radius / off.length()) : off);
        Place best = null;
        for (Direction way : Direction.Plane.HORIZONTAL) for (int far = 8; far <= 14; far += 2) for (int side = -6; side <= 6; side += 3) {
            Vec3 foot = near.add(turned(way, new Vec3(side, 0, far)));
            double outside = Math.max(0, Math.hypot(foot.x - middle.x, foot.z - middle.z) - radius + 1);
            double score = Math.abs(far - 11) + Math.abs(Math.abs(side) - 3) * 0.5 + outside * 10 + blocked(foot, way) * 20;
            if (best == null || score < best.score()) best = new Place(foot, way, score);
        }
        return best;
    }

    /** How many of the blocks it wants for itself, and of the ground he runs on, aren't as they should be. */
    private int blocked(Vec3 foot, Direction way) {
        int n = 0;
        for (int aside = -3; aside <= 3; aside++) for (int up = 0; up <= 5; up++) if (solid(foot, way, aside, up, 0)) n++;
        for (int back = 0; back <= RUN; back++) for (int up = -1; up <= 1; up++) if (solid(foot, way, 0, up, -back) != (up < 0)) n++;
        return n;
    }

    private boolean solid(Vec3 foot, Direction way, int aside, int up, int along) {
        BlockPos pos = site.site.world(BlockPos.containing(foot.add(turned(way, new Vec3(aside, up + 0.1, along)))));
        return !site.level.getBlockState(pos).getCollisionShape(site.level, pos).isEmpty();
    }

    /** From aside, up and along the way through to the level's own directions. */
    private static Vec3 turned(Direction way, Vec3 v) {
        return Vec3.atLowerCornerOf(way.getClockWise().getNormal()).scale(v.x).add(Vec3.atLowerCornerOf(way.getNormal()).scale(v.z)).add(0, v.y, 0);
    }

    private Vec3 at(Vec3 fromMiddle) {
        return place.foot().add(0, MIDDLE, 0).add(turned(place.way(), fromMiddle));
    }

    // ---- What it is made of ---------------------------------------------------------------------

    private void build() {
        for (int i = 0; i < STONES; i++) {
            double a = Math.PI * 2 * i / STONES;
            stones.add(piece(i % 6 == 3 ? Blocks.SHROOMLIGHT : Blocks.CHISELED_QUARTZ_BLOCK, Math.cos(a) * RADIUS, Math.sin(a) * RADIUS, 0, 0.86, 0.86, 0.86));
        }
        // His island on an evening, in strips as wide as the ring is there. What is nearer lies in front.
        double high = 0.4, inside = RADIUS - 0.3;
        for (double y = -inside + high / 2; y < inside; y += high) {
            double wide = 2 * Math.sqrt(Math.max(0.2, inside * inside - y * y));
            Block block = y < -1.1 ? Blocks.MOSS_BLOCK : y < -0.3 ? Blocks.ORANGE_CONCRETE_POWDER : y < 0.6 ? Blocks.PINK_CONCRETE_POWDER : Blocks.LIGHT_BLUE_CONCRETE_POWDER;
            picture.add(piece(block, 0, y, 0.3, wide, high, 0.06));
        }
        picture.add(piece(Blocks.DIRT_PATH, 0, -1.9, 0.24, 0.5, 1.5, 0.06));
        picture.add(piece(Blocks.WHITE_TERRACOTTA, 0, -0.45, 0.2, 1.9, 1.4, 0.1));
        for (int i = 0; i < 4; i++) picture.add(piece(Blocks.ORANGE_TERRACOTTA, 0, 0.35 + i * 0.22, 0.16, 2.3 - i * 0.6, 0.22, 0.16));
        picture.add(piece(Blocks.BRICKS, 0.65, 0.95, 0.2, 0.26, 0.7, 0.08));
        picture.add(piece(Blocks.DARK_OAK_PLANKS, 0, -0.75, 0.12, 0.44, 0.8, 0.1));
        for (int side : new int[] {-1, 1}) picture.add(piece(Blocks.SHROOMLIGHT, side * 0.62, -0.35, 0.12, 0.4, 0.4, 0.1));
    }

    private Piece piece(Block block, double aside, double up, double along, double wide, double high, double deep) {
        Prop prop = keep(Prop.block(site, "kc_portal_home", block.defaultBlockState(), at(Vec3.ZERO), new Vector3f(0.01f)));
        return new Piece(prop, new Vec3(aside, up, along), new Vec3(wide, high, deep));
    }

    /** @param share how much of it is open, 0 to 1 */
    private void pose(Piece piece, double share, int ticks) {
        Vec3 size = sized(piece).scale(Math.max(0.01, share));
        piece.prop().pose(at(piece.middle().scale(share)).subtract(size.scale(0.5)), new Quaternionf(), size.toVector3f(), ticks);
    }

    private Vec3 sized(Piece piece) {
        Vec3 s = piece.size();
        return place.way().getAxis() == Direction.Axis.X ? new Vec3(s.z, s.y, s.x) : s;
    }

    /** The picture goes in an instant, and the ring falls down in pieces. */
    private void snap() {
        picture.forEach(p -> pose(p, 0, 3));
        var random = site.level.random;
        for (Piece stone : stones) {
            Vec3 size = sized(stone);
            Vec3 down = at(new Vec3(stone.middle().x * 1.2, 0, random.nextDouble() * 2.4 - 1.2));
            stone.prop().pose(new Vec3(down.x, place.foot().y, down.z).subtract(size.x / 2, 0, size.z / 2), new Quaternionf().rotateY(random.nextFloat() - 0.5f), size.toVector3f(), 8 + random.nextInt(6));
        }
        sound(SoundEvents.GLASS_BREAK, 0.6f);
        sound(SoundEvents.BEACON_DEACTIVATE, 1.3f);
        site.after(10, () -> sound(SoundEvents.DEEPSLATE_BREAK, 0.6f));
        particles(ParticleTypes.FLASH, at(Vec3.ZERO), 1, 0, 0);
        particles(ParticleTypes.END_ROD, at(Vec3.ZERO), 60, 1.4, 0.15);
    }

    // ---- Claude ---------------------------------------------------------------------------------

    private @Nullable ClaudeEntity come() {
        Vec3 from = site.site.world(place.foot().add(turned(place.way(), new Vec3(0, 0, -RUN))));
        ClaudeEntity he = Hub.guest(site.level, "host", from, place.way().toYRot());
        if (he == null) return null;
        he.addTag(Site.RUN_TAG);
        // He goes where this says.
        he.setNoAi(true);
        site.level.sendParticles(ParticleTypes.POOF, from.x, from.y + 0.8, from.z, 12, 0.3, 0.6, 0.3, 0.02);
        return he;
    }

    private void run() {
        if (claude == null || claude.isRemoved()) return;
        // Two hops for joy, and off.
        double hop = t >= SEES && t < SEES + 16 ? Math.abs(Math.sin((t - SEES) * Math.PI / 8)) * 0.45 : 0;
        double way = Mth.clamp((t - RUNS) / (double) (THROUGH - RUNS), 0, 1);
        Vec3 at = site.site.world(place.foot().add(turned(place.way(), new Vec3(0, hop, -RUN * (1 - way)))));
        float yaw = place.way().toYRot();
        claude.setSprinting(t >= RUNS);
        claude.moveTo(at.x, at.y, at.z, yaw, 0);
        claude.setYHeadRot(yaw);
        claude.setYBodyRot(yaw);
    }

    private void sound(SoundEvent sound, float pitch) {
        site.sound(BlockPos.containing(at(Vec3.ZERO)), sound, 2f, pitch);
    }

    @Override
    public void end() {
        if (claude != null) claude.discard();
        claude = null;
        super.end();
    }
}
