package com.killclaude.rooms.level.show;

import com.killclaude.layout.Wings;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A wool nobody has taken yet, turning over its stand while somebody is near enough to see it. */
public final class IdleWool {
    static final float SIZE = 0.8f;
    private static final int STEP = 20;
    private static final double NEAR = 48;

    private final LiveSite site;
    private final String wing;
    private final Site.Stand stand;
    private @Nullable Prop prop;
    private int turns;

    public IdleWool(LiveSite site, String wing, Site.Stand stand) {
        this.site = site;
        this.wing = wing;
        this.stand = stand;
    }

    public void tick(int ticks) {
        Vec3 at = Vec3.atCenterOf(stand.wool());
        if (ticks % 10 == 0) {
            Vec3 world = site.site.world(at);
            boolean here = site.playersHere().stream().anyMatch(p -> p.position().distanceToSqr(world) < NEAR * NEAR)
                    && site.level.getBlockState(site.site.world(stand.wool())).is(RoomBlocks.WOOL_SPOT.get());
            if (prop != null && (!here || prop.gone())) hide();
            if (here && prop == null) {
                // One that went to sleep with its chunk may still be about.
                site.hide("wool_" + wing);
                prop = Prop.item(site, "kc_show_wool_" + wing, new ItemStack(Wings.get(wing).wool()), at, SIZE);
            }
        }
        if (prop == null || ticks % STEP != 0) return;
        turns++;
        prop.pose(at.add(0, turns % 2 == 0 ? 0.07 : -0.05, 0), new Quaternionf().rotateY((float) (turns * Math.PI / 4)), new Vector3f(SIZE), STEP);
        site.level.sendParticles(Show.dust(Wings.get(wing).color(), 0.8f), site.site.world(at).x, site.site.world(at).y, site.site.world(at).z, 2, 0.5, 0.4, 0.5, 0);
    }

    public void hide() {
        if (prop != null) prop.discard();
        prop = null;
    }
}
