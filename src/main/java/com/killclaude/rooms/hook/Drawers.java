package com.killclaude.rooms.hook;

import com.killclaude.items.tool.HookEntity;
import com.killclaude.items.tool.HookshotItem;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Things that come out of a wall when their handle is pulled, stay a while and go back in with whoever is on them. */
public final class Drawers {
    private Drawers() {}

    private static final double MASS = 100;
    /** Before it goes back it rattles for this long. */
    private static final int WARNING = 30;

    /** Out, a stay, and back once. {@link #recall} ends the stay early. */
    public static final class Errand implements KinematicMover.Path {
        private final Vec3 travel;
        private final double speed, leg;
        private double leaves, last;

        public Errand(Vec3 travel, double speed, double stay) {
            this.travel = travel;
            this.speed = speed;
            this.leg = travel.length() / speed;
            this.leaves = leg + stay;
        }

        public void recall() {
            leaves = Math.max(leg, Math.min(leaves, last + 0.15));
        }

        /** In ticks, if nobody calls it back. */
        public int length() {
            return (int) Math.ceil((leaves + leg) * 20);
        }

        @Override
        public Vec3 offset(double seconds) {
            last = seconds;
            double along = seconds < leg ? seconds / leg : seconds < leaves ? 1 : Math.max(0, 1 - (seconds - leaves) / leg);
            return travel.scale(0.5 - 0.5 * Math.cos(Math.PI * along));
        }

        @Override
        public double topSpeed() {
            return speed * Math.PI / 2;
        }
    }

    /**
     * Makes the blocks of a box a drawer. They must be in the volume already, with nothing in front of them along {@code travel}.
     *
     * @param handle where its handle sits while it is shut, or null if {@link #pull} is called by something else
     * @param stay   seconds it stays out
     */
    public static void add(Site site, String id, BlockPos from, BlockPos to, @Nullable Vec3 handle, Direction faces, Vec3 travel, double speed, double stay) {
        site.body(new Site.Body(id, from, to, MASS, KinematicMover.hold(), null, null));
        site.laterPaths.put(id, new Errand(travel, speed, stay));
        int rest = new Errand(travel, speed, stay).length() + 5;
        if (handle != null) site.handles.add(new Site.Handle(id, handle, faces, id, rest, (live, player) -> pull(live, id, travel, speed, stay)));
    }

    public static Errand pull(LiveSite live, String id, Vec3 travel, double speed, double stay) {
        Errand errand = new Errand(travel, speed, stay);
        live.drive(id, errand);
        noise(live, id, 1);
        int leaves = (int) ((travel.length() / speed + stay) * 20);
        for (int t = leaves - WARNING; t < leaves; t += 6) live.after(t, () -> noise(live, id, 2));
        live.after(leaves, () -> noise(live, id, 0));
        return errand;
    }

    private static void noise(LiveSite live, String id, int what) {
        UUID body = live.bodyId(id);
        Vec3 at = body == null ? null : SableBridge.position(live.level, body);
        if (at == null) return;
        BlockPos here = BlockPos.containing(at).subtract(live.site.origin);
        live.sound(here, what == 2 ? SoundEvents.WOODEN_TRAPDOOR_CLOSE : SoundEvents.BARREL_OPEN, what == 2 ? 1f : 1.8f, what == 1 ? 0.6f : what == 2 ? 1.5f : 0.5f);
    }

    /** Whether a player hangs on an anchor that is part of this body. */
    public static boolean ridden(LiveSite live, String id) {
        UUID body = live.bodyId(id);
        if (body == null) return false;
        return live.playersHere().stream().anyMatch(player -> {
            HookEntity hook = HookEntity.live(player);
            BlockPos held = hook == null ? null : hook.anchorHeld();
            return held != null && live.level.getBlockState(held).is(HookshotItem.ANCHORS) && body.equals(SableBridge.bodyAt(live.level, held));
        });
    }
}
