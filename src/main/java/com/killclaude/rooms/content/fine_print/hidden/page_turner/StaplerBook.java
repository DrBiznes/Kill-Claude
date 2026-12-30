package com.killclaude.rooms.content.fine_print.hidden.page_turner;

import com.killclaude.enemy.boss.StaplerEntity;
import com.killclaude.physics.page.Page;
import com.killclaude.physics.page.PageRoom;
import com.killclaude.physics.page.Scene;
import com.killclaude.rooms.level.LiveSite;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Stapler's book during one fight. */
final class StaplerBook implements StaplerEntity.Arena {
    /** More staples than this and the oldest one comes out. */
    private static final int MOST = 9;
    /** How close to a wall its middle may be. */
    private static final double ROOM = 1.4;

    private record Staple(BlockPos at, List<Scene> sides) {}

    private final LiveSite live;
    private final Vec3 hinge;
    private final ArrayDeque<Staple> staples = new ArrayDeque<>();

    StaplerBook(LiveSite live) {
        this.live = live;
        this.hinge = live.site.world(new Vec3(0, PageTurner.FEET, PageTurner.BOSS.z0()));
    }

    private Page page() {
        return Books.of(live).page(PageTurner.BOSS.id());
    }

    @Override
    public boolean onLeaf(Vec3 at) {
        Page page = page();
        return page != null && page.onLeaf(at);
    }

    @Override
    public double floor(Vec3 at) {
        Page page = page();
        return page == null ? hinge.y : page.floor(at);
    }

    @Override
    public Vec3 inside(Vec3 at) {
        double wide = PageRoom.WALL - ROOM;
        return new Vec3(Mth.clamp(at.x, hinge.x - wide, hinge.x + wide), at.y, Mth.clamp(at.z, hinge.z + ROOM, hinge.z + PageTurner.BOSS.length() - ROOM));
    }

    @Override
    public void turn() {
        Books.of(live).turnByItself();
    }

    /** One through the leaf sticks out on both of its sides, so it is there whichever way the page lies. */
    @Override
    public void staple(Vec3 at) {
        double off = at.x - hinge.x;
        int out = Mth.floor(Math.abs(off)), along = Mth.floor(at.z - hinge.z);
        if (out < 3 || out >= PageRoom.RIM - 1 || out == PageRoom.RIBBON || along < 0 || along >= PageTurner.BOSS.length()) return;
        Books.Sides sides = Books.of(live).staples();
        BlockPos spot = new BlockPos(out, 0, along);
        if (staples.stream().anyMatch(s -> s.at.equals(spot))) return;
        List<Scene> in = onLeaf(at) ? List.of(sides.front(), sides.back()) : List.of(off > 0 ? sides.east() : sides.west());
        for (Scene side : in) side.add(out, 0, along, Blocks.CHAIN.defaultBlockState());
        staples.add(new Staple(spot, in));
        if (staples.size() > MOST) takeOut(staples.poll());
    }

    private static void takeOut(Staple staple) {
        for (Scene side : staple.sides) side.take(staple.at);
    }

    @Override
    public void clear() {
        staples.forEach(StaplerBook::takeOut);
        staples.clear();
    }
}
